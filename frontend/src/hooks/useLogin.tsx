import { useState } from "react";
import { toast } from "react-hot-toast";
import { useLocation, useNavigate } from "react-router-dom";
import { useSWRConfig } from "swr";
import {
  adminApi,
  clientApi,
  getApiErrorMessage,
  type GocButRequestConfig,
  publicApi,
} from "../api/httpClient";
import type { LoginResponse, User } from "../types/type";
import {
  type AuthScope,
  clearAuthToken,
  getDefaultRouteByRole,
  isCustomerRole,
  isScopedCacheKey,
  isStaffRole,
  type ProductReturnState,
  sanitizeProductReturnPath,
  sanitizeReturnQuantity,
  setAuthToken,
} from "../utils/auth";

export default function useLogin(scope: AuthScope = "client") {
  const [isLoading, setIsLoading] = useState(false);
  const location = useLocation();
  const navigate = useNavigate();
  const { mutate } = useSWRConfig();

  const handleLogin = async (
    email: string,
    password: string
  ): Promise<boolean> => {
    const trimmedEmail = email.trim();
    if (!trimmedEmail || !password) {
      toast.error("Vui lòng nhập đầy đủ email và mật khẩu.");
      return false;
    }

    if (isLoading) {
      return false;
    }

    setIsLoading(true);
    try {
      const res = await publicApi.post<LoginResponse>(
        "/api/auth/login",
        { email: trimmedEmail, password },
        { skipAuthErrorHandler: true } as GocButRequestConfig
      );
      const { token, role } = res.data;

      if (scope === "client" && !isCustomerRole(role)) {
        toast.error(
          "Tài khoản quản trị/nhân viên vui lòng đăng nhập tại trang quản trị (/admin/login)."
        );
        return false;
      }

      if (scope === "admin" && !isStaffRole(role)) {
        toast.error(
          "Tài khoản khách hàng không thể đăng nhập vào khu vực quản trị."
        );
        return false;
      }

      // Dọn sạch cache dữ liệu thuộc đúng scope trước khi lưu phiên mới
      await mutate((key) => isScopedCacheKey(key, scope), undefined, {
        revalidate: false,
      });
      setAuthToken(scope, token);

      // Xác nhận và đồng bộ trạng thái tài khoản trực tiếp từ /api/auth/me
      const scopedApi = scope === "admin" ? adminApi : clientApi;
      const meRes = await scopedApi.get<User>("/api/auth/me", {
        skipAuthErrorHandler: true,
      } as GocButRequestConfig);
      const currentUser = meRes.data;

      if (scope === "client" && !isCustomerRole(currentUser.role)) {
        clearAuthToken(scope);
        toast.error("Tài khoản không thuộc khu vực khách hàng.");
        return false;
      }

      if (scope === "admin" && !isStaffRole(currentUser.role)) {
        clearAuthToken(scope);
        toast.error("Tài khoản không có quyền truy cập khu vực quản trị.");
        return false;
      }

      await mutate(["/api/auth/me", scope, token], currentUser, {
        revalidate: false,
      });

      toast.dismiss();
      toast.success("Đăng nhập thành công");

      const returnState =
        scope === "client"
          ? ((location.state as ProductReturnState | null) ?? null)
          : null;
      const safeReturnPath = sanitizeProductReturnPath(returnState?.from);
      const safeReturnQty = sanitizeReturnQuantity(
        returnState?.selectedQuantity
      );

      if (scope === "client" && safeReturnPath) {
        navigate(safeReturnPath, {
          replace: true,
          state: safeReturnQty
            ? ({ selectedQuantity: safeReturnQty } satisfies ProductReturnState)
            : undefined,
        });
      } else {
        navigate(getDefaultRouteByRole(currentUser.role), { replace: true });
      }
      return true;
    } catch (err: unknown) {
      clearAuthToken(scope);
      toast.error(
        getApiErrorMessage(err, "Email hoặc mật khẩu không chính xác.")
      );
      return false;
    } finally {
      setIsLoading(false);
    }
  };

  return { handleLogin, isLoading };
}
