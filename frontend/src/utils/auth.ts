export const USER_ROLE = {
  ADMIN: 0,
  SALES_STAFF: 1,
  WAREHOUSE_STAFF: 2,
  CUSTOMER: 3,
} as const;

export type UserRoleCode = (typeof USER_ROLE)[keyof typeof USER_ROLE];
export type AuthScope = "admin" | "client";

export const STAFF_ROLES: readonly UserRoleCode[] = [
  USER_ROLE.ADMIN,
  USER_ROLE.SALES_STAFF,
  USER_ROLE.WAREHOUSE_STAFF,
];

export const STAFF_ROLE_OPTIONS: ReadonlyArray<{
  code: UserRoleCode;
  label: string;
}> = [
  { code: USER_ROLE.ADMIN, label: "Quản trị viên" },
  { code: USER_ROLE.SALES_STAFF, label: "Nhân viên bán hàng" },
  { code: USER_ROLE.WAREHOUSE_STAFF, label: "Nhân viên kho" },
];

export function getStatusLabel(status?: number | null): string {
  if (status === 1) return "Hoạt động";
  if (status === 0) return "Bị khóa";
  return "Không xác định";
}

const TOKEN_STORAGE_KEYS: Record<AuthScope, string> = {
  client: "gocbut_token_client",
  admin: "gocbut_token_admin",
};

export const AUTH_CHANGED_EVENT = "gocbut:auth-changed";
export const AUTH_EXPIRED_EVENT = "gocbut:auth-expired";

export interface AuthExpiredDetail {
  scope: AuthScope;
  message?: string;
}

export function isStaffRole(role?: number): boolean {
  return (
    role === USER_ROLE.ADMIN ||
    role === USER_ROLE.SALES_STAFF ||
    role === USER_ROLE.WAREHOUSE_STAFF
  );
}

export function isCustomerRole(role?: number): boolean {
  return role === USER_ROLE.CUSTOMER;
}

export function getRoleLabel(role?: number): string {
  switch (role) {
    case USER_ROLE.ADMIN:
      return "Quản trị viên";
    case USER_ROLE.SALES_STAFF:
      return "Nhân viên bán hàng";
    case USER_ROLE.WAREHOUSE_STAFF:
      return "Nhân viên kho";
    case USER_ROLE.CUSTOMER:
      return "Khách hàng";
    default:
      return "Không xác định";
  }
}

export function getDefaultRouteByRole(role?: number): string {
  switch (role) {
    case USER_ROLE.ADMIN:
      return "/admin/dashboard";
    case USER_ROLE.SALES_STAFF:
      return "/admin/orders";
    case USER_ROLE.WAREHOUSE_STAFF:
      return "/admin/products";
    case USER_ROLE.CUSTOMER:
      return "/";
    default:
      return "/login";
  }
}

export function getLoginPathByScope(scope: AuthScope): string {
  return scope === "admin" ? "/admin/login" : "/login";
}

export interface ProductReturnState {
  from?: string;
  selectedQuantity?: number;
}

const SAFE_PRODUCT_ROUTE_REGEX = /^\/product\/[a-zA-Z0-9-]+$/;

export function sanitizeProductReturnPath(rawPath: unknown): string | null {
  if (typeof rawPath !== "string") return null;
  const trimmed = rawPath.trim();
  if (!SAFE_PRODUCT_ROUTE_REGEX.test(trimmed)) {
    return null;
  }
  return trimmed;
}

export function sanitizeReturnQuantity(rawQty: unknown): number | null {
  if (typeof rawQty !== "number" || !Number.isInteger(rawQty)) return null;
  if (rawQty < 1 || rawQty > 15) return null;
  return rawQty;
}

export function getAuthToken(scope: AuthScope): string | null {
  try {
    if (typeof window === "undefined") return null;
    const token = window.localStorage.getItem(TOKEN_STORAGE_KEYS[scope]);
    return token && token.trim().length > 0 ? token.trim() : null;
  } catch {
    return null;
  }
}

export function setAuthToken(scope: AuthScope, token: string): void {
  try {
    if (typeof window === "undefined") return;
    window.localStorage.setItem(TOKEN_STORAGE_KEYS[scope], token);
    window.dispatchEvent(
      new CustomEvent(AUTH_CHANGED_EVENT, { detail: { scope } })
    );
  } catch {
    // Bỏ qua nếu trình duyệt chặn storage
  }
}

export function clearAuthToken(scope: AuthScope): void {
  try {
    if (typeof window === "undefined") return;
    window.localStorage.removeItem(TOKEN_STORAGE_KEYS[scope]);
    window.dispatchEvent(
      new CustomEvent(AUTH_CHANGED_EVENT, { detail: { scope } })
    );
  } catch {
    // Bỏ qua nếu trình duyệt chặn storage
  }
}

export function notifySessionExpired(scope: AuthScope, message?: string): void {
  if (typeof window === "undefined") return;
  window.dispatchEvent(
    new CustomEvent<AuthExpiredDetail>(AUTH_EXPIRED_EVENT, {
      detail: { scope, message },
    })
  );
}

/**
 * Xác định khóa cache SWR thuộc khu vực phiên nào để khi đăng nhập, đăng xuất
 * hoặc hết hạn ở một khu vực (client/admin) sẽ chỉ dọn sạch dữ liệu của khu vực đó,
 * không làm ảnh hưởng phiên hoặc cache của khu vực còn lại.
 */
export function isScopedCacheKey(key: unknown, scope: AuthScope): boolean {
  if (Array.isArray(key) && key.length > 0) {
    if (key[0] === "/api/auth/me" || key[0] === "/api/user/me") {
      return key[1] === scope;
    }

    const endpoint = key.find(
      (part): part is string =>
        typeof part === "string" && part.startsWith("/api/")
    );
    if (endpoint) {
      return isScopedEndpoint(endpoint, scope);
    }
    return false;
  }

  if (typeof key === "string") {
    return isScopedEndpoint(key, scope);
  }

  return false;
}

function isScopedEndpoint(endpoint: string, scope: AuthScope): boolean {
  const path = endpoint.split("?")[0];

  if (scope === "client") {
    return (
      path.startsWith("/api/cart") ||
      path.startsWith("/api/address") ||
      path.startsWith("/api/order/me") ||
      path.startsWith("/api/order/user") ||
      path.startsWith("/api/vouchers") ||
      path === "/api/user/me"
    );
  }

  // scope === "admin"
  if (
    path === "/api/category/active" ||
    path === "/api/brand/all" ||
    path.startsWith("/api/product/active") ||
    path.startsWith("/api/product/slug")
  ) {
    return false;
  }

  if (
    path.startsWith("/api/order/me") ||
    path.startsWith("/api/order/user") ||
    path === "/api/user/me"
  ) {
    return false;
  }

  return (
    path.startsWith("/api/order") ||
    path.startsWith("/api/payment") ||
    path.startsWith("/api/user") ||
    path.startsWith("/api/category") ||
    path.startsWith("/api/product") ||
    path.startsWith("/api/brand") ||
    path.startsWith("/api/admin/vouchers")
  );
}
