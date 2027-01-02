import { memo } from "react";
import { Link } from "react-router-dom";
import useLogout from "../../../../hooks/useLogout";
import useGetCurrentUser from "../../../../hooks/useGetCurrentUser";
import { isCustomerRole } from "../../../../utils/auth";

type Props = {
  profileMenuOpen: boolean;
  onClose?: () => void;
};

function ProfileMenu({ profileMenuOpen, onClose }: Props) {
  const { handleLogout, isLoading } = useLogout();
  const { user } = useGetCurrentUser("client");
  const isAuthenticatedCustomer = Boolean(user && isCustomerRole(user.role));

  if (!profileMenuOpen) return null;

  return (
    <div className="text-[0.9rem] absolute top-full right-0 z-20 bg-white shadow-md rounded-sm border border-gray-200 overflow-hidden min-w-[185px]">
      {isAuthenticatedCustomer && user ? (
        <>
          <div className="border-b p-2.5 border-gray-200 bg-gray-50 text-center">
            <p className="font-semibold text-gray-800 max-w-[190px] overflow-hidden text-ellipsis whitespace-nowrap">
              Xin chào, {user.fullname}
            </p>
            <p className="text-xs text-gray-500 truncate">{user.email}</p>
          </div>

          <Link
            className="hover:bg-gray-100 w-full block p-2.5 text-gray-700"
            to="/account"
            onClick={onClose}
          >
            Thông tin tài khoản
          </Link>

          <Link
            className="hover:bg-gray-100 w-full block p-2.5 text-gray-700"
            to="/order"
            onClick={onClose}
          >
            Đơn hàng của tôi
          </Link>

          <Link
            to="/address"
            data-testid="address"
            className="hover:bg-gray-100 w-full block p-2.5 text-gray-700"
            onClick={onClose}
          >
            Sổ địa chỉ
          </Link>

          <button
            type="button"
            disabled={isLoading}
            className="hover:bg-gray-100 w-full block p-2.5 text-left text-[#C62028] font-medium cursor-pointer disabled:opacity-60"
            onClick={() => {
              onClose?.();
              void handleLogout("client");
            }}
          >
            {isLoading ? "Đang đăng xuất..." : "Đăng xuất"}
          </button>
        </>
      ) : (
        <>
          <Link
            className="hover:bg-gray-100 w-full block p-2.5 text-gray-700"
            to="/login"
            onClick={onClose}
          >
            Đăng nhập
          </Link>

          <Link
            className="hover:bg-gray-100 w-full block p-2.5 text-gray-700"
            to="/register"
            onClick={onClose}
          >
            Đăng ký
          </Link>
        </>
      )}
    </div>
  );
}

export default memo(ProfileMenu);
