import { Link } from "react-router-dom";
import type { Product } from "../../../types/type";
import {
  FALLBACK_PRODUCT_IMAGE,
  formatVnd,
  resolveProductImageUrl,
} from "../../../utils/productUtils";

interface Props {
  product: Product;
}

function ProductCard({ product }: Props) {
  const effectivePrice = Math.max(0, product.price - (product.discount || 0));
  const discountPercent =
    product.price > 0 && product.discount > 0
      ? Math.round((product.discount / product.price) * 100)
      : 0;
  const imgUrl = resolveProductImageUrl(product.images?.[0]?.image);
  const isOutOfStock = (product.stock ?? 0) === 0;

  return (
    <Link
      to={`/product/${product.slug}`}
      data-testid={`product-card-${product.slug}`}
      className="group bg-white border border-gray-200 rounded-md overflow-hidden hover:border-[#C62028] hover:shadow-md transition-all flex flex-col h-full"
    >
      <div className="relative aspect-square bg-gray-50 overflow-hidden">
        <img
          src={imgUrl}
          alt={product.name}
          loading="lazy"
          onError={(e) => {
            const el = e.currentTarget;
            if (!el.src.endsWith(FALLBACK_PRODUCT_IMAGE)) {
              el.src = FALLBACK_PRODUCT_IMAGE;
            }
          }}
          className={`w-full h-full object-cover transition-transform duration-300 group-hover:scale-105 ${
            isOutOfStock ? "opacity-65" : ""
          }`}
        />

        {discountPercent > 0 && (
          <span className="absolute top-2 left-2 px-2 py-0.5 text-xs font-bold bg-[#C62028] text-white rounded-sm">
            -{discountPercent}%
          </span>
        )}

        {isOutOfStock && (
          <span className="absolute top-2 right-2 px-2 py-0.5 text-xs font-semibold bg-gray-900/80 text-white rounded-sm">
            Hết hàng
          </span>
        )}
      </div>

      <div className="p-3.5 flex flex-col flex-1 justify-between gap-2">
        <div className="space-y-1">
          <div className="flex items-center justify-between gap-1 text-[11px] text-gray-500">
            <span className="truncate">{product.brand?.name ?? "Góc Bút"}</span>
            <span className="shrink-0 px-1.5 py-0.5 rounded bg-slate-100 text-slate-700 font-medium">
              {product.saleUnit}
            </span>
          </div>

          <h3 className="text-sm font-semibold text-gray-900 line-clamp-2 group-hover:text-[#C62028] transition-colors">
            {product.name}
          </h3>

          <p className="text-xs text-gray-500 line-clamp-1">
            {product.specification}
          </p>
        </div>

        <div className="pt-2 border-t border-gray-100">
          <div className="flex items-baseline gap-2 flex-wrap">
            <span className="text-base font-bold text-[#C62028]">
              {formatVnd(effectivePrice)}
            </span>
            <span className="text-xs text-gray-500">/ {product.saleUnit}</span>
          </div>

          {product.discount > 0 && (
            <div className="flex items-center gap-2 mt-0.5">
              <del className="text-xs text-gray-400">
                {formatVnd(product.price)}
              </del>
              <span className="text-[11px] font-medium text-emerald-700">
                Giảm {formatVnd(product.discount)}
              </span>
            </div>
          )}
        </div>
      </div>
    </Link>
  );
}

export default ProductCard;
