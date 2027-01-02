import assert from "node:assert/strict";
import { describe, it, beforeEach } from "node:test";
import { AxiosError, AxiosHeaders, type InternalAxiosRequestConfig } from "axios";
import {
  createApiInstance,
  isBackendRequest,
  resolveRequestUrl,
} from "../src/api/httpClient";
import {
  AUTH_EXPIRED_EVENT,
  clearAuthToken,
  getAuthToken,
  isScopedCacheKey,
  setAuthToken,
} from "../src/utils/auth";

// Giả lập tối thiểu môi trường trình duyệt để chạy kiểm thử độc lập trên Node
const storageMap = new Map<string, string>();
const dispatchedEvents: Array<{ type: string; detail: unknown }> = [];
let mockDocumentCookie = "token-client=t01-client-jwt; token-admin=t01-admin-jwt";

class MockCustomEvent<T = unknown> {
  type: string;
  detail: T;
  constructor(type: string, init?: { detail?: T }) {
    this.type = type;
    this.detail = init?.detail as T;
  }
}

const mockWindow = {
  localStorage: {
    getItem: (key: string) => storageMap.get(key) ?? null,
    setItem: (key: string, value: string) => {
      storageMap.set(key, value);
    },
    removeItem: (key: string) => {
      storageMap.delete(key);
    },
    clear: () => {
      storageMap.clear();
    },
  },
  dispatchEvent: (event: { type: string; detail?: unknown }) => {
    dispatchedEvents.push({ type: event.type, detail: event.detail });
    return true;
  },
};

Object.defineProperty(globalThis, "window", {
  value: mockWindow,
  configurable: true,
  writable: true,
});
Object.defineProperty(globalThis, "CustomEvent", {
  value: MockCustomEvent,
  configurable: true,
  writable: true,
});
Object.defineProperty(globalThis, "document", {
  value: {
    get cookie() {
      return mockDocumentCookie;
    },
    set cookie(v: string) {
      mockDocumentCookie = v;
    },
  },
  configurable: true,
  writable: true,
});

const TEST_BACKEND = "http://localhost:8081";

