import { Link } from "react-router-dom";
import InfoPageLayout, {
  type InfoSection,
} from "../../components/client/info/InfoPageLayout";
import { STORE_INFO } from "../../config/storeInfo";

function ReturnPolicyPage() {
  const sections: InfoSection[] = [
    {
      title: "Phân biệt tự hủy đơn trên website và yêu cầu đổi trả",
      content: (
        <ul className="list-disc pl-5 space-y-1.5">
          <li>
            <strong>Tự hủy đơn trực tuyến:</strong> Áp dụng cho đơn hàng COD
            đang ở trạng thái <strong>Chờ xác nhận</strong>. Khách hàng có thể
            chủ động hủy trực tiếp tại trang{" "}
            <Link to="/order" className="text-[#C62028] hover:underline">
              Đơn hàng của tôi
            </Link>{" "}
            và tồn kho sẽ được hoàn lại ngay.
          </li>
          <li>
            <strong>Đổi trả sau khi nhận hàng:</strong> Website hiện chưa có
            chức năng gửi yêu cầu đổi trả tự động. Mọi yêu cầu đổi trả hoặc hoàn
            tiền sau khi giao hàng được tiếp nhận và xử lý thông qua bộ phận hỗ
            trợ khách hàng.
          </li>
        </ul>
      ),
    },
    {
      title: "Điều kiện và thời hạn áp dụng đổi trả",
      content: (
        <ul className="list-disc pl-5 space-y-1.5">
          <li>
            Thời hạn tiếp nhận yêu cầu: Trong vòng <strong>7 ngày</strong> kể từ
            ngày đơn hàng được giao thành công (48 giờ đối với trường hợp thiếu
            hàng hoặc hư hại ngoại quan khi giao nhận).
          </li>
          <li>
            Trường hợp được hỗ trợ: Giao sai sản phẩm, sai quy cách/đơn vị bán,
            thiếu số lượng, sản phẩm lỗi kỹ thuật từ nhà sản xuất (bút tắc mực,
            dập ghim hỏng cơ cấu, bìa rách vỡ) hoặc hư hỏng do vận chuyển.
          </li>
          <li>
            Sản phẩm đổi trả cần còn nguyên vẹn bao bì, đầy đủ phụ kiện/số lượng
            trong bộ hoặc hộp và chưa qua sử dụng (ngoại trừ kiểm tra lỗi mực
            hoặc cơ cấu).
          </li>
        </ul>
      ),
    },
    {
      title: "Quy trình liên hệ và xử lý đổi trả",
      content: (
        <ol className="list-decimal pl-5 space-y-1.5">
          <li>
            Khách hàng gửi mã đơn hàng, mô tả lỗi và ảnh chụp thực tế về email{" "}
            <strong>{STORE_INFO.supportEmail}</strong> hoặc liên hệ{" "}
            <strong>{STORE_INFO.hotline}</strong>.
          </li>
          <li>
            Nhân viên bán hàng xác minh đơn hàng và phản hồi phương án đổi sản
            phẩm mới hoặc hoàn tiền trong vòng 1–2 ngày làm việc.
          </li>
          <li>
            Sau khi tiếp nhận lại hàng hoàn đạt điều kiện, quản trị viên/nhân
            viên cập nhật trạng thái đơn sang <strong>Trả hàng</strong> trên hệ
            thống và thực hiện đổi hàng hoặc hoàn tiền theo thỏa thuận với khách
            hàng.
          </li>
        </ol>
      ),
    },
    {
      title: "Hoàn tiền đối với đơn hàng trả lại",
      content: (
        <p>
          Với đơn hàng thanh toán COD, việc hoàn tiền (nếu khách không chọn đổi
          sản phẩm tương đương) được thực hiện bằng chuyển khoản ngân hàng hoặc
          tiền mặt theo xác nhận của bộ phận hỗ trợ sau khi kiểm tra hàng hoàn.
        </p>
      ),
    },
  ];

  return (
    <InfoPageLayout
      breadcrumbLabel="Chính sách đổi trả & hoàn tiền"
      title="Chính sách đổi trả và hoàn tiền"
      subtitle="Hướng dẫn phân biệt tự hủy đơn trên website và quy trình tiếp nhận đổi trả qua bộ phận hỗ trợ Góc Bút."
      sections={sections}
    />
  );
}

export default ReturnPolicyPage;
