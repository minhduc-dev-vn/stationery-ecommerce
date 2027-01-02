import { Link } from "react-router-dom";
import useGetActiveDiscountProducts from "../../../hooks/client/useGetActiveDiscountProducts";
import useGetActiveProducts from "../../../hooks/client/useGetActiveProducts";
import useGetBestsellerProducts from "../../../hooks/client/useGetBestsellerProducts";
import useGetCategories from "../../../hooks/client/useGetCategories";
import useGetCurrentUser from "../../../hooks/useGetCurrentUser";
import { isCustomerRole } from "../../../utils/auth";
import Loading from "../../Loading";
import ProductCard from "../product/ProductCard";
import ServiceFeature from "./ServiceFeature";

function Home() {
  const { user } = useGetCurrentUser("client");
  const { categories, isLoading: categoriesLoading } = useGetCategories();
  const { products: discountedProducts, isLoading: discountLoading } =
    useGetActiveDiscountProducts({ page: 1 });
  const { products: activeProducts, isLoading: activeLoading } =
    useGetActiveProducts({ page: 1 });
  const { products: bestsellerProducts } = useGetBestsellerProducts();

  const isLoggedInCustomer = Boolean(user && isCustomerRole(user.role));
  const verifiedBestsellers = bestsellerProducts.filter(
    (product) => (product.totalSold ?? 0) > 0
  );

  return (
    <div className="bg-[#F8F9FB]">
      {/* Hero Banner Góc Bút */}
      <section className="px-[15px] pt-6 pb-8">
        <div className="max-w-[1200px] mx-auto bg-gradient-to-r from-[#C62028] to-[#9b161d] text-white rounded-lg p-6 sm:p-10 shadow-sm flex flex-col md:flex-row items-start md:items-center justify-between gap-6">
          <div className="space-y-2.5 max-w-2xl">
            <p className="text-xs font-semibold uppercase tracking-widest text-red-100">
              Góc Bút — Văn phòng phẩm chính hãng
            </p>
            <h1 className="text-2xl sm:text-4xl font-extrabold leading-tight">
              {isLoggedInCustomer && user
                ? `Xin chào ${user.fullname}, sẵn sàng mua sắm!`
                : "Đầy đủ bút viết, sổ tay, giấy in & dụng cụ văn phòng"}
            </h1>
            <p className="text-sm sm:text-base text-red-50 leading-relaxed">
              Giá niêm yết rõ ràng theo từng đơn vị bán (cây, quyển, ram, hộp),
              quy cách minh bạch, hỗ trợ giao hàng tận nơi và thanh toán khi
              nhận hàng (COD).
            </p>
          </div>

          <div className="flex flex-wrap gap-3 shrink-0">
            <Link
              to="/products/all"
              className="px-5 py-2.5 rounded-sm bg-white text-[#C62028] text-sm font-bold hover:bg-red-50 transition-colors"
            >
              Khám phá sản phẩm
            </Link>
            <Link
              to="/sale"
              className="px-5 py-2.5 rounded-sm border border-white/70 text-white text-sm font-semibold hover:bg-white/10 transition-colors"
            >
              Ưu đãi đang giảm
            </Link>
          </div>
        </div>
      </section>

      {/* Danh mục văn phòng phẩm */}
      <section className="px-[15px] pb-8">
        <div className="max-w-[1200px] mx-auto space-y-4">
          <div className="flex items-center justify-between gap-2">
            <h2 className="text-lg sm:text-xl font-bold text-gray-900">
              Danh mục văn phòng phẩm
            </h2>
            <Link
              to="/products/all"
              className="text-sm font-medium text-[#C62028] hover:underline"
            >
              Xem tất cả →
            </Link>
          </div>

          {categoriesLoading ? (
            <Loading height={20} size={28} color="#C62028" thickness={3} />
          ) : (
            <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
              {categories.map((cat) => (
                <Link
                  key={cat.id}
                  to={`/products/${cat.slug}`}
                  className="bg-white border border-gray-200 rounded-md p-4 sm:p-5 hover:border-[#C62028] hover:shadow-xs transition-all flex flex-col justify-between gap-2"
                >
                  <p className="font-bold text-gray-900 text-sm sm:text-base">
                    {cat.name}
                  </p>
                  <span className="text-xs font-medium text-[#C62028]">
                    Khám phá danh mục →
                  </span>
                </Link>
              ))}
            </div>
          )}
        </div>
      </section>

      {/* Sản phẩm khuyến mãi */}
      <section className="px-[15px] pb-10">
        <div className="max-w-[1200px] mx-auto space-y-4">
          <div className="flex items-center justify-between gap-2">
            <div>
              <h2 className="text-lg sm:text-xl font-bold text-gray-900">
                Ưu đãi đang giảm giá
              </h2>
              <p className="text-xs text-gray-500">
                Tiết kiệm trực tiếp bằng tiền mặt trên mỗi đơn vị bán
              </p>
            </div>
            <Link
              to="/sale"
              className="text-sm font-medium text-[#C62028] hover:underline"
            >
              Xem tất cả →
            </Link>
          </div>

          {discountLoading ? (
            <Loading height={30} size={32} color="#C62028" thickness={3} />
          ) : discountedProducts.length > 0 ? (
            <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-4">
              {discountedProducts.slice(0, 8).map((product) => (
                <ProductCard key={product.id} product={product} />
              ))}
            </div>
          ) : (
            <p className="text-sm text-gray-500">
              Hiện chưa có sản phẩm giảm giá.
            </p>
          )}
        </div>
      </section>

      {/* Sản phẩm bán chạy (chỉ hiển thị khi có dữ liệu bán thực tế từ đơn giao thành công) */}
      {verifiedBestsellers.length > 0 && (
        <section className="px-[15px] pb-10">
          <div className="max-w-[1200px] mx-auto space-y-4">
            <div className="flex items-center justify-between gap-2">
              <h2 className="text-lg sm:text-xl font-bold text-gray-900">
                Sản phẩm bán chạy
              </h2>
              <Link
                to="/products/all?sort=bestseller"
                className="text-sm font-medium text-[#C62028] hover:underline"
              >
                Xem thêm →
              </Link>
            </div>
            <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-4">
              {verifiedBestsellers.slice(0, 4).map((product) => (
                <ProductCard key={product.id} product={product} />
              ))}
            </div>
          </div>
        </section>
      )}

      {/* Tất cả sản phẩm văn phòng phẩm */}
      <section className="px-[15px] pb-12">
        <div className="max-w-[1200px] mx-auto space-y-4">
          <div className="flex items-center justify-between gap-2">
            <h2 className="text-lg sm:text-xl font-bold text-gray-900">
              Sản phẩm nổi bật tại Góc Bút
            </h2>
            <Link
              to="/products/all"
              className="text-sm font-medium text-[#C62028] hover:underline"
            >
              Xem toàn bộ cửa hàng →
            </Link>
          </div>

          {activeLoading ? (
            <Loading height={30} size={32} color="#C62028" thickness={3} />
          ) : (
            <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-4">
              {activeProducts.slice(0, 12).map((product) => (
                <ProductCard key={product.id} product={product} />
              ))}
            </div>
          )}
        </div>
      </section>

      <ServiceFeature />
    </div>
  );
}

export default Home;