describe("httpClient origin validation & JWT isolation", () => {
  beforeEach(() => {
    storageMap.clear();
    dispatchedEvents.length = 0;
    mockDocumentCookie = "token-client=t01-client-jwt; token-admin=t01-admin-jwt";
  });

  it("matches relative and same-origin URLs against configured backend origin", () => {
    assert.equal(
      isBackendRequest({ url: "/api/auth/me", baseURL: TEST_BACKEND }, TEST_BACKEND),
      true
    );
    assert.equal(
      isBackendRequest({ url: "api/cart/me", baseURL: TEST_BACKEND }, TEST_BACKEND),
      true
    );
    assert.equal(
      isBackendRequest(
        { url: "http://localhost:8081/api/order?page=1", baseURL: TEST_BACKEND },
        TEST_BACKEND
      ),
      true
    );
  });

  it("rejects spoofed prefix, different port/scheme, protocol-relative, and invalid URLs", () => {
    const nonBackendCases: Array<{ url?: string; baseURL?: string }> = [
      { url: "http://localhost:8081.evil.com/api/auth/me", baseURL: TEST_BACKEND },
      { url: "http://localhost:8080/api/book/active", baseURL: TEST_BACKEND },
      { url: "https://localhost:8081/api/auth/me", baseURL: TEST_BACKEND },
      { url: "https://vietnamlabs.com/api/vietnamprovince", baseURL: TEST_BACKEND },
      { url: "//evil.example/api/steal", baseURL: TEST_BACKEND },
      { url: "/api/vietnamprovince", baseURL: "https://vietnamlabs.com" },
      { url: "javascript:alert(1)", baseURL: TEST_BACKEND },
      { url: "http://[invalid-host", baseURL: TEST_BACKEND },
      { url: "/api/auth/me", baseURL: "" },
      { url: "", baseURL: "" },
    ];

    for (const c of nonBackendCases) {
      assert.equal(
        isBackendRequest(c, TEST_BACKEND),
        false,
        `Expected false for ${JSON.stringify(c)}`
      );
    }

    assert.equal(resolveRequestUrl("http://[bad", TEST_BACKEND), null);
    assert.equal(resolveRequestUrl("/relative-without-base", ""), null);
  });

  it("attaches Bearer token ONLY to backend origin and strips it for external requests", async () => {
    setAuthToken("client", "demo-client-jwt");
    const api = createApiInstance("client", TEST_BACKEND);

    const observedHeaders: Array<{ url: string; auth: unknown }> = [];
    api.defaults.adapter = async (config: InternalAxiosRequestConfig) => {
      observedHeaders.push({
        url: `${config.baseURL ?? ""}|${config.url ?? ""}`,
        auth: config.headers?.Authorization ?? config.headers?.get?.("Authorization"),
      });
      return {
        data: { ok: true },
        status: 200,
        statusText: "OK",
        headers: new AxiosHeaders(),
        config,
      };
    };

    await api.get("/api/cart/me");
    await api.get("http://localhost:8081/api/address/me");
    await api.get("http://localhost:8081.evil.com/api/steal");
    await api.get("https://vietnamlabs.com/api/vietnamprovince", {
      headers: { Authorization: "Bearer accidental-leak" },
    });
    await api.get("//evil.example/steal");
    await api.get("/api/external", { baseURL: "https://thirdparty.example" });
    await api.get("/api/unresolved", { baseURL: "" });

    assert.equal(observedHeaders[0].auth, "Bearer demo-client-jwt");
    assert.equal(observedHeaders[1].auth, "Bearer demo-client-jwt");
    assert.equal(observedHeaders[2].auth, undefined);
    assert.equal(observedHeaders[3].auth, undefined);
    assert.equal(observedHeaders[4].auth, undefined);
    assert.equal(observedHeaders[5].auth, undefined);
    assert.equal(observedHeaders[6].auth, undefined);
  });

  it("never clears Góc Bút session when an external API returns 401", async () => {
    setAuthToken("client", "valid-client-jwt");
    setAuthToken("admin", "valid-admin-jwt");
    const clientInst = createApiInstance("client", TEST_BACKEND);
    const adminInst = createApiInstance("admin", TEST_BACKEND);

    const external401Adapter = async (config: InternalAxiosRequestConfig) => {
      throw new AxiosError("Unauthorized external", "ERR_BAD_REQUEST", config, undefined, {
        data: { message: "External 401" },
        status: 401,
        statusText: "Unauthorized",
        headers: new AxiosHeaders(),
        config,
      });
    };
    clientInst.defaults.adapter = external401Adapter;
    adminInst.defaults.adapter = external401Adapter;

    await assert.rejects(() =>
      clientInst.get("https://vietnamlabs.com/api/vietnamprovince")
    );
    await assert.rejects(() =>
      adminInst.get("http://localhost:8081.evil.com/api/fake")
    );

    assert.equal(getAuthToken("client"), "valid-client-jwt");
    assert.equal(getAuthToken("admin"), "valid-admin-jwt");
    assert.equal(
      dispatchedEvents.filter((e) => e.type === AUTH_EXPIRED_EVENT).length,
      0
    );
  });

  it("clears only the affected scope on backend 401 and keeps other scope + 403 intact", async () => {
    setAuthToken("client", "client-jwt");
    setAuthToken("admin", "admin-jwt");

    const clientInstance = createApiInstance("client", TEST_BACKEND);
    clientInstance.defaults.adapter = async (config: InternalAxiosRequestConfig) => {
      throw new AxiosError("Expired", "ERR_BAD_REQUEST", config, undefined, {
        data: { message: "Token expired" },
        status: 401,
        statusText: "Unauthorized",
        headers: new AxiosHeaders(),
        config,
      });
    };

    await assert.rejects(() => clientInstance.get("/api/cart/me"));

    assert.equal(getAuthToken("client"), null);
    assert.equal(getAuthToken("admin"), "admin-jwt");
    const expiredEvents = dispatchedEvents.filter(
      (e) => e.type === AUTH_EXPIRED_EVENT
    );
    assert.equal(expiredEvents.length, 1);

    // 403 từ backend không được đăng xuất phiên admin hợp lệ
    const adminInstance = createApiInstance("admin", TEST_BACKEND);
    adminInstance.defaults.adapter = async (config: InternalAxiosRequestConfig) => {
      throw new AxiosError("Forbidden", "ERR_BAD_REQUEST", config, undefined, {
        data: { message: "Forbidden" },
        status: 403,
        statusText: "Forbidden",
        headers: new AxiosHeaders(),
        config,
      });
    };

    await assert.rejects(() => adminInstance.get("/api/order/statistics"));
    assert.equal(getAuthToken("admin"), "admin-jwt");

    // 401 từ backend trên phiên admin chỉ xóa phiên admin, giữ nguyên phiên client
    setAuthToken("client", "client-jwt-2");
    adminInstance.defaults.adapter = async (config: InternalAxiosRequestConfig) => {
      throw new AxiosError("Expired", "ERR_BAD_REQUEST", config, undefined, {
        data: { message: "Admin token expired" },
        status: 401,
        statusText: "Unauthorized",
        headers: new AxiosHeaders(),
        config,
      });
    };
    await assert.rejects(() => adminInstance.get("/api/auth/me"));
    assert.equal(getAuthToken("admin"), null);
    assert.equal(getAuthToken("client"), "client-jwt-2");
  });

  it("isolates T01 cookies and scopes SWR cache clearing between client and admin", () => {
    setAuthToken("client", "c-token");
    setAuthToken("admin", "a-token");
    clearAuthToken("client");

    // Cookie T01 giữ nguyên 100%
    assert.equal(
      mockDocumentCookie,
      "token-client=t01-client-jwt; token-admin=t01-admin-jwt"
    );
    assert.equal(getAuthToken("client"), null);
    assert.equal(getAuthToken("admin"), "a-token");

    // Kiểm tra lọc khóa SWR cache theo đúng scope (bao gồm /api/user/me)
    assert.equal(isScopedCacheKey(["/api/auth/me", "client", "tok"], "client"), true);
    assert.equal(isScopedCacheKey(["/api/auth/me", "admin", "tok"], "client"), false);
    assert.equal(isScopedCacheKey(["/api/user/me", "client", "u1"], "client"), true);
    assert.equal(isScopedCacheKey(["/api/user/me", "admin", "a1"], "client"), false);
    assert.equal(isScopedCacheKey(["u1", "/api/cart/me"], "client"), true);
    assert.equal(isScopedCacheKey(["/api/address/me", "u1"], "client"), true);
    assert.equal(isScopedCacheKey(["/api/order/me?page=1", "u1"], "client"), true);
    assert.equal(isScopedCacheKey("/api/order/statistics", "client"), false);
    assert.equal(isScopedCacheKey("/api/category/active", "client"), false);

    assert.equal(isScopedCacheKey(["/api/auth/me", "admin", "tok"], "admin"), true);
    assert.equal(isScopedCacheKey(["/api/auth/me", "client", "tok"], "admin"), false);
    assert.equal(isScopedCacheKey(["/api/user/me", "admin", "a1"], "admin"), true);
    assert.equal(isScopedCacheKey(["/api/user/me", "client", "u1"], "admin"), false);
    assert.equal(isScopedCacheKey("/api/order/statistics", "admin"), true);
    assert.equal(isScopedCacheKey("/api/order?page=1", "admin"), true);
    assert.equal(isScopedCacheKey("/api/payment?page=1", "admin"), true);
    assert.equal(isScopedCacheKey("/api/user/customer?page=1", "admin"), true);
    assert.equal(isScopedCacheKey("/api/category/active", "admin"), false);
    assert.equal(isScopedCacheKey(["/api/order/me?page=1", "u1"], "admin"), false);
  });
});
