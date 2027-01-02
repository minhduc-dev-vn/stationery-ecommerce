import InfoPageLayout, {
  type InfoSection,
} from "../../components/client/info/InfoPageLayout";
import { STORE_INFO } from "../../config/storeInfo";

function PrivacyPolicyPage() {
  const sections: InfoSection[] = [
    {
      title: "Dữ liệu hệ thống thu thập",
      content: (
        <ul className="list-disc pl-5 space-y-1.5">
          <li>
            <strong>Thông tin tài khoản:</strong> Họ tên, địa chỉ email và mật
            khẩu đăng nhập (được mã hóa một chiều trước khi lưu trữ).
          </li>
          <li>
            <strong>Thông tin giao nhận:</strong> Họ tên người nhận, số điện
            thoại, địa chỉ cụ thể, phường/xã và tỉnh/thành phố do khách hàng
            nhập tại sổ địa chỉ hoặc trang đặt hàng.
          </li>
          <li>
            <strong>Dữ liệu giao dịch:</strong> Giỏ hàng, lịch sử đơn hàng, chi
            tiết sản phẩm đã đặt và trạng thái xử lý đơn hàng.
          </li>
        </ul>
      ),
    },
    {
      title: "Mục đích sử dụng thông tin",
      content: (
        <ul className="list-disc pl-5 space-y-1.5">
          <li>
            Xác thực đăng nhập và duy trì phiên làm việc của khách hàng trên
            website.
          </li>
          <li>
            Xử lý đơn hàng, giao hàng đúng địa chỉ người nhận và hỗ trợ giải
            quyết khi có sai sót hoặc yêu cầu đổi trả.
          </li>
          <li>
            Thống kê doanh thu và sản lượng bán chạy phục vụ quản trị vận hành
            nội bộ.
          </li>
        </ul>
      ),
    },
    {
      title: "Cơ chế bảo vệ dữ liệu đang áp dụng",
      content: (
        <>
          <ul className="list-disc pl-5 space-y-1.5">
            <li>
              Mật khẩu người dùng được băm bằng thuật toán{" "}
              <strong>BCrypt</strong> và không bao giờ trả ngược qua API.
            </li>
            <li>
              Xác thực API bằng <strong>JWT (Bearer Token)</strong> có thời hạn
              và kiểm tra trạng thái tài khoản trực tiếp từ cơ sở dữ liệu; tài
              khoản bị khóa sẽ bị từ chối truy cập ngay lập tức.
            </li>
            <li>
              Áp dụng phân quyền theo 4 vai trò (Quản trị viên, Nhân viên bán
              hàng, Nhân viên kho, Khách hàng) và kiểm tra quyền sở hữu dữ liệu
              giỏ hàng, sổ địa chỉ, đơn hàng của từng tài khoản khách hàng.
            </li>
          </ul>
          <p className="text-xs text-gray-500 pt-1">
            Lưu ý: Đây là hệ thống phục vụ đồ án học phần Thương mại điện tử;
            cửa hàng thực hiện các biện pháp bảo vệ phù hợp trong phạm vi hệ
            thống và không khuyến nghị người dùng sử dụng mật khẩu thật của các
            dịch vụ khác khi trải nghiệm bản demo.
          </p>
        </>
      ),
    },
    {
      title: "Quyền chỉnh sửa thông tin cá nhân",
      content: (
        <p>
          Khách hàng có thể tự cập nhật họ tên, email, đổi mật khẩu tại trang{" "}
          <strong>Thông tin tài khoản</strong> và thêm/sửa/xóa địa chỉ tại{" "}
          <strong>Sổ địa chỉ</strong>. Mọi yêu cầu hỗ trợ khác về dữ liệu tài
          khoản vui lòng liên hệ <strong>{STORE_INFO.supportEmail}</strong>.
        </p>
      ),
    },
  ];

  return (
    <InfoPageLayout
      breadcrumbLabel="Chính sách bảo mật"
      title="Chính sách bảo mật thông tin"
      subtitle="Phạm vi thu thập, mục đích sử dụng và các biện pháp bảo vệ dữ liệu đang được triển khai tại Góc Bút."
      sections={sections}
    />
  );
}

export default PrivacyPolicyPage;
