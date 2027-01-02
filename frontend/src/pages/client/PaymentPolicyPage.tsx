import InfoPageLayout, {
  type InfoSection,
} from "../../components/client/info/InfoPageLayout";

function PaymentPolicyPage() {
  const sections: InfoSection[] = [
    {
      title: "Thanh toán khi nhận hàng (COD) — Phương thức chính",
      content: (
        <>
          <p>
            <strong>COD (Cash on Delivery)</strong> là phương thức thanh toán
            hoạt động chính của Góc Bút. Khách hàng đặt hàng trên website và
            thanh toán trực tiếp bằng tiền mặt cho nhân viên giao hàng sau khi
            nhận đúng gói hàng.
          </p>
          <p>
            Ngay khi đơn COD được tạo thành công, hệ thống tự động giữ tồn kho
            tương ứng và chốt cố định tên sản phẩm, đơn vị bán, quy cách, giá
            bán và mức giảm giá tại thời điểm đặt hàng.
          </p>
        </>
      ),
    },
    {
      title: "Ví điện tử MoMo — Giai đoạn tích hợp thử nghiệm",
      content: (
        <>
          <p>
            Tùy chọn thanh toán qua <strong>MoMo Sandbox</strong> hiện chỉ phục
            vụ mục đích tích hợp kỹ thuật và kiểm thử trong phạm vi đồ án,{" "}
            <strong>chưa vận hành thanh toán thương mại thực tế</strong>.
          </p>
          <p>
            Khi sử dụng chức năng mua hàng thông thường hoặc demo nghiệp vụ,
            khách hàng vui lòng chọn phương thức thanh toán khi nhận hàng (COD).
          </p>
        </>
      ),
    },
    {
      title: "Đơn vị tiền tệ và nguyên tắc tính tổng thanh toán",
      content: (
        <ul className="list-disc pl-5 space-y-1.5">
          <li>
            Tất cả giá bán và mức giảm giá được niêm yết bằng{" "}
            <strong>Việt Nam Đồng (VNĐ)</strong> theo từng đơn vị bán cụ thể.
          </li>
          <li>
            Tổng tiền thanh toán luôn do máy chủ tính lại trực tiếp từ dữ liệu
            sản phẩm trong cơ sở dữ liệu khi tạo đơn, đảm bảo không bị sai lệch
            từ phía trình duyệt.
          </li>
          <li>
            Các sản phẩm đã hết hàng hoặc ngừng kinh doanh sẽ không thể thêm vào
            giỏ hoặc thanh toán.
          </li>
        </ul>
      ),
    },
  ];

  return (
    <InfoPageLayout
      breadcrumbLabel="Chính sách thanh toán"
      title="Chính sách thanh toán"
      subtitle="Thông tin minh bạch về phương thức thanh toán COD, trạng thái tích hợp thử nghiệm MoMo và nguyên tắc chốt giá đơn hàng."
      sections={sections}
    />
  );
}

export default PaymentPolicyPage;
