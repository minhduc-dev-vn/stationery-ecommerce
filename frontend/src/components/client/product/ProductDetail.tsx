import { useEffect, useState } from "react";
import toast from "react-hot-toast";
import { FiMinus, FiPlus, FiShoppingCart } from "react-icons/fi";
import { Link, useLocation, useNavigate, useParams } from "react-router-dom";
import { useAddItemToCart } from "../../../hooks/client/useAddItemToCart";
import useGetProductDetail from "../../../hooks/client/useGetProductDetail";
import useGetCurrentUser from "../../../hooks/useGetCurrentUser";
import {
  isCustomerRole,
  type ProductReturnState,
  sanitizeReturnQuantity,
} from "../../../utils/auth";
import {
  FALLBACK_PRODUCT_IMAGE,
  formatVnd,
  resolveProductImageUrl,
} from "../../../utils/productUtils";
import Loading from "../../Loading";
import BreadCrumb from "../BreadCrumb";

const MAX_CART_ITEM_QUANTITY = 15;

function ProductDetail() {
  const { slug } = useParams();
  const location = useLocation();
  const navigate = useNavigate();
  const { product, isLoading, error } = useGetProductDetail(slug);
  const { user } = useGetCurrentUser("client");
  const { addItem, isLoading: isAdding } = useAddItemToCart();

  const returnState = (location.state as ProductReturnState | null) ?? null;
  const restoredQty = sanitizeReturnQuantity(returnState?.selectedQuantity);

  const [selectedImageIdx, setSelectedImageIdx] = useState(0);
  const [quantity, setQuantity] = useState(restoredQty ?? 1);

  useEffect(() => {
    setSelectedImageIdx(0);
    setQuantity(restoredQty ?? 1);
  }, [slug, restoredQty]);

  useEffect(() => {
    if (!product) return;
    const maxAllowed = Math.min(MAX_CART_ITEM_QUANTITY, product.stock ?? 0);
    if (maxAllowed <= 0) {
      setQuantity(1);
      return;
    }
    setQuantity((prev) => Math.min(Math.max(1, prev), maxAllowed));
  }, [product]);

  if (isLoading) {
    return (
      <div className="py-20 bg-[#F8F9FB] min-h-[60vh]">
        <Loading height={60} size={42} color="#C62028" thickness={3} />
      </div>
    );
  }

  if (error || !product) {
    return (
      <div className="bg-[#F8F9FB] min-h-[60vh] py-16 px-4">
        <div className="max-w-lg mx-auto bg-white border border-gray-200 rounded-md p-8 text-center space-y-4">
          <h1 className="text-xl font-bold text-gray-900">
            Không tìm thấy sản phẩm
          </h1>
          <p className="text-sm text-gray-600">
            Sản phẩm này hiện không tồn tại hoặc đã ngừng kinh doanh.
          </p>
          <Link
            to="/products/all"
            className="inline-block px-5 py-2.5 bg-[#C62028] text-white text-sm font-semibold rounded-sm hover:bg-[#a91a21]"
          >
            Quay lại danh sách sản phẩm
          </Link>
        </div>
      </div>
    );
  }

  const images = product.images ?? [];
  const activeImgUrl = resolveProductImageUrl(
    images[selectedImageIdx]?.image ?? images[0]?.image
  );
  const effectivePrice = Math.max(0, product.price - (product.discount || 0));
  const discountPercent =
    product.price > 0 && product.discount > 0
      ? Math.round((product.discount / product.price) * 100)
      : 0;
  const maxSelectable = Math.min(MAX_CART_ITEM_QUANTITY, product.stock ?? 0);
  const isOutOfStock = maxSelectable <= 0;

  const ensureCustomerLogin = (): boolean => {
    if (!user || !isCustomerRole(user.role)) {
      toast("Vui lòng đăng nhập tài khoản khách hàng để mua sắm.");
      navigate("/login", {
        state: {
          from: `/product/${product.slug}`,
          selectedQuantity: Math.min(Math.max(1, quantity), maxSelectable),
        } satisfies ProductReturnState,
      });
      return false;
    }
    return true;
  };

  const handleAddToCart = async (goToCart: boolean) => {
    if (isOutOfStock || isAdding) return;
    if (!ensureCustomerLogin()) return;

    const ok = await addItem(product.id, quantity);
    if (ok && goToCart) {
      navigate("/cart");
    }
  };

  return (
    <div className="bg-[#F8F9FB] pb-14">
      <BreadCrumb
        items={[
          { name: "Trang chủ", href: "/" },
          ...(product.category?.slug
            ? [
                {
                  name: product.category.name,
                  href: `/products/${product.category.slug}`,
                },
              ]
            : []),
          { name: product.name },
        ]}
      />

      <div className="max-w-[1200px] mx-auto px-[15px] space-y-6">
        {/* Khối chính: ảnh + thông tin mua hàng */}
        <div className="bg-white border border-gray-200 rounded-md p-5 sm:p-7 grid grid-cols-1 lg:grid-cols-12 gap-8">
          {/* Cột ảnh */}
          <div className="lg:col-span-5 space-y-3">
            <div className="aspect-square rounded-md border border-gray-200 bg-gray-50 overflow-hidden">
              <img
                src={activeImgUrl}
                alt={product.name}
                onError={(e) => {
                  const el = e.currentTarget;
                  if (!el.src.endsWith(FALLBACK_PRODUCT_IMAGE)) {
                    el.src = FALLBACK_PRODUCT_IMAGE;
                  }
                }}
                className="w-full h-full object-contain bg-white"
              />
            </div>

            {images.length > 1 && (
              <div className="grid grid-cols-5 gap-2">
                {images.map((img, idx) => (
                  <button
                    key={img.id}
                    type="button"
                    onClick={() => setSelectedImageIdx(idx)}
                    className={`aspect-square rounded border overflow-hidden cursor-pointer ${
                      idx === selectedImageIdx
                        ? "border-[#C62028] ring-1 ring-[#C62028]"
                        : "border-gray-200 hover:border-gray-400"
                    }`}
                  >
                    <img
                      src={resolveProductImageUrl(img.image)}
                      alt={`${product.name} - ảnh ${idx + 1}`}
                      onError={(e) => {
                        const el = e.currentTarget;
                        if (!el.src.endsWith(FALLBACK_PRODUCT_IMAGE)) {
                          el.src = FALLBACK_PRODUCT_IMAGE;
                        }
                      }}
                      className="w-full h-full object-cover"
                    />
                  </button>
                ))}
              </div>
            )}
          </div>

          {/* Cột thông tin */}
          <div className="lg:col-span-7 flex flex-col justify-between gap-5">
            <div className="space-y-4">
              <div className="flex flex-wrap items-center gap-2 text-xs">
                {product.brand?.name && (
                  <span className="px-2.5 py-1 rounded bg-slate-100 text-slate-700 font-semibold">
                    Thương hiệu: {product.brand.name}
                  </span>
                )}
                {product.category?.name && (
                  <Link
                    to={`/products/${product.category.slug}`}
                    className="px-2.5 py-1 rounded bg-red-50 text-[#C62028] font-medium hover:bg-red-100"
                  >
                    {product.category.name}
                  </Link>
                )}
              </div>

              <h1 className="text-2xl sm:text-3xl font-bold text-gray-900 leading-tight">
                {product.name}
              </h1>

              {/* Giá bán */}
              <div className="bg-slate-50 border border-slate-200 rounded-md p-4 space-y-1.5">
                <div className="flex items-baseline gap-3 flex-wrap">
                  <span
                    data-testid="detail-effective-price"
                    className="text-2xl sm:text-3xl font-extrabold text-[#C62028]"
                  >
                    {formatVnd(effectivePrice)}
                  </span>
                  <span className="text-sm font-medium text-gray-600">
                    / {product.saleUnit}
                  </span>
                  {discountPercent > 0 && (
                    <span className="px-2 py-0.5 text-xs font-bold bg-[#C62028] text-white rounded-sm">
                      -{discountPercent}%
                    </span>
                  )}
                </div>

                {product.discount > 0 && (
                  <div className="flex items-center gap-3 text-sm">
                    <del className="text-gray-400">
                      {formatVnd(product.price)}
                    </del>
                    <span className="text-emerald-700 font-medium">
                      Tiết kiệm {formatVnd(product.discount)} / {product.saleUnit}
                    </span>
                  </div>
                )}
              </div>

              {/* Thông số cốt lõi */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-sm">
                <div className="p-3 border border-gray-200 rounded-sm">
                  <p className="text-xs text-gray-500">Đơn vị bán</p>
                  <p className="font-semibold text-gray-900 mt-0.5">
                    {product.saleUnit}
                  </p>
                </div>
                <div className="p-3 border border-gray-200 rounded-sm">
                  <p className="text-xs text-gray-500">Quy cách đóng gói</p>
                  <p className="font-semibold text-gray-900 mt-0.5">
                    {product.specification}
                  </p>
                </div>
              </div>

              {/* Tình trạng tồn kho */}
              <div className="flex items-center gap-2 text-sm">
                <span className="text-gray-600">Tình trạng kho:</span>
                {isOutOfStock ? (
                  <span
                    data-testid="detail-out-of-stock"
                    className="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold bg-red-50 text-red-700 border border-red-200"
                  >
                    Tạm hết hàng
                  </span>
                ) : (
                  <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold bg-emerald-50 text-emerald-700 border border-emerald-200">
                    Còn hàng ({product.stock.toLocaleString("vi-VN")}{" "}
                    {product.saleUnit})
                  </span>
                )}
              </div>
            </div>

            {/* Bộ chọn số lượng & nút mua */}
            <div className="pt-4 border-t border-gray-200 space-y-4">
              {!isOutOfStock && (
                <div className="flex items-center gap-4 flex-wrap">
                  <span className="text-sm font-medium text-gray-700">
                    Số lượng ({product.saleUnit}):
                  </span>
                  <div className="inline-flex items-center border border-gray-300 rounded-sm overflow-hidden">
                    <button
                      type="button"
                      aria-label="Giảm số lượng"
                      disabled={quantity <= 1 || isAdding}
                      onClick={() => setQuantity((q) => Math.max(1, q - 1))}
                      className="px-3 py-2 text-gray-700 hover:bg-gray-100 disabled:opacity-40 cursor-pointer"
                    >
                      <FiMinus size={14} />
                    </button>
                    <input
                      aria-label="Số lượng mua"
                      type="text"
                      inputMode="numeric"
                      value={quantity}
                      onChange={(e) => {
                        const raw = e.target.value.replace(/\D/g, "");
                        if (!raw) return;
                        const num = Math.max(
                          1,
                          Math.min(maxSelectable, parseInt(raw, 10))
                        );
                        setQuantity(num);
                      }}
                      className="w-12 text-center text-sm font-semibold outline-none py-1.5"
                    />
                    <button
                      type="button"
                      aria-label="Tăng số lượng"
                      disabled={quantity >= maxSelectable || isAdding}
                      onClick={() =>
                        setQuantity((q) => Math.min(maxSelectable, q + 1))
                      }
                      className="px-3 py-2 text-gray-700 hover:bg-gray-100 disabled:opacity-40 cursor-pointer"
                    >
                      <FiPlus size={14} />
                    </button>
                  </div>
                  <span className="text-xs text-gray-500">
                    Tối đa {maxSelectable} {product.saleUnit}/đơn
                  </span>
                </div>
              )}

              <div className="flex flex-wrap gap-3">
                <button
                  type="button"
                  disabled={isOutOfStock || isAdding}
                  onClick={() => handleAddToCart(false)}
                  data-testid="add-to-cart-btn"
                  className="inline-flex items-center justify-center gap-2 px-6 py-3 rounded-sm border-2 border-[#C62028] text-[#C62028] font-semibold text-sm hover:bg-red-50 disabled:opacity-50 disabled:cursor-not-allowed cursor-pointer"
                >
                  <FiShoppingCart size={18} />
                  {isOutOfStock
                    ? "Hết hàng"
                    : isAdding
                    ? "Đang thêm..."
                    : "Thêm vào giỏ hàng"}
                </button>

                <button
                  type="button"
                  disabled={isOutOfStock || isAdding}
                  onClick={() => handleAddToCart(true)}
                  className="inline-flex items-center justify-center gap-2 px-7 py-3 rounded-sm bg-[#C62028] text-white font-semibold text-sm hover:bg-[#a91a21] disabled:opacity-50 disabled:cursor-not-allowed cursor-pointer"
                >
                  Mua ngay
                </button>
              </div>
            </div>
          </div>
        </div>

        {/* Mô tả chi tiết & bảng quy cách */}
        <div className="bg-white border border-gray-200 rounded-md p-5 sm:p-7 space-y-4">
          <h2 className="text-lg font-bold text-gray-900 border-b border-gray-100 pb-2">
            Thông tin chi tiết sản phẩm
          </h2>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-x-8 gap-y-2 text-sm">
            <div className="flex justify-between py-2 border-b border-gray-100">
              <span className="text-gray-500">Thương hiệu</span>
              <span className="font-medium text-gray-900">
                {product.brand?.name ?? "—"}
              </span>
            </div>
            <div className="flex justify-between py-2 border-b border-gray-100">
              <span className="text-gray-500">Danh mục</span>
              <span className="font-medium text-gray-900">
                {product.category?.name ?? "—"}
              </span>
            </div>
            <div className="flex justify-between py-2 border-b border-gray-100">
              <span className="text-gray-500">Đơn vị bán</span>
              <span className="font-medium text-gray-900">
                {product.saleUnit}
              </span>
            </div>
            <div className="flex justify-between py-2 border-b border-gray-100">
              <span className="text-gray-500">Quy cách</span>
              <span className="font-medium text-gray-900">
                {product.specification}
              </span>
            </div>
          </div>

          <div className="pt-2">
            <h3 className="text-sm font-semibold text-gray-800 mb-2">
              Mô tả sản phẩm
            </h3>
            <p className="text-sm text-gray-700 leading-relaxed whitespace-pre-line">
              {product.description || "Đang cập nhật mô tả sản phẩm."}
            </p>
          </div>
        </div>
      </div>
    </div>
  );
}

export default ProductDetail;
