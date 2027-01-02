import InfoPageLayout, {
  type InfoSection,
} from "../../components/client/info/InfoPageLayout";
import { STORE_INFO } from "../../config/storeInfo";

function ShippingPolicyPage() {
  const sections: InfoSection[] = [
    {
      title: "Phạm vi và quy trình giao hàng",
      content: (
        <>
          <p>
            Góc Bút tiếp nhận đơn hàng trực tuyến và xử lý đóng gói tại kho theo
            thông tin người nhận, số điện thoại và địa chỉ khách hàng cung cấp
            tại bước thanh toán.
          </p>
          <p>
            Hệ thống hiện chưa tích hợp API tính cước hay tra cứu vận đơn trực
            tiếp từ đơn vị vận chuyển bên thứ ba; trạng thái giao nhận được nhân
            viên cửa hàng cập nhật trực tiếp trên hệ thống quản lý đơn hàng.
          </p>
        </>
      ),
    },
    {
      title: "Thời gian xử lý và giao hàng dự kiến",
      content: (
        <ul className="list-disc pl-5 space-y-1.5">
          <li>
            <strong>Xác nhận &amp; đóng gói:</strong> Trong vòng 24 giờ làm việc
            kể từ khi khách hàng đặt đơn (theo khung giờ{" "}
            {STORE_INFO.workingHours}).
          </li>
          <li>
            <strong>Khu vực nội thành:</strong> Dự kiến 1–2 ngày làm việc sau
            khi đơn chuyển sang trạng thái Đang giao.
          </li>
          <li>
            <strong>Khu vực tỉnh thành khác:</strong> Dự kiến 3–5 ngày làm việc
            tùy vị trí địa lý.
          </li>
        </ul>
      ),
    },
    {
      title: "Cách tính phí giao hàng hiện tại",
      content: (
        <>
          <p>
            Tại phiên bản hiện tại của website, trang thanh toán hiển thị tổng
            giá trị đơn hàng bằng tổng tiền hàng sau giảm giá trực tiếp trên
            từng sản phẩm và <strong>chưa cộng tách phí vận chuyển riêng</strong>{" "}
            vào tổng đơn.
          </p>
          <p>
            Nếu có thỏa thuận phụ phí giao hàng đặc biệt (ví dụ đơn hàng cồng
            kềnh hoặc yêu cầu giao hỏa tốc ngoài phạm vi chuẩn), nhân viên sẽ
            liên hệ xác nhận trước với khách hàng trước khi gửi hàng.
          </p>
        </>
      ),
    },
    {
      title: "Kiểm tra hàng khi nhận",
      content: (
        <p>
          Khách hàng vui lòng kiểm tra tình trạng bao bì, đúng tên sản phẩm, đơn
          vị bán và số lượng khi nhận hàng. Nếu gói hàng có dấu hiệu rách vỡ,
          ướt nước hoặc thiếu sản phẩm, vui lòng chụp ảnh và thông báo ngay cho
          bộ phận hỗ trợ qua <strong>{STORE_INFO.supportEmail}</strong> hoặc{" "}
          <strong>{STORE_INFO.hotline}</strong>.
        </p>
      ),
    },
  ];

  return (
    <InfoPageLayout
      breadcrumbLabel="Chính sách giao hàng"
      title="Chính sách giao hàng"
      subtitle="Quy định về thời gian xử lý, cách hiển thị tổng thanh toán và kiểm tra khi nhận hàng tại Góc Bút."
      sections={sections}
    />
  );
}

export default ShippingPolicyPage;
