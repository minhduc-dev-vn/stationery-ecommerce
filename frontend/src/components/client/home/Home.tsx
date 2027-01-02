import { Link } from "react-router-dom";
import useGetCategories from "../../../hooks/client/useGetCategories";
import useGetCurrentUser from "../../../hooks/useGetCurrentUser";
import useLogout from "../../../hooks/useLogout";
import { isCustomerRole } from "../../../utils/auth";
import ServiceFeature from "./ServiceFeature";

function Home() {
  const { user } = useGetCurrentUser("client");
  const { categories, isLoading: categoriesLoading } = useGetCategories();
  const { handleLogout, isLoading: logoutLoading } = useLogout();
  const isLoggedInCustomer = Boolean(user && isCustomerRole(user.role));

  return (
    <div className="bg-[#F8F9FB]">
      <section className="px-4 py-10 sm:py-14">
        <div className="max-w-[1200px] mx-auto bg-white border border-gray-200 rounded-lg p-6 sm:p-10 shadow-xs space-y-6">
          <div className="space-y-2 max-w-2xl">
            <p className="text-xs font-semibold uppercase tracking-widest text-[#C62028]">
              Góc Bút — Cửa hàng văn phòng phẩm
            </p>
            <h1 className="text-2xl sm:text-3xl font-bold text-gray-900">
              {isLoggedInCustomer && user
                ? `Xin chào, ${user.fullname}!`
                : "Chào mừng đến với Góc Bút"}
            </h1>
            <p className="text-sm sm:text-base text-gray-600 leading-relaxed">
              Hệ thống thương mại điện tử chuyên cung cấp bút viết, sổ tay,
              giấy in và dụng cụ học tập, văn phòng. Frontend đã kết nối trực
              tiếp với backend Góc Bút và cơ chế xác thực JWT.
            </p>
          </div>

          <div className="flex flex-wrap gap-3">
            {isLoggedInCustomer ? (
              <>
                <Link
                  to="/account"
                  className="px-5 py-2.5 rounded-sm bg-[#C62028] text-white text-sm font-semibold hover:bg-[#a91a21]"
                >
                  Thông tin tài khoản
                </Link>
                <Link
                  to="/order"
                  className="px-5 py-2.5 rounded-sm border border-gray-300 bg-white text-gray-800 text-sm font-medium hover:bg-gray-50"
                >
                  Đơn hàng của tôi
                </Link>
                <Link
                  to="/address"
                  className="px-5 py-2.5 rounded-sm border border-gray-300 bg-white text-gray-800 text-sm font-medium hover:bg-gray-50"
                >
                  Sổ địa chỉ
                </Link>
                <button
                  type="button"
                  disabled={logoutLoading}
                  onClick={() => handleLogout("client")}
                  className="px-5 py-2.5 rounded-sm border border-red-200 bg-red-50 text-[#C62028] text-sm font-semibold hover:bg-red-100 cursor-pointer disabled:opacity-60"
                >
                  Đăng xuất
                </button>
              </>
            ) : (
              <>
                <Link
                  to="/login"
                  className="px-5 py-2.5 rounded-sm bg-[#C62028] text-white text-sm font-semibold hover:bg-[#a91a21]"
                >
                  Đăng nhập khách hàng
                </Link>
                <Link
                  to="/register"
                  className="px-5 py-2.5 rounded-sm border border-gray-300 bg-white text-gray-800 text-sm font-semibold hover:bg-gray-50"
                >
                  Đăng ký tài khoản
                </Link>
                <Link
                  to="/admin/login"
                  className="px-5 py-2.5 rounded-sm border border-gray-200 bg-gray-50 text-gray-600 text-sm font-medium hover:bg-gray-100"
                >
                  Cổng quản trị &amp; nhân viên
                </Link>
              </>
            )}
          </div>
        </div>
      </section>

      <section className="px-4 pb-10">
        <div className="max-w-[1200px] mx-auto space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h2 className="text-lg font-bold text-gray-900">
              Danh mục văn phòng phẩm đang kinh doanh
            </h2>
            <span className="text-xs text-gray-500">
              Dữ liệu trực tiếp từ API Góc Bút
            </span>
          </div>

          {categoriesLoading ? (
            <p className="text-sm text-gray-500">Đang tải danh mục...</p>
          ) : categories.length > 0 ? (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
              {categories.map((cat) => (
                <Link
                  key={cat.id}
                  to={`/products/${cat.slug}`}
                  className="bg-white border border-gray-200 rounded-md p-5 hover:border-[#C62028] transition-colors flex flex-col justify-between gap-2"
                >
                  <p className="font-semibold text-gray-900">{cat.name}</p>
                  <span className="text-xs font-medium text-[#C62028]">
                    Xem danh mục →
                  </span>
                </Link>
              ))}
            </div>
          ) : (
            <p className="text-sm text-gray-500">
              Hiện chưa có danh mục khả dụng.
            </p>
          )}

          <div className="bg-white border border-dashed border-gray-300 rounded-md p-4 text-xs sm:text-sm text-gray-600">
            Giao diện trưng bày chi tiết sản phẩm, tìm kiếm, lọc giá và giỏ hàng
            văn phòng phẩm sẽ được hoàn thiện trong các bước <strong>T07</strong>{" "}
            và <strong>T08</strong>.
          </div>
        </div>
      </section>

      <ServiceFeature />
    </div>
  );
}

export default Home;
