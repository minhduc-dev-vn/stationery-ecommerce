import { Link } from "react-router-dom";
import LayoutPage from "./layout/LayoutPage";

interface ClientModulePlaceholderProps {
  title: string;
  description: string;
  targetPhase: string;
}

function ClientModulePlaceholder({
  title,
  description,
  targetPhase,
}: ClientModulePlaceholderProps) {
  return (
    <LayoutPage>
      <section className="py-12 px-4 bg-[#F8F9FB] min-h-[60vh] flex items-center justify-center">
        <div className="max-w-xl w-full bg-white border border-gray-200 rounded-lg p-6 sm:p-8 text-center space-y-4">
          <span className="inline-flex items-center rounded-full bg-amber-50 border border-amber-200 px-3 py-1 text-xs font-semibold text-amber-800">
            Lộ trình {targetPhase}
          </span>
          <h1 className="text-xl font-bold text-gray-900">{title}</h1>
          <p className="text-sm text-gray-600 leading-relaxed">{description}</p>
          <div className="pt-2 flex justify-center gap-3 flex-wrap">
            <Link
              to="/"
              className="px-5 py-2 rounded-sm bg-[#C62028] text-white text-sm font-semibold hover:bg-[#a91a21]"
            >
              Về trang chủ Góc Bút
            </Link>
            <Link
              to="/account"
              className="px-5 py-2 rounded-sm border border-gray-300 bg-white text-gray-700 text-sm font-medium hover:bg-gray-50"
            >
              Tài khoản của tôi
            </Link>
          </div>
        </div>
      </section>
    </LayoutPage>
  );
}

export default ClientModulePlaceholder;
