import { Link } from "react-router-dom";
import { RiLogoutBoxLine } from "react-icons/ri";
import { FaRegCircleUser } from "react-icons/fa6";
import useGetCurrentUser from "../../hooks/useGetCurrentUser";
import useLogout from "../../hooks/useLogout";
import { getRoleLabel } from "../../utils/auth";
import LayoutPage from "./layout/LayoutPage";

interface AdminModulePlaceholderProps {
  title: string;
  description: string;
  targetPhase: string;
}

function AdminModulePlaceholder({
  title,
  description,
  targetPhase,
}: AdminModulePlaceholderProps) {
  const { user } = useGetCurrentUser("admin");
  const { handleLogout, isLoading } = useLogout();

  return (
    <LayoutPage>
      <section className="py-8 px-4 sm:px-6 bg-[#F1F4F9] min-h-[calc(100vh-65px)]">
        <div className="max-w-3xl mx-auto bg-white border border-gray-200 rounded-lg shadow-xs p-6 sm:p-8 space-y-5">
          <div className="flex flex-wrap items-center justify-between gap-2 border-b border-gray-200 pb-4">
            <div>
              <p className="text-xs font-semibold uppercase tracking-wider text-[#C62028]">
                Góc Bút — Khu vực quản trị
              </p>
              <h2 className="text-xl font-bold text-gray-900 mt-1">{title}</h2>
            </div>
            <span className="inline-flex items-center rounded-full bg-amber-50 border border-amber-200 px-3 py-1 text-xs font-semibold text-amber-800">
              Lộ trình {targetPhase}
            </span>
          </div>

          <p className="text-sm text-gray-600 leading-relaxed">{description}</p>

          {user && (
            <div className="rounded-md bg-gray-50 border border-gray-200 p-4 text-sm space-y-1">
              <p className="text-gray-700">
                Đang đăng nhập:{" "}
                <span className="font-semibold text-gray-900">
                  {user.fullname}
                </span>{" "}
                ({user.email})
              </p>
              <p className="text-gray-700">
                Vai trò hiện tại:{" "}
                <span className="font-semibold text-[#C62028]">
                  {getRoleLabel(user.role)}
                </span>
              </p>
            </div>
          )}

          <div className="flex flex-wrap gap-3 pt-2">
            <Link
              to="/admin/account"
              className="px-4 py-2 rounded-sm border border-gray-300 bg-white text-sm font-medium text-gray-700 hover:bg-gray-50"
            >
              <span className="inline-flex items-center gap-2">
                <FaRegCircleUser size={16} />
                Thông tin cá nhân
              </span>
            </Link>
            <button
              type="button"
              disabled={isLoading}
              onClick={() => handleLogout("admin")}
              className="inline-flex items-center gap-2 px-4 py-2 rounded-sm bg-[#C62028] text-white text-sm font-semibold hover:bg-[#a91a21] disabled:opacity-60 cursor-pointer"
            >
              <RiLogoutBoxLine size={16} />
              Đăng xuất
            </button>
          </div>
        </div>
      </section>
    </LayoutPage>
  );
}

export default AdminModulePlaceholder;
