import type { ReactNode } from "react";
import { Link } from "react-router-dom";
import BreadCrumb from "../BreadCrumb";
import LayoutPage from "../layout/LayoutPage";

export interface InfoSection {
  title: string;
  content: ReactNode;
}

interface Props {
  breadcrumbLabel: string;
  title: string;
  subtitle: string;
  sections?: InfoSection[];
  children?: ReactNode;
}

function InfoPageLayout({
  breadcrumbLabel,
  title,
  subtitle,
  sections,
  children,
}: Props) {
  return (
    <LayoutPage>
      <div className="bg-[#F8F9FB] min-h-[70vh] pb-14">
        <BreadCrumb
          items={[
            { name: "Trang chủ", href: "/" },
            { name: breadcrumbLabel },
          ]}
        />

        <div className="max-w-[960px] mx-auto px-[15px] space-y-6">
          <div className="bg-white border border-gray-200 rounded-md p-6 sm:p-8 space-y-2">
            <p className="text-xs font-semibold uppercase tracking-wider text-[#C62028]">
              Góc Bút — Thông tin &amp; Chính sách
            </p>
            <h1 className="text-2xl sm:text-3xl font-extrabold text-gray-900">
              {title}
            </h1>
            <p className="text-sm text-gray-600 leading-relaxed">{subtitle}</p>
          </div>

          {sections && sections.length > 0 && (
            <div className="bg-white border border-gray-200 rounded-md divide-y divide-gray-100">
              {sections.map((section, idx) => (
                <section key={section.title} className="p-6 sm:p-8 space-y-3">
                  <h2 className="text-base sm:text-lg font-bold text-gray-900 flex items-baseline gap-2">
                    <span className="text-[#C62028]">{idx + 1}.</span>
                    <span>{section.title}</span>
                  </h2>
                  <div className="text-sm text-gray-700 leading-relaxed space-y-2.5">
                    {section.content}
                  </div>
                </section>
              ))}
            </div>
          )}

          {children}

          <div className="bg-white border border-gray-200 rounded-md p-5 sm:p-6 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
            <div>
              <p className="text-sm font-bold text-gray-900">
                Cần thêm thông tin hoặc hỗ trợ đơn hàng?
              </p>
              <p className="text-xs text-gray-500 mt-0.5">
                Xem câu hỏi thường gặp hoặc liên hệ trực tiếp với bộ phận hỗ trợ
                Góc Bút.
              </p>
            </div>
            <div className="flex flex-wrap gap-2.5 shrink-0">
              <Link
                to="/faq"
                className="px-4 py-2 text-xs font-semibold rounded-sm border border-gray-300 text-gray-700 hover:border-[#C62028] hover:text-[#C62028] transition-colors"
              >
                Câu hỏi thường gặp
              </Link>
              <Link
                to="/contact"
                className="px-4 py-2 text-xs font-semibold rounded-sm bg-[#C62028] text-white hover:bg-[#a91a21] transition-colors"
              >
                Liên hệ hỗ trợ
              </Link>
            </div>
          </div>
        </div>
      </div>
    </LayoutPage>
  );
}

export default InfoPageLayout;
