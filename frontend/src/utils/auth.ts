import Cookies from "js-cookie";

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

export function getAuthToken(scope: AuthScope): string | null {
  try {
    const token = window.localStorage.getItem(TOKEN_STORAGE_KEYS[scope]);
    return token && token.trim().length > 0 ? token.trim() : null;
  } catch {
    return null;
  }
}

export function setAuthToken(scope: AuthScope, token: string): void {
  try {
    window.localStorage.setItem(TOKEN_STORAGE_KEYS[scope], token);
  } catch {
    // Bỏ qua nếu trình duyệt chặn storage
  }
  // Xóa cookie cũ của bản Fahasa T01 để tránh trùng lặp nguồn lưu trữ
  Cookies.remove(scope === "admin" ? "token-admin" : "token-client");
  Cookies.remove("token");
  window.dispatchEvent(new CustomEvent(AUTH_CHANGED_EVENT, { detail: { scope } }));
}

export function clearAuthToken(scope: AuthScope): void {
  try {
    window.localStorage.removeItem(TOKEN_STORAGE_KEYS[scope]);
  } catch {
    // Bỏ qua nếu trình duyệt chặn storage
  }
  Cookies.remove(scope === "admin" ? "token-admin" : "token-client");
  Cookies.remove("token");
  window.dispatchEvent(new CustomEvent(AUTH_CHANGED_EVENT, { detail: { scope } }));
}

export function notifySessionExpired(scope: AuthScope, message?: string): void {
  window.dispatchEvent(
    new CustomEvent<AuthExpiredDetail>(AUTH_EXPIRED_EVENT, {
      detail: { scope, message },
    })
  );
}
