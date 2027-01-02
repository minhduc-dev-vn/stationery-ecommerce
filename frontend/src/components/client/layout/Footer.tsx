import { Link } from "react-router-dom";
import { STORE_INFO } from "../../../config/storeInfo";

function Footer() {
  return (
    <footer className="bg-gray-50 border-t border-gray-200 px-[15px]">
      <div className="mx-auto w-full max-w-[1200px]">
        <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-5 gap-8 py-8">
          <div className="col-span-2 md:col-span-3 lg:col-span-1 space-y-3">
            <Link to="/" className="inline-block">
              <span className="text-xl font-extrabold tracking-tight text-[#C62028]">
                GÓC BÚT
              </span>
            </Link>
            <p className="text-sm text-gray-500 leading-relaxed">
              Góc Bút — Cửa hàng văn phòng phẩm trực tuyến cung cấp bút viết,
              sổ tay, giấy in và dụng cụ học tập, văn phòng.
            </p>
            <div className="text-xs text-gray-500 space-y-1">
              <p>Email: {STORE_INFO.supportEmail}</p>
              <p>Giờ làm việc: {STORE_INFO.workingHours}</p>
            </div>
            <div>
              <Link
                to="/about"
                className="text-xs font-semibold text-[#C62028] hover:underline"
              >
                Tìm hiểu về Góc Bút →
              </Link>
            </div>
          </div>

          <div className="text-left space-y-3">
            <h5 className="font-bold text-black uppercase text-sm">Mua sắm</h5>
            <ul className="text-[0.88rem] space-y-2.5">
              <li>
                <Link
                  to="/"
                  className="text-gray-500 font-medium hover:text-black"
                >
                  Trang chủ
                </Link>
              </li>
              <li>
                <Link
                  to="/products/all"
                  className="text-gray-500 font-medium hover:text-black"
                >
                  Tất cả sản phẩm
                </Link>
              </li>
              <li>
                <Link
                  to="/sale"
                  className="text-gray-500 font-medium hover:text-black"
                >
                  Khuyến mãi
                </Link>
              </li>
              <li>
                <Link
                  to="/vouchers"
                  className="text-gray-500 font-medium hover:text-black"
                >
                  Mã giảm giá
                </Link>
              </li>
              <li>
                <Link
                  to="/cart"
                  className="text-gray-500 font-medium hover:text-black"
                >
                  Giỏ hàng
                </Link>
              </li>
            </ul>
          </div>

          <div className="text-left space-y-3">
            <h5 className="font-bold text-black uppercase text-sm">
              Tài khoản
            </h5>
            <ul className="text-[0.88rem] space-y-2.5">
              <li>
                <Link
                  to="/login"
                  className="text-gray-500 font-medium hover:text-black"
                >
                  Đăng nhập khách hàng
                </Link>
              </li>
              <li>
                <Link
                  to="/register"
                  className="text-gray-500 font-medium hover:text-black"
                >
                  Đăng ký tài khoản
                </Link>
              </li>
              <li>
                <Link
                  to="/account"
                  className="text-gray-500 font-medium hover:text-black"
                >
                  Thông tin tài khoản
                </Link>
              </li>
              <li>
                <Link
                  to="/admin/login"
                  className="text-gray-500 font-medium hover:text-black"
                >
                  Cổng quản trị &amp; nhân viên
                </Link>
              </li>
            </ul>
          </div>

          <div className="text-left space-y-3">
            <h5 className="font-bold text-black uppercase text-sm">
              Chính sách
            </h5>
            <ul className="text-[0.88rem] space-y-2.5">
              <li>
                <Link
                  to="/shipping-policy"
                  className="text-gray-500 font-medium hover:text-black"
                >
                  Chính sách giao hàng
                </Link>
              </li>
              <li>
                <Link
                  to="/return-policy"
                  className="text-gray-500 font-medium hover:text-black"
                >
                  Đổi trả &amp; hoàn tiền
                </Link>
              </li>
              <li>
                <Link
                  to="/payment-policy"
                  className="text-gray-500 font-medium hover:text-black"
                >
                  Chính sách thanh toán
                </Link>
              </li>
              <li>
                <Link
                  to="/privacy-policy"
                  className="text-gray-500 font-medium hover:text-black"
                >
                  Chính sách bảo mật
                </Link>
              </li>
            </ul>
          </div>

          <div className="text-left space-y-3">
            <h5 className="font-bold text-black uppercase text-sm">
              Hỗ trợ khách hàng
            </h5>
            <ul className="text-[0.88rem] space-y-2.5">
              <li>
                <Link
                  to="/faq"
                  className="text-gray-500 font-medium hover:text-black"
                >
                  Câu hỏi thường gặp
                </Link>
              </li>
              <li>
                <Link
                  to="/contact"
                  className="text-gray-500 font-medium hover:text-black"
                >
                  Liên hệ hỗ trợ
                </Link>
              </li>
              <li>
                <Link
                  to="/order"
                  className="text-gray-500 font-medium hover:text-black"
                >
                  Theo dõi đơn hàng
                </Link>
              </li>
              <li>
                <Link
                  to="/address"
                  className="text-gray-500 font-medium hover:text-black"
                >
                  Sổ địa chỉ giao hàng
                </Link>
              </li>
            </ul>
          </div>
        </div>

        <div className="py-4 border-t border-gray-200 text-center">
          <p className="text-sm font-medium text-gray-500">
            © Góc Bút — Đồ án Thương mại điện tử
          </p>
        </div>
      </div>
    </footer>
  );
}

export default Footer;
