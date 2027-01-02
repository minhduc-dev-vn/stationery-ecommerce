import axios, {
  AxiosError,
  type AxiosInstance,
  type InternalAxiosRequestConfig,
} from "axios";
import toast from "react-hot-toast";
import {
  type AuthScope,
  clearAuthToken,
  getAuthToken,
  notifySessionExpired,
} from "../utils/auth";

export const BACKEND_URL = (
  import.meta.env.VITE_BACKEND_URL || "http://localhost:8081"
).replace(/\/+$/, "");

export interface ApiErrorPayload {
  status?: number;
  error?: string;
  message?: string;
}

export interface GocButRequestConfig extends InternalAxiosRequestConfig {
  skipAuthErrorHandler?: boolean;
}

function isBackendRequest(config: InternalAxiosRequestConfig): boolean {
  const url = config.url ?? "";
  if (!/^https?:\/\//i.test(url)) {
    return true;
  }
  return url.startsWith(BACKEND_URL);
}

export function getApiErrorMessage(
  error: unknown,
  fallback = "Đã có lỗi xảy ra. Vui lòng thử lại."
): string {
  if (axios.isAxiosError<ApiErrorPayload>(error)) {
    const serverMessage = error.response?.data?.message;
    if (typeof serverMessage === "string" && serverMessage.trim().length > 0) {
      return serverMessage.trim();
    }

    const status = error.response?.status;
    if (status === 400) return "Dữ liệu gửi lên không hợp lệ.";
    if (status === 401)
      return "Phiên đăng nhập đã hết hạn hoặc không hợp lệ. Vui lòng đăng nhập lại.";
    if (status === 403) return "Bạn không có quyền thực hiện thao tác này.";
    if (status === 404) return "Không tìm thấy dữ liệu yêu cầu.";
    if (status === 409) return "Dữ liệu đang xung đột với trạng thái hiện tại.";
    if (!error.response) {
      return "Không thể kết nối tới máy chủ Góc Bút. Vui lòng kiểm tra kết nối.";
    }
  }
  return fallback;
}

export function isUnauthorizedError(error: unknown): boolean {
  return axios.isAxiosError(error) && error.response?.status === 401;
}

export function isForbiddenError(error: unknown): boolean {
  return axios.isAxiosError(error) && error.response?.status === 403;
}

function createApiInstance(scope?: AuthScope): AxiosInstance {
  const instance = axios.create({
    baseURL: BACKEND_URL,
    timeout: 15000,
    headers: {
      Accept: "application/json",
    },
  });

  instance.interceptors.request.use((config) => {
    const isTargetBackend = isBackendRequest(config);
    if (!isTargetBackend) {
      if (config.headers) {
        delete config.headers.Authorization;
      }
      return config;
    }

    if (scope) {
      const token = getAuthToken(scope);
      if (token) {
        config.headers.Authorization = `Bearer ${token}`;
      } else if (config.headers) {
        delete config.headers.Authorization;
      }
    }

    return config;
  });

  instance.interceptors.response.use(
    (response) => response,
    (error: AxiosError<ApiErrorPayload>) => {
      const reqConfig = error.config as GocButRequestConfig | undefined;
      const status = error.response?.status;

      if (!reqConfig?.skipAuthErrorHandler && scope) {
        if (status === 401) {
          const hadToken = Boolean(getAuthToken(scope));
          clearAuthToken(scope);
          if (hadToken) {
            const msg = getApiErrorMessage(
              error,
              "Phiên đăng nhập đã hết hạn hoặc tài khoản đã bị khóa."
            );
            toast.error(msg, { id: `auth-expired-${scope}` });
            notifySessionExpired(scope, msg);
          }
        } else if (status === 403) {
          toast.error("Bạn không có quyền thực hiện thao tác này.", {
            id: `auth-forbidden-${scope}`,
          });
        }
      }

      return Promise.reject(error);
    }
  );

  return instance;
}

export const publicApi = createApiInstance();
export const clientApi = createApiInstance("client");
export const adminApi = createApiInstance("admin");

export const publicFetcher = <T>(url: string): Promise<T> =>
  publicApi.get<T>(url).then((res) => res.data);

export const clientFetcher = <T>(url: string): Promise<T> =>
  clientApi.get<T>(url).then((res) => res.data);

export const adminFetcher = <T>(url: string): Promise<T> =>
  adminApi.get<T>(url).then((res) => res.data);
