import { IoMdAddCircle } from "react-icons/io";
import { LiaEdit } from "react-icons/lia";
import { MdOutlineVisibility, MdOutlineVisibilityOff } from "react-icons/md";
import { VscTrash } from "react-icons/vsc";
import toast from "react-hot-toast";
import { Link, useSearchParams } from "react-router-dom";
import { getApiErrorMessage } from "../../../api/httpClient";
import useDeleteProduct from "../../../hooks/admin/useDeleteProduct";
import useGetBrandsAll from "../../../hooks/admin/useGetBrandsAll";
import useGetCategories1 from "../../../hooks/admin/useGetCategories1";
import useGetProducts from "../../../hooks/admin/useGetProducts";
import useUpdateStatusProduct from "../../../hooks/admin/useUpdateStatusProduct";
import useGetCurrentUser from "../../../hooks/useGetCurrentUser";
import { USER_ROLE } from "../../../utils/auth";
import {
  FALLBACK_PRODUCT_IMAGE,
  formatVnd,
  resolveProductImageUrl,
} from "../../../utils/productUtils";
import Image from "../../Image";
import Loading from "../../Loading";
import InputSearch from "../InputSearch";
import Pagination from "../Pagination";

function Product() {
  const [searchParams, setSearchParams] = useSearchParams();
  const qFilter = searchParams.get("q") ?? "";
  const statusFilter = searchParams.get("status") ?? "";
  const categoryFilter = searchParams.get("categoryId") ?? "";
  const brandFilter = searchParams.get("brandId") ?? "";

  const { user } = useGetCurrentUser("admin");
  const isAdmin = user?.role === USER_ROLE.ADMIN;
  const isWarehouseStaff = user?.role === USER_ROLE.WAREHOUSE_STAFF;

  const {
    products,
    mutate,
    isLoading,
    error,
    totalPages,
    totalItems,
    currentPage,
    limit,
  } = useGetProducts();
  const { categories } = useGetCategories1();
  const { brands } = useGetBrandsAll();
  const { deleteProduct, isLoading: isLoadingDelete } = useDeleteProduct();
  const { updateStatusProduct, isLoading: isLoadingUpdate } =
    useUpdateStatusProduct();

  const hasActiveFilters = Boolean(
    qFilter || statusFilter || categoryFilter || brandFilter
  );

  const updateFilterParam = (key: string, value: string) => {
    const next = new URLSearchParams(searchParams.toString());
    if (value === "") {
      next.delete(key);
    } else {
      next.set(key, value);
    }
    next.set("page", "1");
    setSearchParams(next);
  };

  const handleClearFilters = () => {
    const next = new URLSearchParams();
    const currentLimit = searchParams.get("limit");
    if (currentLimit) {
      next.set("limit", currentLimit);
    }
    next.set("page", "1");
    setSearchParams(next);
  };

  const handleDelete = async (id: string, displayName: string) => {
    if (!id || !isAdmin) return;
    try {
      const confirmed = await deleteProduct(id, displayName);
      if (confirmed) {
        await mutate();
      }
    } catch (err) {
      toast.error(getApiErrorMessage(err, "Không thể xóa sản phẩm."));
      await mutate();
    }
  };

  const handleUpdateStatus = async (
    id: string,
    targetStatus: number,
    displayName: string
  ) => {
    if (!id || !isAdmin) return;
    try {
      const confirmed = await updateStatusProduct(
        id,
        targetStatus,
        displayName
      );
      if (confirmed) {
        await mutate();
      }
    } catch (err) {
      toast.error(
        getApiErrorMessage(err, "Không thể cập nhật trạng thái sản phẩm.")
      );
      await mutate();
    }
  };

  return (
    <>
      <div className="py-[1.3rem] px-[1.2rem] bg-[#f1f4f9]">
        <div className="flex justify-between items-center flex-wrap gap-[16px]">
          <div>
            <h2 className="text-xl font-bold text-[#4a4d55]">
              Quản lý sản phẩm văn phòng phẩm ({totalItems})
            </h2>
            <p className="text-xs text-gray-500 mt-0.5">
              {isAdmin
                ? "Quản lý danh mục sản phẩm, quy cách, đơn vị bán, giá bán, tồn kho và hình ảnh Góc Bút."
                : isWarehouseStaff
                ? "Chế độ xem danh sách sản phẩm và số lượng tồn kho (nhân viên kho chỉ có quyền cập nhật tồn kho chuyên biệt tại T06.3)."
                : "Chế độ xem danh sách sản phẩm văn phòng phẩm phục vụ tư vấn và xử lý đơn hàng."}
            </p>
          </div>

          {isAdmin && (
            <Link
              to="/admin/add-product"
              className="bg-[#C62028] hover:bg-[#a81a21] rounded-sm cursor-pointer text-[0.9rem] font-medium !flex px-4 py-2.5 items-center justify-center gap-1.5 text-white"
            >
              <IoMdAddCircle size={20} /> Thêm sản phẩm
            </Link>
          )}
        </div>
      </div>

      <div className="bg-white w-full border-t border-gray-200">
        <div className="p-[1.2rem] flex flex-wrap items-center gap-3 justify-between border-b border-gray-100">
          <InputSearch placeholder="Tìm theo tên, quy cách, danh mục, thương hiệu..." />

          <div className="flex flex-wrap items-center gap-2.5">
            <select
              id="product-category-filter"
              aria-label="Lọc theo danh mục"
              value={categoryFilter}
              onChange={(e) => updateFilterParam("categoryId", e.target.value)}
              className="border border-gray-300 rounded-sm px-3 py-1.5 text-sm outline-none focus:border-gray-500 bg-white"
            >
              <option value="">Tất cả danh mục</option>
              {categories.map((cat) => (
                <option key={cat.id} value={cat.id}>
                  {cat.name}
                  {cat.status === 0 ? " (Đang ẩn)" : ""}
                </option>
              ))}
            </select>

            <select
              id="product-brand-filter"
              aria-label="Lọc theo thương hiệu"
              value={brandFilter}
              onChange={(e) => updateFilterParam("brandId", e.target.value)}
              className="border border-gray-300 rounded-sm px-3 py-1.5 text-sm outline-none focus:border-gray-500 bg-white"
            >
              <option value="">Tất cả thương hiệu</option>
              {brands.map((br) => (
                <option key={br.id} value={br.id}>
                  {br.name}
                </option>
              ))}
            </select>

            <select
              id="product-status-filter"
              aria-label="Lọc theo trạng thái"
              value={statusFilter}
              onChange={(e) => updateFilterParam("status", e.target.value)}
              className="border border-gray-300 rounded-sm px-3 py-1.5 text-sm outline-none focus:border-gray-500 bg-white"
            >
              <option value="">Tất cả trạng thái</option>
              <option value="1">Đang bán</option>
              <option value="0">Đang ẩn</option>
            </select>

            {hasActiveFilters && (
              <button
                type="button"
                onClick={handleClearFilters}
                className="px-3 py-1.5 text-sm font-medium text-gray-700 bg-gray-100 hover:bg-gray-200 border border-gray-300 rounded-sm cursor-pointer"
              >
                Xóa bộ lọc
              </button>
            )}
          </div>
        </div>

        {error && (
          <div
            role="alert"
            className="mx-[1.2rem] mt-4 p-3 rounded-sm border border-red-200 bg-red-50 text-red-700 text-sm flex flex-wrap items-center justify-between gap-2"
          >
            <span>
              {getApiErrorMessage(
                error,
                "Không thể tải danh sách sản phẩm. Vui lòng thử lại."
              )}
            </span>
            <button
              type="button"
              onClick={() => mutate()}
              className="px-3 py-1 text-xs font-medium bg-white border border-red-300 rounded-sm hover:bg-red-100 cursor-pointer"
            >
              Thử lại
            </button>
          </div>
        )}

        <div className="w-full overflow-x-auto">
          <table className="min-w-[1060px] w-full border-collapse text-[0.88rem]">
            <thead>
              <tr className="bg-[#E9EDF2] text-left text-gray-700">
                <th className="p-[0.9rem]">Sản phẩm</th>
                <th className="p-[0.9rem]">Danh mục / Thương hiệu</th>
                <th className="p-[0.9rem]">Đơn vị & Quy cách</th>
                <th className="p-[0.9rem] text-right">Giá bán</th>
                <th className="p-[0.9rem] text-center">Tồn kho</th>
                <th className="p-[0.9rem] text-center">Trạng thái</th>
                <th className="p-[0.9rem] text-center">Hành động</th>
              </tr>
            </thead>
            <tbody>
              {isLoading ? (
                <tr>
                  <td colSpan={7} className="w-full py-12">
                    <Loading
                      height={60}
                      size={42}
                      color="#C62028"
                      thickness={3}
                    />
                  </td>
                </tr>
              ) : products.length > 0 ? (
                products.map((product) => {
                  const isVisible = product.status === 1;
                  const isOutOfStock = product.stock === 0;
                  const finalPrice = Math.max(
                    0,
                    (product.price ?? 0) - (product.discount ?? 0)
                  );
                  const coverUrl = resolveProductImageUrl(
                    product.images?.[0]?.image
                  );

                  return (
                    <tr
                      key={product.id}
                      className="border-b border-gray-100 hover:bg-[#f7f8fb]"
                    >
                      <td className="p-[0.9rem]">
                        <div className="flex items-center gap-3 min-w-[240px]">
                          <img
                            src={coverUrl}
                            alt={product.name}
                            loading="lazy"
                            onError={(e) => {
                              const img = e.currentTarget;
                              if (
                                !img.src.endsWith(FALLBACK_PRODUCT_IMAGE)
                              ) {
                                img.src = FALLBACK_PRODUCT_IMAGE;
                              }
                            }}
                            className="w-14 h-14 object-cover rounded-sm border border-gray-200 bg-gray-50 shrink-0"
                          />
                          <div className="min-w-0">
                            <p className="font-semibold text-gray-800 leading-snug">
                              {product.name}
                            </p>
                            <p className="text-xs text-gray-400 font-mono truncate max-w-[220px]">
                              {product.slug}
                            </p>
                          </div>
                        </div>
                      </td>

                      <td className="p-[0.9rem]">
                        <p className="font-medium text-gray-800">
                          {product.category?.name ?? "—"}
                        </p>
                        <p className="text-xs text-gray-500 mt-0.5">
                          {product.brand?.name ?? "—"}
                        </p>
                      </td>

                      <td className="p-[0.9rem]">
                        <span className="inline-block px-2 py-0.5 text-xs font-medium bg-slate-100 text-slate-700 rounded-sm border border-slate-200">
                          {product.saleUnit}
                        </span>
                        <p className="text-xs text-gray-600 mt-1 max-w-[200px]">
                          {product.specification}
                        </p>
                      </td>

                      <td className="p-[0.9rem] text-right whitespace-nowrap">
                        <p className="font-bold text-[#C62028]">
                          {formatVnd(finalPrice)}
                        </p>
                        {product.discount > 0 ? (
                          <p className="text-xs text-gray-500 mt-0.5">
                            <span className="line-through mr-1">
                              {formatVnd(product.price)}
                            </span>
                            <span className="text-emerald-700 font-medium">
                              (-{formatVnd(product.discount)})
                            </span>
                          </p>
                        ) : (
                          <p className="text-xs text-gray-400 mt-0.5">
                            Không giảm giá
                          </p>
                        )}
                      </td>

                      <td className="p-[0.9rem] text-center whitespace-nowrap">
                        <div className="flex flex-col items-center gap-1">
                          <span
                            className={`font-semibold ${
                              isOutOfStock ? "text-amber-700" : "text-gray-800"
                            }`}
                          >
                            {product.stock} {product.saleUnit}
                          </span>
                          {isOutOfStock && (
                            <span className="inline-flex items-center px-2 py-0.5 rounded-full text-[11px] font-semibold bg-amber-50 text-amber-700 border border-amber-200">
                              Hết hàng
                            </span>
                          )}
                        </div>
                      </td>

                      <td className="p-[0.9rem] text-center whitespace-nowrap">
                        <span
                          className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold border ${
                            isVisible
                              ? "bg-emerald-50 text-emerald-700 border-emerald-200"
                              : "bg-red-50 text-red-700 border-red-200"
                          }`}
                        >
                          {isVisible ? "Đang bán" : "Đang ẩn"}
                        </span>
                      </td>

                      <td className="p-[0.9rem]">
                        {isAdmin ? (
                          <div className="flex items-center justify-center gap-3.5">
                            <button
                              type="button"
                              disabled={isLoadingUpdate}
                              title={
                                isVisible ? "Ẩn sản phẩm" : "Hiện sản phẩm"
                              }
                              aria-label={
                                isVisible
                                  ? `Ẩn sản phẩm ${product.name}`
                                  : `Hiện sản phẩm ${product.name}`
                              }
                              className="cursor-pointer disabled:opacity-50"
                              onClick={() =>
                                handleUpdateStatus(
                                  product.id,
                                  isVisible ? 0 : 1,
                                  product.name
                                )
                              }
                            >
                              {isVisible ? (
                                <MdOutlineVisibilityOff
                                  size={21}
                                  className="text-amber-600 hover:text-amber-700"
                                />
                              ) : (
                                <MdOutlineVisibility
                                  size={21}
                                  className="text-emerald-600 hover:text-emerald-700"
                                />
                              )}
                            </button>

                            <Link
                              to={`/admin/edit-product/${product.id}`}
                              title="Chỉnh sửa sản phẩm"
                              aria-label={`Chỉnh sửa ${product.name}`}
                            >
                              <LiaEdit
                                size={22}
                                className="text-[#076ffe] hover:text-blue-800"
                              />
                            </Link>

                            <button
                              type="button"
                              disabled={isLoadingDelete}
                              title="Xóa sản phẩm"
                              aria-label={`Xóa ${product.name}`}
                              className="cursor-pointer disabled:opacity-50"
                              onClick={() =>
                                handleDelete(product.id, product.name)
                              }
                            >
                              <VscTrash
                                size={21}
                                className="text-[#d9534f] hover:text-red-700"
                              />
                            </button>
                          </div>
                        ) : (
                          <div className="text-center text-xs text-gray-500">
                            Chỉ xem
                          </div>
                        )}
                      </td>
                    </tr>
                  );
                })
              ) : (
                <tr>
                  <td colSpan={7} className="w-full py-16 text-center">
                    <div className="flex flex-col justify-center items-center gap-3 text-gray-500">
                      <Image
                        source="/assets/notfound1.png"
                        alt="Không tìm thấy sản phẩm"
                        className="w-[120px]"
                        loading="lazy"
                      />
                      <p className="text-sm font-medium">
                        Không có sản phẩm văn phòng phẩm nào phù hợp với điều
                        kiện lọc.
                      </p>
                      {hasActiveFilters && (
                        <button
                          type="button"
                          onClick={handleClearFilters}
                          className="px-4 py-1.5 text-xs font-medium bg-[#C62028] text-white rounded-sm hover:bg-[#a81a21] cursor-pointer"
                        >
                          Xóa tất cả bộ lọc
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      <Pagination
        totalPages={totalPages}
        currentPage={currentPage}
        limit={limit}
        totalItems={totalItems}
      />
    </>
  );
}

export default Product;
