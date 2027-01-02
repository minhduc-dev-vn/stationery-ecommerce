import { useState } from "react";
import { FiChevronDown } from "react-icons/fi";
import { Link } from "react-router-dom";
import InfoPageLayout from "../../components/client/info/InfoPageLayout";
import { STORE_INFO } from "../../config/storeInfo";

interface FaqItem {
  question: string;
  answer: string;
  link?: { to: string; label: string };
}

const FAQ_ITEMS: FaqItem[] = [
  {
    question: "1. Làm thế nào để đặt hàng tại Góc Bút?",
    answer:
      "Bạn chọn sản phẩm văn phòng phẩm cần mua, chọn số lượng (tối đa 15 đơn vị mỗi mặt hàng và không vượt quá tồn kho hiện có), thêm vào giỏ hàng, đăng nhập tài khoản khách hàng rồi nhập hoặc chọn địa chỉ giao hàng tại trang thanh toán để hoàn tất đơn.",
    link: { to: "/products/all", label: "Xem danh sách sản phẩm" },
  },
  {
    question: "2. Góc Bút hỗ trợ những phương thức thanh toán nào?",
    answer:
      "Hiện tại thanh toán khi nhận hàng (COD) là phương thức hoạt động chính trên website. Tùy chọn ví điện tử MoMo đang ở giai đoạn tích hợp thử nghiệm (sandbox) và chưa triển khai thanh toán thương mại chính thức.",
    link: { to: "/payment-policy", label: "Xem chính sách thanh toán" },
  },
  {
    question: "3. Thời gian giao hàng dự kiến là bao lâu?",
    answer:
      "Sau khi nhân viên xác nhận và bàn giao đơn hàng, thời gian giao hàng dự kiến từ 1–2 ngày làm việc tại khu vực nội thành và 3–5 ngày làm việc đối với các tỉnh thành khác (không tính Chủ nhật và ngày lễ).",
    link: { to: "/shipping-policy", label: "Xem chính sách giao hàng" },
  },
  {
    question: "4. Tôi theo dõi trạng thái đơn hàng ở đâu?",
    answer:
      "Sau khi đăng nhập tài khoản khách hàng, bạn truy cập mục Đơn hàng của tôi để xem danh sách đơn, mã đơn hàng, chi tiết sản phẩm đã chốt giá và trạng thái xử lý mới nhất (Chờ xác nhận, Đã xác nhận, Đang giao, Giao thành công, Đã hủy hoặc Trả hàng).",
    link: { to: "/order", label: "Mở trang Đơn hàng của tôi" },
  },
  {
    question: "5. Tôi có thể tự hủy đơn hàng trên website không?",
    answer:
      "Bạn có thể tự hủy đơn hàng COD trực tiếp trong trang chi tiết đơn hàng khi đơn đang ở trạng thái Chờ xác nhận. Hệ thống sẽ tự động hoàn lại số lượng tồn kho tương ứng. Khi đơn đã chuyển sang Đã xác nhận hoặc Đang giao, vui lòng liên hệ bộ phận hỗ trợ để được kiểm tra.",
  },
  {
    question: "6. Quy trình đổi trả sản phẩm được thực hiện như thế nào?",
    answer:
      "Website hiện chưa hỗ trợ gửi phiếu đổi trả tự động trực tuyến. Khi sản phẩm đủ điều kiện đổi trả trong vòng 7 ngày kể từ khi nhận hàng, bạn vui lòng liên hệ qua email hoặc hotline hỗ trợ kèm mã đơn hàng và ảnh chụp tình trạng thực tế để nhân viên tiếp nhận xử lý.",
    link: { to: "/return-policy", label: "Xem chính sách đổi trả & hoàn tiền" },
  },
  {
    question: "7. Cần làm gì nếu nhận sai sản phẩm, thiếu hàng hoặc hư hại?",
    answer: `Bạn nên kiểm tra ngoại quan gói hàng và số lượng ngay khi nhận. Nếu phát hiện giao nhầm mẫu, sai quy cách, thiếu số lượng hoặc sản phẩm bị móp méo, hãy chụp ảnh gói hàng cùng mã đơn và liên hệ ${STORE_INFO.supportEmail} hoặc ${STORE_INFO.hotline} trong vòng 48 giờ để được ưu tiên xử lý.`,
    link: { to: "/contact", label: "Xem thông tin liên hệ hỗ trợ" },
  },
  {
    question: "8. Cách sử dụng mã giảm giá (voucher) và quy định hoàn lượt?",
    answer:
      "Mỗi đơn hàng được áp dụng tối đa 1 mã giảm giá đang hoạt động trên tổng giá bán thực tế của sản phẩm (sau giảm giá từng sản phẩm) khi đáp ứng giá trị đơn tối thiểu và giới hạn lượt. Khi bạn hủy đơn COD hợp lệ trước lúc giao, hệ thống hoàn lại lượt sử dụng mã đúng một lần (mã đã hết hạn vẫn không dùng lại được). Đơn đã giao thành công rồi trả hàng sẽ không tự động cấp lại lượt voucher.",
    link: { to: "/vouchers", label: "Xem mã giảm giá đang có" },
  },
];

function FaqPage() {
  const [openIdx, setOpenIdx] = useState<number | null>(0);

  return (
    <InfoPageLayout
      breadcrumbLabel="Câu hỏi thường gặp"
      title="Câu hỏi thường gặp (FAQ)"
      subtitle="Giải đáp nhanh các thắc mắc phổ biến về đặt hàng, thanh toán, giao nhận, hủy đơn và đổi trả tại Góc Bút."
    >
      <div className="bg-white border border-gray-200 rounded-md divide-y divide-gray-100">
        {FAQ_ITEMS.map((item, idx) => {
          const isOpen = openIdx === idx;
          return (
            <div key={item.question}>
              <button
                type="button"
                aria-expanded={isOpen}
                onClick={() => setOpenIdx(isOpen ? null : idx)}
                className="w-full px-6 py-4 text-left flex items-center justify-between gap-4 hover:bg-gray-50 transition-colors cursor-pointer"
              >
                <span className="text-sm sm:text-base font-bold text-gray-900">
                  {item.question}
                </span>
                <FiChevronDown
                  size={18}
                  className={`shrink-0 text-gray-500 transition-transform ${
                    isOpen ? "rotate-180 text-[#C62028]" : ""
                  }`}
                />
              </button>
              {isOpen && (
                <div className="px-6 pb-5 text-sm text-gray-700 leading-relaxed space-y-2.5">
                  <p>{item.answer}</p>
                  {item.link && (
                    <Link
                      to={item.link.to}
                      className="inline-block text-xs font-semibold text-[#C62028] hover:underline"
                    >
                      {item.link.label} →
                    </Link>
                  )}
                </div>
              )}
            </div>
          );
        })}
      </div>
    </InfoPageLayout>
  );
}

export default FaqPage;
