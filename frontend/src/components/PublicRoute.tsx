import { Navigate, useLocation } from "react-router-dom";
import useGetCurrentUser from "../hooks/useGetCurrentUser";
import {
  type AuthScope,
  getDefaultRouteByRole,
  isCustomerRole,
  isStaffRole,
  type ProductReturnState,
  sanitizeProductReturnPath,
  sanitizeReturnQuantity,
} from "../utils/auth";
import Loading from "./Loading";

interface PublicRouteProps {
  children: React.ReactNode;
  redirectPath?: string;
  type: AuthScope;
}

const PublicRoute = ({ children, redirectPath, type }: PublicRouteProps) => {
  const location = useLocation();
  const { user, hasToken, isLoading } = useGetCurrentUser(type);

  if (hasToken && isLoading) {
    return (
      <div className="min-h-screen flex flex-col items-center justify-center bg-[#F1F4F9] gap-3">
        <Loading height={0} size={46} color="#C62028" thickness={5} />
        <p className="text-sm text-gray-600 font-medium">
          Đang kiểm tra trạng thái đăng nhập...
        </p>
      </div>
    );
  }

  if (user) {
    if (type === "admin" && isStaffRole(user.role)) {
      return (
        <Navigate
          to={getDefaultRouteByRole(user.role)}
          replace
        />
      );
    }

    if (type === "client" && isCustomerRole(user.role)) {
      const returnState = (location.state as ProductReturnState | null) ?? null;
      const safeReturnPath = sanitizeProductReturnPath(returnState?.from);
      const safeReturnQty = sanitizeReturnQuantity(
        returnState?.selectedQuantity
      );
      if (safeReturnPath) {
        return (
          <Navigate
            to={safeReturnPath}
            replace
            state={
              safeReturnQty
                ? ({
                    selectedQuantity: safeReturnQty,
                  } satisfies ProductReturnState)
                : undefined
            }
          />
        );
      }
      return <Navigate to={redirectPath || "/"} replace />;
    }
  }

  return <>{children}</>;
};

export default PublicRoute;
