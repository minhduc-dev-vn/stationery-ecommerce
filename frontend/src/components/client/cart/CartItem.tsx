import { FiMinus, FiPlus, FiTrash2 } from "react-icons/fi";
import { Link } from "react-router-dom";
import type { ProductInCart } from "../../../types/type";
import {
  FALLBACK_PRODUCT_IMAGE,
  formatVnd,
  resolveProductImageUrl,
} from "../../../utils/productUtils";

const MAX_ITEM_QTY = 15;

interface Props {
  item: ProductInCart;
  disabled: boolean;
  onChangeQuantity: (cartItemId: string, nextQuantity: number) => void;
  onRemove: (cartItemId: string) => void;
}

function CartItem({ item, disabled, onChangeQuantity, onRemove }: Props) {
  const effectivePrice = Math.max(0, item.price - (item.discount || 0));
  const lineTotal = effectivePrice * item.quantity;
  const maxAllowed = Math.min(MAX_ITEM_QTY, item.stock ?? 0);
  const isOutOfStock = (item.stock ?? 0) <= 0;
  const exceedsStock = !isOutOfStock && item.quantity > item.stock;
  const imgUrl = resolveProductImageUrl(item.images?.[0]);

  return (
    <div
      data-testid={`cart-item-${item.productId}`}
      className="p-4 flex flex-col sm:flex-row gap-4 items-start sm:items-center justify-between border-b border-gray-100 last:border-b-0"
    >
      <div className="flex items-start gap-3.5 flex-1 min-w-0">
        <Link
          to={`/product/${item.slug}`}
          className="w-20 h-20 rounded border border-gray-200 overflow-hidden bg-white shrink-0"
        >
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
        </Link>

        <div className="min-w-0 flex-1 space-y-1">
          <Link
            to={`/product/${item.slug}`}
            className="font-semibold text-gray-900 hover:text-[#C62028] text-sm sm:text-base line-clamp-2"
          >
            {item.name}
          </Link>

          <p className="text-xs text-gray-500">
            Đơn vị: <span className="font-medium text-gray-700">{item.saleUnit}</span> • Quy cách:{" "}
            <span className="font-medium text-gray-700">{item.specification}</span>
          </p>

          <div className="flex items-center gap-2 flex-wrap">
            <span className="text-sm font-bold text-[#C62028]">
              {formatVnd(effectivePrice)} / {item.saleUnit}
            </span>
            {item.discount > 0 && (
              <del className="text-xs text-gray-400">
                {formatVnd(item.price)}
              </del>
            )}
          </div>

          {isOutOfStock ? (
            <p className="text-xs font-semibold text-red-600">
              Sản phẩm hiện đã hết hàng — vui lòng xóa khỏi giỏ trước khi đặt.
            </p>
          ) : exceedsStock ? (
            <p className="text-xs font-semibold text-amber-700">
              Kho chỉ còn {item.stock} {item.saleUnit} — vui lòng giảm số lượng.
            </p>
          ) : (
            <p className="text-[11px] text-gray-500">
              Kho còn {item.stock} {item.saleUnit} (tối đa {maxAllowed}/{item.saleUnit})
            </p>
          )}
        </div>
      </div>

      <div className="flex items-center justify-between sm:justify-end gap-4 w-full sm:w-auto pt-2 sm:pt-0 border-t sm:border-t-0 border-gray-100">
        <div className="inline-flex items-center border border-gray-300 rounded-sm overflow-hidden">
          <button
            type="button"
            aria-label={`Giảm số lượng ${item.name}`}
            disabled={disabled || item.quantity <= 1}
            onClick={() => onChangeQuantity(item.id, item.quantity - 1)}
            className="px-2.5 py-1.5 text-gray-700 hover:bg-gray-100 disabled:opacity-40 cursor-pointer"
          >
            <FiMinus size={13} />
          </button>
          <span
            data-testid={`cart-qty-${item.productId}`}
            className="w-10 text-center text-sm font-semibold"
          >
            {item.quantity}
          </span>
          <button
            type="button"
            aria-label={`Tăng số lượng ${item.name}`}
            disabled={disabled || isOutOfStock || item.quantity >= maxAllowed}
            onClick={() => onChangeQuantity(item.id, item.quantity + 1)}
            className="px-2.5 py-1.5 text-gray-700 hover:bg-gray-100 disabled:opacity-40 cursor-pointer"
          >
            <FiPlus size={13} />
          </button>
        </div>

        <div className="text-right min-w-[100px]">
          <p className="text-sm font-bold text-gray-900">
            {formatVnd(lineTotal)}
          </p>
          <p className="text-[11px] text-gray-500">
            {item.quantity} {item.saleUnit}
          </p>
        </div>

        <button
          type="button"
          aria-label={`Xóa ${item.name}`}
          disabled={disabled}
          onClick={() => onRemove(item.id)}
          className="p-2 text-gray-400 hover:text-red-600 cursor-pointer disabled:opacity-40"
        >
          <FiTrash2 size={17} />
        </button>
      </div>
    </div>
  );
}

export default CartItem;
