import { Link } from "react-router-dom";
import { MdOutlineLockPerson } from "react-icons/md";
import type { User } from "../types/type";
import {
  type AuthScope,
  getDefaultRouteByRole,
  getRoleLabel,
} from "../utils/auth";
import AdminLayoutPage from "./admin/layout/LayoutPage";
import ClientLayoutPage from "./client/layout/LayoutPage";

interface AccessDeniedViewProps {
  scope: AuthScope;
  user: User;
}

function AccessDeniedView({ scope, user }: AccessDeniedViewProps) {
  const defaultRoute = getDefaultRouteByRole(user.role);
  const roleLabel = getRoleLabel(user.role);

  const content = (
    <section className="py-12 px-4 bg-[#F1F4F9] min-h-[70vh] flex items-center justify-center">
      <div className="bg-white border border-gray-200 rounded-lg shadow-sm max-w-lg w-full p-6 sm:p-8 text-center space-y-4">
        <div className="mx-auto w-14 h-14 rounded-full bg-red-50 text-[#C62028] flex items-center justify-center">
          <MdOutlineLockPerson size={30} />
        </div>
        <p className="text-xs font-semibold uppercase tracking-wider text-[#C62028]">
          Lỗi 403 — Không đủ quyền truy cập
        </p>
        <h2 className="text-xl font-bold text-gray-900">
          Bạn không có quyền truy cập trang này
        </h2>
        <p className="text-sm text-gray-600 leading-relaxed">
          Tài khoản <span className="font-semibold text-gray-800">{user.fullname}</span>{" "}
          hiện có vai trò <span className="font-semibold text-gray-800">{roleLabel}</span>{" "}
          nên không được phép mở chức năng này. Phiên đăng nhập của bạn vẫn được giữ nguyên.
        </p>
        <div className="pt-2 flex flex-wrap justify-center gap-3">
          <Link
            to={defaultRoute}
            className="inline-flex items-center justify-center px-5 py-2.5 rounded-sm bg-[#C62028] text-white text-sm font-semibold hover:bg-[#a91a21] transition-colors"
          >
            Về trang chính của bạn
          </Link>
        </div>
      </div>
    </section>
  );

  if (scope === "admin") {
    return <AdminLayoutPage>{content}</AdminLayoutPage>;
  }
  return <ClientLayoutPage>{content}</ClientLayoutPage>;
}

export default AccessDeniedView;
