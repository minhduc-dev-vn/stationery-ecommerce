import { memo } from "react";
import Image from "../../../Image";
import { FaRegCircleUser } from "react-icons/fa6";
import { RiLogoutBoxLine } from "react-icons/ri";
import { Link } from "react-router-dom";
import useLogout from "../../../../hooks/useLogout";
import useGetCurrentUser from "../../../../hooks/useGetCurrentUser";
import { getRoleLabel } from "../../../../utils/auth";

type Props = {
  menuOpen: boolean;
  onToggleMenu: () => void;
  onOpenMenu: () => void;
  onCloseMenu: () => void;
};

function ProfileMenu({
  menuOpen,
  onToggleMenu,
  onOpenMenu,
  onCloseMenu,
}: Props) {
  const { user } = useGetCurrentUser("admin");
  const { handleLogout, isLoading } = useLogout();

  if (!user) return null;

  return (
    <div
      className="text-[0.9rem] relative"
      onMouseEnter={onOpenMenu}
      onMouseLeave={onCloseMenu}
    >
      <button
        type="button"
        onClick={onToggleMenu}
        className="flex cursor-pointer items-center gap-2 py-1"
      >
        <div className="w-[30px] h-[30px] rounded-full border border-gray-300 p-1 shrink-0">
          <Image
            source="/assets/owner.png"
            alt={user.fullname}
            className="w-full h-full object-contain"
            loading="eager"
          />
        </div>
        <div className="text-left leading-tight">
          <p className="font-medium text-gray-800 max-w-[140px] truncate">
            {user.fullname}
          </p>
          <p className="text-[0.72rem] text-gray-500">
            {getRoleLabel(user.role)}
          </p>
        </div>
      </button>

      {menuOpen && (
        <div className="absolute top-full right-0 w-[210px] z-20 bg-white shadow-md rounded-md border border-gray-200 overflow-hidden">
          <div className="border-b p-3 border-gray-200 text-center bg-gray-50">
            <p className="font-semibold text-gray-800 truncate">
              {user.fullname}
            </p>
            <p className="text-xs text-gray-500 truncate">{user.email}</p>
          </div>

          <Link
            to="/admin/account"
            onClick={onCloseMenu}
            className="w-full block hover:bg-gray-100 px-3 py-3"
          >
            <div className="flex items-center gap-2 text-gray-700">
              <FaRegCircleUser size={17} />
              <span>Thông tin cá nhân</span>
            </div>
          </Link>

          <button
            type="button"
            disabled={isLoading}
            className="w-full block hover:bg-gray-100 px-3 py-3 text-left cursor-pointer disabled:opacity-60"
            onClick={() => handleLogout("admin")}
          >
            <div className="flex items-center gap-2 text-[#C62028] font-medium">
              <RiLogoutBoxLine size={17} />
              <span>{isLoading ? "Đang đăng xuất..." : "Đăng xuất"}</span>
            </div>
          </button>
        </div>
      )}
    </div>
  );
}

export default memo(ProfileMenu);
