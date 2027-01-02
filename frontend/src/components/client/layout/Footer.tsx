import { Link } from "react-router-dom";

function Footer() {
  return (
    <footer className="bg-gray-50 border-t border-gray-200 px-[15px]">
      <div className="mx-auto w-full max-w-[1200px]">
        <div className="grid grid-cols-2 gap-8 md:grid-cols-4 py-8">
          <div className="col-span-full lg:col-span-1 space-y-3">
            <Link to="/" className="inline-block">
              <span className="text-xl font-extrabold tracking-tight text-[#C62028]">
                GÓC BÚT
              </span>
            </Link>
            <p className="text-sm text-gray-500">
              Góc Bút — Cửa hàng văn phòng phẩm trực tuyến cung cấp bút viết,
              sổ tay, giấy in và dụng cụ học tập, văn phòng.
            </p>
          </div>

          <div className="lg:mx-auto text-left space-y-3">
            <h5 className="relative font-bold text-black uppercase text-sm">
              Các trang
            </h5>
            <ul className="text-[0.9rem] space-y-3">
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
                  to="/cart"
                  className="text-gray-500 font-medium hover:text-black"
                >
                  Giỏ hàng
                </Link>
              </li>
            </ul>
          </div>

          <div className="lg:mx-auto text-left space-y-3">
            <h5 className="relative font-bold text-black uppercase text-sm">
              Tài khoản
            </h5>
            <ul className="text-[0.9rem] space-y-3">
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
                  to="/admin/login"
                  className="text-gray-500 font-medium hover:text-black"
                >
                  Cổng quản trị &amp; nhân viên
                </Link>
              </li>
            </ul>
          </div>

          <div className="lg:mx-auto text-left space-y-3">
            <h5 className="relative font-bold text-black uppercase text-sm">
              Hỗ trợ
            </h5>
            <ul className="text-[0.9rem] space-y-3">
              <li>
                <Link
                  to="/"
                  className="text-gray-500 font-medium hover:text-black"
                >
                  Chính sách đổi - trả - hoàn tiền
                </Link>
              </li>
              <li>
                <Link
                  to="/"
                  className="text-gray-500 font-medium hover:text-black"
                >
                  Chính sách bảo mật tài khoản
                </Link>
              </li>
              <li>
                <Link
                  to="/"
                  className="text-gray-500 font-medium hover:text-black"
                >
                  Chính sách vận chuyển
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
