import { useEffect } from "react";
import { Navigate, useLocation } from "react-router-dom";
import toast from "react-hot-toast";
import useGetCurrentUser from "../hooks/useGetCurrentUser";
import {
  type AuthScope,
  clearAuthToken,
  getLoginPathByScope,
  isCustomerRole,
  isStaffRole,
} from "../utils/auth";
import AccessDeniedView from "./AccessDeniedView";
import Loading from "./Loading";

interface PrivateRouteProps {
  children: React.ReactNode;
  allowedRoles: readonly number[];
  redirectPath?: string;
  type: AuthScope;
}

const PrivateRoute = ({
  children,
  allowedRoles,
  redirectPath,
  type,
}: PrivateRouteProps) => {
  const location = useLocation();
  const { user, hasToken, isLoading } = useGetCurrentUser(type);
  const loginPath = redirectPath || getLoginPathByScope(type);

  const isWrongScopeRole =
    Boolean(user) &&
    ((type === "admin" && !isStaffRole(user?.role)) ||
      (type === "client" && !isCustomerRole(user?.role)));

  const isForbiddenForRole =
    Boolean(user) &&
    !isWrongScopeRole &&
    typeof user?.role === "number" &&
    !allowedRoles.includes(user.role);

  useEffect(() => {
    if (isWrongScopeRole) {
      clearAuthToken(type);
    }
  }, [isWrongScopeRole, type]);

  useEffect(() => {
    if (isForbiddenForRole) {
      toast.error("Bạn không có quyền truy cập trang này.", {
        id: "route-forbidden",
      });
    }
  }, [isForbiddenForRole, location.pathname]);

  // Chờ /api/auth/me xác minh phiên trước khi quyết định redirect, tránh lộ nội dung thoáng qua
  if (hasToken && isLoading) {
    return (
      <div className="min-h-screen flex flex-col items-center justify-center bg-[#F1F4F9] gap-3">
        <Loading height={0} size={46} color="#C62028" thickness={5} />
        <p className="text-sm text-gray-600 font-medium">
          Đang xác thực phiên đăng nhập...
        </p>
      </div>
    );
  }

  if (!hasToken || !user || isWrongScopeRole) {
    return (
      <Navigate
        to={loginPath}
        replace
        state={{ from: location.pathname }}
      />
    );
  }

  if (isForbiddenForRole) {
    return <AccessDeniedView scope={type} user={user} />;
  }

  return <>{children}</>;
};

export default PrivateRoute;
