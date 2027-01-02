import { useState } from "react";
import toast from "react-hot-toast";
import { FiEdit3, FiX } from "react-icons/fi";
import { useSearchParams } from "react-router-dom";
import Swal from "sweetalert2";
import { getApiErrorMessage } from "../../../api/httpClient";
import useGetBrandsAll from "../../../hooks/admin/useGetBrandsAll";
import useGetCategories1 from "../../../hooks/admin/useGetCategories1";
import useGetProducts from "../../../hooks/admin/useGetProducts";
import useUpdateProductStock from "../../../hooks/admin/useUpdateProductStock";
import type { Product } from "../../../types/type";
import {
  FALLBACK_PRODUCT_IMAGE,
  MAX_PRODUCT_STOCK,
  resolveProductImageUrl,
} from "../../../utils/productUtils";
import Loading from "../../Loading";
import InputSearch from "../InputSearch";
import Pagination from "../Pagination";

function parseStrictNonNegativeInt(raw: string): number | null {
  const cleaned = raw.trim();
  if (!/^\d+$/.test(cleaned)) return null;
  const num = Number(cleaned);
  if (!Number.isSafeInteger(num)) return null;
  return num;
}

function Inventory() {
  const [searchParams, setSearchParams] = useSearchParams();
  const qFilter = searchParams.get("q") ?? "";
  const categoryFilter = searchParams.get("categoryId") ?? "";
  const brandFilter = searchParams.get("brandId") ?? "";
  const stockStatusFilter = searchParams.get("stockStatus") ?? "";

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
  const { updateProductStock, isLoading: isUpdatingStock } =
    useUpdateProductStock();

  const [selectedProduct, setSelectedProduct] = useState<Product | null>(null);
  const [stockInput, setStockInput] = useState("");
  const [stockError, setStockError] = useState<string | null>(null);
  const [isConfirming, setIsConfirming] = useState(false);

  const isBusy = isUpdatingStock || isConfirming;
  const hasActiveFilters = Boolean(
    qFilter || categoryFilter || brandFilter || stockStatusFilter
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

  const openStockModal = (item: Product) => {
    if (isBusy) return;
    setSelectedProduct(item);
    setStockInput(String(item.stock ?? 0));
    setStockError(null);
  };

  const closeStockModal = () => {
    if (isBusy) return;
    setSelectedProduct(null);
    setStockInput("");
    setStockError(null);
  };

  const parsedNewStock = parseStrictNonNegativeInt(stockInput);
  const currentStock = selectedProduct?.stock ?? 0;
  const stockDelta =
    parsedNewStock !== null ? parsedNewStock - currentStock : null;

  const validateStockInput = (): number | null => {
    const trimmed = stockInput.trim();
    if (!trimmed) {
      setStockError("Vui lòng nhập số lượng tồn kho mới.");
      return null;
    }
    if (trimmed.startsWith("-")) {
      setStockError("Số lượng tồn kho không được âm.");
      return null;
    }
    if (trimmed.includes(".") || trimmed.includes(",")) {
      setStockError("Số lượng tồn kho phải là số nguyên không âm.");
      return null;
    }
    const parsed = parseStrictNonNegativeInt(trimmed);
    if (parsed === null || parsed < 0) {
      setStockError("Số lượng tồn kho phải là số nguyên không âm.");
      return null;
    }
    if (parsed > MAX_PRODUCT_STOCK) {
      setStockError(
        `Số lượng tồn kho không được vượt quá ${MAX_PRODUCT_STOCK.toLocaleString("vi-VN")}.`
      );
      return null;
    }
    if (parsed === currentStock) {
      setStockError("Số lượng tồn kho mới đang trùng với tồn kho hiện tại.");
      return null;
    }
    setStockError(null);
    return parsed;
  };

  const handleSubmitStock = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedProduct || isBusy) return;

    const nextStock = validateStockInput();
    if (nextStock === null) return;

    const delta = nextStock - currentStock;
    const deltaLabel =
      delta > 0
        ? `tăng +${delta.toLocaleString("vi-VN")} ${selectedProduct.saleUnit}`
        : `giảm ${delta.toLocaleString("vi-VN")} ${selectedProduct.saleUnit}`;

    setIsConfirming(true);
    let confirmed = false;
    try {
      const result = await Swal.fire({
        title: "Xác nhận cập nhật tồn kho?",
        text: `Cập nhật tồn kho cho "${selectedProduct.name}" từ ${currentStock.toLocaleString("vi-VN")} sang ${nextStock.toLocaleString("vi-VN")} ${selectedProduct.saleUnit} (${deltaLabel}).`,
        icon: "question",
        showCancelButton: true,
        confirmButtonColor: "#C62028",
        confirmButtonText: "Xác nhận cập nhật",
        cancelButtonText: "Hủy",
      });
      confirmed = result.isConfirmed;
    } finally {
      setIsConfirming(false);
    }

    if (!confirmed) return;

    try {
      await updateProductStock(selectedProduct.id, nextStock);
      setSelectedProduct(null);
      setStockInput("");
      setStockError(null);
    } catch (err) {
      const msg = getApiErrorMessage(err, "Không thể cập nhật tồn kho.");
      setStockError(msg);
      toast.error(msg);
    }
  };

  return (
    <>
      <div className="py-[1.3rem] px-[1.2rem] bg-[#f1f4f9]">
        <div className="flex justify-between items-center flex-wrap gap-[16px]">
          <div>
            <h2 className="text-xl font-bold text-[#4a4d55]">
              Quản lý tồn kho ({totalItems})
            </h2>
            <p className="text-xs text-gray-500 mt-0.5">
              Theo dõi và cập nhật số lượng tồn kho sản phẩm văn phòng phẩm Góc
              Bút qua API chuyên biệt. Sản phẩm hết hàng (tồn = 0) vẫn giữ
              nguyên trạng thái hiển thị hiện tại.
            </p>
          </div>
        </div>
      </div>

      <div className="bg-white w-full border-t border-gray-200">
        <div className="p-[1.2rem] flex flex-wrap items-center gap-3 justify-between border-b border-gray-100">
          <InputSearch placeholder="Tìm theo tên sản phẩm, quy cách, thương hiệu..." />

          <div className="flex flex-wrap items-center gap-2.5">
            <select
              id="inventory-category-filter"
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
              id="inventory-brand-filter"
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
              id="inventory-stock-filter"
              aria-label="Lọc theo tình trạng tồn kho"
              value={stockStatusFilter}
              onChange={(e) => updateFilterParam("stockStatus", e.target.value)}
              className="border border-gray-300 rounded-sm px-3 py-1.5 text-sm outline-none focus:border-gray-500 bg-white"
            >
              <option value="">Tất cả tình trạng kho</option>
              <option value="in_stock">Còn hàng (&gt; 0)</option>
              <option value="out_of_stock">Hết hàng (= 0)</option>
            </select>

            {hasActiveFilters && (
              <button
                type="button"
                onClick={handleClearFilters}
                className="px-3 py-1.5 text-sm font-medium text-gray-700 bg-gray-100 hover:bg-gray-200 rounded-sm cursor-pointer"
              >
                Xóa bộ lọc
              </button>
            )}
          </div>
        </div>

        <div className="overflow-x-auto w-full">
          {isLoading ? (
            <div className="py-12">
              <Loading height={40} size={36} color="#C62028" thickness={3} />
            </div>
          ) : error ? (
            <div className="p-8 text-center">
              <p className="text-red-600 text-sm font-medium mb-3">
                {getApiErrorMessage(
                  error,
                  "Không thể tải danh sách tồn kho sản phẩm."
                )}
              </p>
              <button
                type="button"
                onClick={() => mutate()}
                className="px-4 py-2 bg-[#C62028] hover:bg-[#a81a21] text-white text-sm font-medium rounded-sm cursor-pointer"
              >
                Thử lại
              </button>
            </div>
          ) : products.length === 0 ? (
            <div className="p-10 text-center text-gray-500 text-sm">
              {hasActiveFilters
                ? "Không tìm thấy sản phẩm nào khớp với bộ lọc tồn kho hiện tại."
                : "Chưa có sản phẩm nào trong hệ thống."}
            </div>
          ) : (
            <table className="w-full min-w-[980px] text-left border-collapse">
              <thead>
                <tr className="bg-gray-50 border-b border-gray-200 text-xs uppercase text-gray-600">
                  <th className="py-3 px-4 w-16">Ảnh</th>
                  <th className="py-3 px-4">Sản phẩm</th>
                  <th className="py-3 px-4">Danh mục / Thương hiệu</th>
                  <th className="py-3 px-4">Đơn vị &amp; Quy cách</th>
                  <th className="py-3 px-4 text-right">Tồn kho</th>
                  <th className="py-3 px-4">Tình trạng kho</th>
                  <th className="py-3 px-4">Trạng thái bán</th>
                  <th className="py-3 px-4 text-center">Thao tác</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100 text-sm">
                {products.map((item) => {
                  const firstImg = item.images?.[0]?.image;
                  const imgUrl = resolveProductImageUrl(firstImg);
                  const isOutOfStock = (item.stock ?? 0) === 0;
                  const isVisible = item.status === 1;

                  return (
                    <tr
                      key={item.id}
                      data-product-id={item.id}
                      className="hover:bg-gray-50/70 transition-colors"
                    >
                      <td className="py-3 px-4">
                        <div className="w-12 h-12 rounded border border-gray-200 overflow-hidden bg-gray-50 shrink-0">
                          <img
                            src={imgUrl}
                            alt={item.name}
                            onError={(e) => {
                              const el = e.currentTarget;
                              if (!el.src.endsWith(FALLBACK_PRODUCT_IMAGE)) {
                                el.src = FALLBACK_PRODUCT_IMAGE;
                              }
                            }}
                            className="w-full h-full object-cover"
                          />
                        </div>
                      </td>

                      <td className="py-3 px-4 max-w-[240px]">
                        <p className="font-semibold text-gray-800 leading-snug">
                          {item.name}
                        </p>
                      </td>

                      <td className="py-3 px-4">
                        <p className="text-gray-800 font-medium">
                          {item.category?.name ?? "—"}
                        </p>
                        <p className="text-xs text-gray-500">
                          {item.brand?.name ?? "—"}
                        </p>
                      </td>

                      <td className="py-3 px-4 max-w-[220px]">
                        <span className="inline-block px-2 py-0.5 text-xs font-medium bg-slate-100 text-slate-700 rounded mb-1">
                          {item.saleUnit}
                        </span>
                        <p className="text-xs text-gray-600 leading-snug">
                          {item.specification}
                        </p>
                      </td>

                      <td className="py-3 px-4 text-right whitespace-nowrap">
                        <span
                          data-testid={`stock-value-${item.id}`}
                          className={`text-base font-bold ${
                            isOutOfStock ? "text-red-600" : "text-gray-800"
                          }`}
                        >
                          {(item.stock ?? 0).toLocaleString("vi-VN")}
                        </span>
                        <span className="text-xs text-gray-500 ml-1">
                          {item.saleUnit}
                        </span>
                      </td>

                      <td className="py-3 px-4 whitespace-nowrap">
                        {isOutOfStock ? (
                          <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold bg-red-50 text-red-700 border border-red-200">
                            Hết hàng
                          </span>
                        ) : (
                          <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold bg-emerald-50 text-emerald-700 border border-emerald-200">
                            Còn hàng
                          </span>
                        )}
                      </td>

                      <td className="py-3 px-4 whitespace-nowrap">
                        {isVisible ? (
                          <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium bg-teal-50 text-teal-700 border border-teal-200">
                            Đang bán
                          </span>
                        ) : (
                          <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium bg-gray-100 text-gray-600 border border-gray-200">
                            Đang ẩn
                          </span>
                        )}
                      </td>

                      <td className="py-3 px-4 text-center whitespace-nowrap">
                        <button
                          type="button"
                          disabled={isBusy}
                          onClick={() => openStockModal(item)}
                          className="inline-flex items-center gap-1.5 px-3 py-1.5 bg-[#C62028] hover:bg-[#a81a21] text-white text-xs font-medium rounded-sm cursor-pointer disabled:opacity-50"
                        >
                          <FiEdit3 size={14} /> Cập nhật tồn kho
                        </button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          )}
        </div>

        {!isLoading && !error && products.length > 0 && (
          <Pagination
            totalPages={totalPages}
            currentPage={currentPage}
            limit={limit}
            totalItems={totalItems}
          />
        )}
      </div>

      {/* Modal cập nhật tồn kho */}
      {selectedProduct && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="update-stock-modal-title"
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4"
        >
          <div className="bg-white rounded-md shadow-xl w-full max-w-md border border-gray-200 overflow-hidden">
            <div className="flex items-center justify-between px-5 py-3.5 border-b border-gray-200 bg-[#f8fafc]">
              <h3
                id="update-stock-modal-title"
                className="text-base font-bold text-[#4a4d55]"
              >
                Cập nhật tồn kho sản phẩm
              </h3>
              <button
                type="button"
                disabled={isBusy}
                aria-label="Đóng hộp thoại"
                onClick={closeStockModal}
                className="text-gray-400 hover:text-gray-700 cursor-pointer disabled:opacity-50"
              >
                <FiX size={20} />
              </button>
            </div>

            <form
              onSubmit={handleSubmitStock}
              className="p-5 flex flex-col gap-4"
              noValidate
            >
              <div className="bg-slate-50 border border-slate-200 rounded-sm p-3.5 flex flex-col gap-1.5 text-sm">
                <p className="font-bold text-gray-800">
                  {selectedProduct.name}
                </p>
                <p className="text-xs text-gray-600">
                  <span className="font-medium text-gray-700">Đơn vị bán:</span>{" "}
                  {selectedProduct.saleUnit}
                </p>
                <p className="text-xs text-gray-600">
                  <span className="font-medium text-gray-700">Quy cách:</span>{" "}
                  {selectedProduct.specification}
                </p>
                <p className="text-xs text-gray-600 pt-1 border-t border-slate-200 mt-1">
                  <span className="font-medium text-gray-700">
                    Tồn kho hiện tại:
                  </span>{" "}
                  <strong className="text-gray-900">
                    {currentStock.toLocaleString("vi-VN")}{" "}
                    {selectedProduct.saleUnit}
                  </strong>
                </p>
              </div>

              <div className="flex flex-col gap-1.5">
                <label
                  htmlFor="inventory-new-stock"
                  className="text-sm font-medium text-gray-700"
                >
                  Tồn kho mới ({selectedProduct.saleUnit}){" "}
                  <span className="text-red-500">*</span>
                </label>
                <input
                  id="inventory-new-stock"
                  type="text"
                  inputMode="numeric"
                  autoFocus
                  disabled={isBusy}
                  value={stockInput}
                  onChange={(e) => {
                    setStockInput(e.target.value);
                    setStockError(null);
                  }}
                  placeholder="Nhập số nguyên không âm (ví dụ: 0, 25)"
                  className={`border p-[8px_12px] text-sm w-full outline-none rounded-sm ${
                    stockError
                      ? "border-red-500"
                      : "border-gray-300 focus:border-gray-500"
                  }`}
                />
                {stockError && (
                  <p className="text-xs text-red-600">{stockError}</p>
                )}
              </div>

              <div className="p-3 rounded-sm bg-gray-50 border border-gray-200 flex items-center justify-between text-sm">
                <span className="text-gray-600">Chênh lệch tồn kho:</span>
                {stockDelta === null ? (
                  <span className="text-xs text-gray-400">
                    Nhập số nguyên hợp lệ
                  </span>
                ) : stockDelta > 0 ? (
                  <span
                    data-testid="stock-delta-preview"
                    className="font-bold text-emerald-700"
                  >
                    Tăng +{stockDelta.toLocaleString("vi-VN")}{" "}
                    {selectedProduct.saleUnit}
                  </span>
                ) : stockDelta < 0 ? (
                  <span
                    data-testid="stock-delta-preview"
                    className="font-bold text-red-600"
                  >
                    Giảm {stockDelta.toLocaleString("vi-VN")}{" "}
                    {selectedProduct.saleUnit}
                  </span>
                ) : (
                  <span
                    data-testid="stock-delta-preview"
                    className="font-medium text-gray-500"
                  >
                    0 (Không thay đổi)
                  </span>
                )}
              </div>

              {parsedNewStock === 0 && (
                <p className="text-xs text-amber-800 bg-amber-50 border border-amber-200 rounded-sm p-2.5">
                  Đặt tồn kho về <strong>0</strong> sẽ đánh dấu sản phẩm là{" "}
                  <strong>Hết hàng</strong> nhưng không tự động ẩn sản phẩm khỏi
                  cửa hàng.
                </p>
              )}

              <div className="flex justify-end gap-2.5 pt-2 border-t border-gray-100">
                <button
                  type="button"
                  disabled={isBusy}
                  onClick={closeStockModal}
                  className="px-4 py-2 text-sm font-medium text-gray-700 bg-gray-100 hover:bg-gray-200 rounded-sm cursor-pointer disabled:opacity-50"
                >
                  Hủy
                </button>
                <button
                  type="submit"
                  disabled={isBusy}
                  className="px-4 py-2 text-sm font-medium text-white bg-[#C62028] hover:bg-[#a81a21] rounded-sm cursor-pointer disabled:opacity-50"
                >
                  {isUpdatingStock ? "Đang lưu..." : "Lưu tồn kho"}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </>
  );
}

export default Inventory;
