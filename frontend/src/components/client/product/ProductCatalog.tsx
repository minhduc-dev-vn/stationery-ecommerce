import { useState } from "react";
import { FiFilter, FiX } from "react-icons/fi";
import { Link, useParams, useSearchParams } from "react-router-dom";
import useGetCategories from "../../../hooks/client/useGetCategories";
import useGetProductsByCategory from "../../../hooks/client/useGetProductsByCategory";
import Loading from "../../Loading";
import AdvancedSearch from "../AdvancedSearch";
import BreadCrumb from "../BreadCrumb";
import Pagination from "../Pagination";
import ProductCard from "./ProductCard";

interface Props {
  discountedOnly?: boolean;
}

function ProductCatalog({ discountedOnly = false }: Props) {
  const { slug } = useParams();
  const [searchParams, setSearchParams] = useSearchParams();
  const [filterOpen, setFilterOpen] = useState(false);

  const page = Math.max(1, parseInt(searchParams.get("page") || "1", 10) || 1);
  const q = searchParams.get("q");
  const sort = searchParams.get("sort") || "";
  const min = searchParams.get("min");
  const max = searchParams.get("max");

  const { categories } = useGetCategories();
  const { products, totalPages, totalItems, isLoading, error, mutate } =
    useGetProductsByCategory(slug, {
      page,
      q,
      sort: sort || null,
      min,
      max,
      discountedOnly,
    });

  const currentCategory =
    !discountedOnly && slug && slug !== "all"
      ? categories.find((c) => c.slug === slug)
      : undefined;

  const headingTitle = discountedOnly
    ? "Sản phẩm khuyến mãi"
    : currentCategory
    ? currentCategory.name
    : q
    ? `Kết quả tìm kiếm: "${q}"`
    : "Tất cả sản phẩm văn phòng phẩm";

  const updateParam = (key: string, value: string) => {
    const next = new URLSearchParams(searchParams.toString());
    if (!value) {
      next.delete(key);
    } else {
      next.set(key, value);
    }
    next.set("page", "1");
    setSearchParams(next);
  };

  const clearAllFilters = () => {
    setSearchParams(new URLSearchParams({ page: "1" }));
  };

  const hasFilters = Boolean(q || min || max || sort);

  return (
    <div className="bg-[#F8F9FB] min-h-[70vh] pb-12">
      <BreadCrumb
        items={[
          { name: "Trang chủ", href: "/" },
          { name: headingTitle },
        ]}
      />

      <div className="max-w-[1200px] mx-auto px-[15px] space-y-5">
        {/* Danh mục chuyển nhanh */}
        <div className="flex flex-wrap items-center gap-2">
          <Link
            to="/products/all"
            className={`px-3.5 py-1.5 rounded-full text-xs sm:text-sm font-medium border transition-colors ${
              !discountedOnly && (!slug || slug === "all")
                ? "bg-[#C62028] text-white border-[#C62028]"
                : "bg-white text-gray-700 border-gray-300 hover:border-[#C62028]"
            }`}
          >
            Tất cả
          </Link>
          {categories.map((cat) => (
            <Link
              key={cat.id}
              to={`/products/${cat.slug}`}
              className={`px-3.5 py-1.5 rounded-full text-xs sm:text-sm font-medium border transition-colors ${
                !discountedOnly && slug === cat.slug
                  ? "bg-[#C62028] text-white border-[#C62028]"
                  : "bg-white text-gray-700 border-gray-300 hover:border-[#C62028]"
              }`}
            >
              {cat.name}
            </Link>
          ))}
          <Link
            to="/sale"
            className={`px-3.5 py-1.5 rounded-full text-xs sm:text-sm font-medium border transition-colors ${
              discountedOnly
                ? "bg-[#C62028] text-white border-[#C62028]"
                : "bg-white text-[#C62028] border-red-200 hover:border-[#C62028]"
            }`}
          >
            Đang giảm giá
          </Link>
        </div>

        {/* Thanh tiêu đề + lọc giá + sắp xếp */}
        <div className="bg-white border border-gray-200 rounded-md p-4 flex flex-wrap items-center justify-between gap-3">
          <div>
            <h1 className="text-lg sm:text-xl font-bold text-gray-900">
              {headingTitle}
            </h1>
            <p className="text-xs text-gray-500 mt-0.5">
              Hiển thị {products.length} / {totalItems} sản phẩm
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2.5">
            <button
              type="button"
              onClick={() => setFilterOpen(true)}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 border border-gray-300 rounded-sm text-sm font-medium text-gray-700 hover:border-[#C62028] bg-white cursor-pointer"
            >
              <FiFilter size={15} /> Lọc khoảng giá
            </button>

            <select
              aria-label="Sắp xếp sản phẩm"
              value={sort}
              onChange={(e) => updateParam("sort", e.target.value)}
              className="border border-gray-300 rounded-sm px-3 py-1.5 text-sm bg-white outline-none focus:border-gray-500"
            >
              <option value="">Mới nhất</option>
              <option value="price-asc">Giá thực bán: Thấp đến cao</option>
              <option value="price-desc">Giá thực bán: Cao đến thấp</option>
              <option value="bestseller">Bán chạy nhất</option>
            </select>

            {hasFilters && (
              <button
                type="button"
                onClick={clearAllFilters}
                className="inline-flex items-center gap-1 px-3 py-1.5 text-xs font-medium bg-gray-100 hover:bg-gray-200 text-gray-700 rounded-sm cursor-pointer"
              >
                <FiX size={14} /> Xóa bộ lọc
              </button>
            )}
          </div>
        </div>

        {/* Danh sách sản phẩm */}
        {isLoading ? (
          <div className="py-16 bg-white rounded-md border border-gray-200">
            <Loading height={40} size={36} color="#C62028" thickness={3} />
          </div>
        ) : error ? (
          <div className="bg-white border border-gray-200 rounded-md p-8 text-center space-y-3">
            <p className="text-sm text-red-600 font-medium">
              Không thể tải danh sách sản phẩm lúc này.
            </p>
            <button
              type="button"
              onClick={() => mutate()}
              className="px-4 py-2 bg-[#C62028] text-white text-sm font-medium rounded-sm cursor-pointer"
            >
              Thử lại
            </button>
          </div>
        ) : products.length === 0 ? (
          <div className="bg-white border border-gray-200 rounded-md p-10 text-center space-y-3">
            <p className="text-sm text-gray-600">
              Không tìm thấy sản phẩm văn phòng phẩm nào phù hợp.
            </p>
            {hasFilters && (
              <button
                type="button"
                onClick={clearAllFilters}
                className="px-4 py-2 bg-[#C62028] text-white text-sm font-medium rounded-sm cursor-pointer"
              >
                Xem tất cả sản phẩm
              </button>
            )}
          </div>
        ) : (
          <>
            <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-4">
              {products.map((product) => (
                <ProductCard key={product.id} product={product} />
              ))}
            </div>

            <Pagination
              totalPages={totalPages}
              currentPage={page}
              totalItems={totalItems}
            />
          </>
        )}
      </div>

      <AdvancedSearch
        isOpen={filterOpen}
        onToggleMenu={() => setFilterOpen((prev) => !prev)}
      />
    </div>
  );
}

export default ProductCatalog;
