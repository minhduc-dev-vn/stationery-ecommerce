import { Link } from "react-router-dom";
import InfoPageLayout, {
  type InfoSection,
} from "../../components/client/info/InfoPageLayout";
import { STORE_INFO } from "../../config/storeInfo";

function ContactPage() {
  const sections: InfoSection[] = [
    {
      title: "Thông tin liên hệ Góc Bút",
      content: (
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 pt-1">
          <div className="p-4 rounded-sm bg-gray-50 border border-gray-200 space-y-1">
            <p className="text-xs uppercase font-semibold text-gray-500">
              Email hỗ trợ
            </p>
            <p className="font-semibold text-gray-900">
              {STORE_INFO.supportEmail}
            </p>
          </div>
          <div className="p-4 rounded-sm bg-gray-50 border border-gray-200 space-y-1">
            <p className="text-xs uppercase font-semibold text-gray-500">
              Hotline hỗ trợ
            </p>
            <p className="font-semibold text-gray-900">{STORE_INFO.hotline}</p>
          </div>
          <div className="p-4 rounded-sm bg-gray-50 border border-gray-200 space-y-1">
            <p className="text-xs uppercase font-semibold text-gray-500">
              Địa chỉ
            </p>
            <p className="font-semibold text-gray-900">{STORE_INFO.address}</p>
          </div>
          <div className="p-4 rounded-sm bg-gray-50 border border-gray-200 space-y-1">
            <p className="text-xs uppercase font-semibold text-gray-500">
              Thời gian làm việc
            </p>
            <p className="font-semibold text-gray-900">
              {STORE_INFO.workingHours}
            </p>
          </div>
        </div>
      ),
    },
    {
      title: "Hướng dẫn liên hệ khi gặp vấn đề với đơn hàng",
      content: (
        <>
          <p>{STORE_INFO.orderSupportNote}</p>
          <ol className="list-decimal pl-5 space-y-1.5">
            <li>
              Kiểm tra mã đơn hàng và trạng thái hiện tại tại trang{" "}
              <Link to="/order" className="text-[#C62028] hover:underline">
                Đơn hàng của tôi
              </Link>
              .
            </li>
            <li>
              Nếu đơn đang ở trạng thái <strong>Chờ xác nhận</strong> và bạn
              muốn hủy, bạn có thể tự thao tác hủy trực tiếp trong trang chi
              tiết đơn hàng.
            </li>
            <li>
              Với yêu cầu điều chỉnh sau khi đơn đã xác nhận, thiếu hàng, giao
              nhầm sản phẩm hoặc đổi trả, vui lòng gửi thông tin qua email{" "}
              <strong>{STORE_INFO.supportEmail}</strong> hoặc gọi{" "}
              <strong>{STORE_INFO.hotline}</strong> trong giờ làm việc.
            </li>
          </ol>
          <p className="text-xs text-gray-500 pt-1">
            Lưu ý: {STORE_INFO.academicNotice}
          </p>
        </>
      ),
    },
  ];

  return (
    <InfoPageLayout
      breadcrumbLabel="Liên hệ"
      title="Liên hệ & Hỗ trợ khách hàng"
      subtitle="Kênh tiếp nhận thắc mắc về sản phẩm, đơn hàng và chính sách tại Góc Bút."
      sections={sections}
    />
  );
}

export default ContactPage;
