import { LiaEdit } from "react-icons/lia";
import { Link } from "react-router-dom";
import useGetBestsellerProducts from "../../../hooks/admin/useGetBestsellerProducts";
import {
  FALLBACK_PRODUCT_IMAGE,
  formatVnd,
  resolveProductImageUrl,
} from "../../../utils/productUtils";
import Loading from "../../Loading";

function BestsellerProduct() {
  const { products, isLoading } = useGetBestsellerProducts();

  return (
    <div className="bg-white border border-gray-200 rounded-md overflow-hidden">
      <div className="px-5 py-4 border-b border-gray-200 flex items-center justify-between flex-wrap gap-2">
        <div>
          <h3 className="text-base font-bold text-[#4a4d55]">
            Top sản phẩm văn phòng phẩm bán chạy
          </h3>
          <p className="text-xs text-gray-500 mt-0.5">
            Thống kê số đơn vị bán từ các đơn hàng đã giao thành công (trạng thái
            3)
          </p>
        </div>
        <Link
          to="/admin/products"
          className="text-xs font-semibold text-[#C62028] hover:underline"
        >
          Quản lý sản phẩm →
        </Link>
      </div>

      <div className="overflow-x-auto w-full">
        {isLoading ? (
          <div className="py-10">
            <Loading height={30} size={34} color="#C62028" thickness={3} />
          </div>
        ) : products.length === 0 ? (
          <p className="p-8 text-center text-sm text-gray-500">
            Chưa có đơn hàng giao thành công nào để thống kê top bán chạy.
          </p>
        ) : (
          <table className="w-full min-w-[820px] border-collapse text-sm">
            <thead>
              <tr className="bg-gray-50 border-b border-gray-200 text-left text-xs uppercase text-gray-600">
                <th className="py-3 px-4">Sản phẩm</th>
                <th className="py-3 px-4">Thương hiệu / Danh mục</th>
                <th className="py-3 px-4">Đơn vị &amp; Quy cách</th>
                <th className="py-3 px-4 text-right">Giá bán</th>
                <th className="py-3 px-4 text-right">Tồn kho</th>
                <th className="py-3 px-4 text-right">Đã bán</th>
                <th className="py-3 px-4 text-center">Sửa</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {products.map((product) => {
                const effectivePrice = Math.max(
                  0,
                  product.price - (product.discount || 0)
                );
                const imgUrl = resolveProductImageUrl(
                  product.images?.[0]?.image
                );

                return (
                  <tr
                    key={product.id}
                    className="hover:bg-gray-50/70 transition-colors"
                  >
                    <td className="py-3 px-4">
                      <div className="flex items-center gap-3">
                        <img
                          src={imgUrl}
                          alt={product.name}
                          onError={(e) => {
                            const el = e.currentTarget;
                            if (!el.src.endsWith(FALLBACK_PRODUCT_IMAGE)) {
                              el.src = FALLBACK_PRODUCT_IMAGE;
                            }
                          }}
                          className="w-12 h-12 rounded border border-gray-200 object-cover bg-white shrink-0"
                        />
                        <p className="font-semibold text-gray-900 line-clamp-2 max-w-[220px]">
                          {product.name}
                        </p>
                      </div>
                    </td>

                    <td className="py-3 px-4">
                      <p className="font-medium text-gray-800">
                        {product.brand?.name ?? "—"}
                      </p>
                      <p className="text-xs text-gray-500">
                        {product.category?.name ?? "—"}
                      </p>
                    </td>

                    <td className="py-3 px-4">
                      <span className="inline-block px-2 py-0.5 text-xs font-medium bg-slate-100 text-slate-700 rounded">
                        {product.saleUnit}
                      </span>
                      <p className="text-xs text-gray-500 mt-0.5 max-w-[180px] truncate">
                        {product.specification}
                      </p>
                    </td>

                    <td className="py-3 px-4 text-right whitespace-nowrap">
                      <p className="font-bold text-[#C62028]">
                        {formatVnd(effectivePrice)}
                      </p>
                      {product.discount > 0 && (
                        <del className="text-xs text-gray-400">
                          {formatVnd(product.price)}
                        </del>
                      )}
                    </td>

                    <td className="py-3 px-4 text-right whitespace-nowrap">
                      <span className="font-medium text-gray-800">
                        {(product.stock ?? 0).toLocaleString("vi-VN")}
                      </span>{" "}
                      <span className="text-xs text-gray-500">
                        {product.saleUnit}
                      </span>
                    </td>

                    <td className="py-3 px-4 text-right whitespace-nowrap">
                      <span className="font-bold text-emerald-700">
                        {(product.totalSold ?? 0).toLocaleString("vi-VN")}
                      </span>{" "}
                      <span className="text-xs text-gray-500">
                        {product.saleUnit}
                      </span>
                    </td>

                    <td className="py-3 px-4 text-center">
                      <Link
                        to={`/admin/edit-product/${product.id}`}
                        aria-label={`Chỉnh sửa ${product.name}`}
                        className="inline-flex p-1.5 text-blue-600 hover:bg-blue-50 rounded"
                      >
                        <LiaEdit size={20} />
                      </Link>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}

export default BestsellerProduct;
