import { memo, useEffect } from "react";
import { Link } from "react-router-dom";
import useGetSuggestion from "../../hooks/client/useGetSuggestion";
import {
  FALLBACK_PRODUCT_IMAGE,
  formatVnd,
  resolveProductImageUrl,
} from "../../utils/productUtils";
import Loading from "../Loading";

type Props = {
  search: string;
  onSelect?: () => void;
};

function Suggestion({ search, onSelect }: Props) {
  const { products, isLoading, setKeyword } = useGetSuggestion();

  useEffect(() => {
    setKeyword(search.trim());
  }, [search, setKeyword]);

  if (!search.trim()) return null;

  return (
    <div className="bg-white border border-gray-200 rounded-md shadow-lg overflow-hidden">
      <div className="px-3 py-2 border-b border-gray-100 bg-gray-50">
        <p className="text-xs font-medium text-gray-600">
          Gợi ý cho <span className="text-[#C62028] font-semibold">"{search}"</span>
        </p>
      </div>

      <div className="overflow-y-auto max-h-80 flex flex-col divide-y divide-gray-100">
        {isLoading ? (
          <div className="py-4">
            <Loading height={20} size={26} color="#C62028" thickness={3} />
          </div>
        ) : products.length > 0 ? (
          products.slice(0, 6).map((product) => {
            const effectivePrice = Math.max(0, product.price - (product.discount || 0));
            const imgUrl = resolveProductImageUrl(product.images?.[0]?.image);
            return (
              <Link
                key={product.id}
                to={`/product/${product.slug}`}
                onClick={onSelect}
                className="hover:bg-[#F7F7F7] p-2.5 flex gap-3 items-center transition-colors"
              >
                <div className="w-14 h-14 rounded border border-gray-200 overflow-hidden bg-white shrink-0">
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
                    className="w-full h-full object-cover"
                  />
                </div>

                <div className="min-w-0 flex-1">
                  <p className="text-sm font-medium text-gray-800 truncate">
                    {product.name}
                  </p>
                  <p className="text-xs text-gray-500 truncate">
                    {product.specification} • {product.saleUnit}
                  </p>
                  <div className="flex items-center gap-2 mt-0.5">
                    <span className="text-sm font-bold text-[#C62028]">
                      {formatVnd(effectivePrice)}
                    </span>
                    {product.discount > 0 && (
                      <del className="text-xs text-gray-400">
                        {formatVnd(product.price)}
                      </del>
                    )}
                  </div>
                </div>
              </Link>
            );
          })
        ) : (
          <p className="p-4 text-center text-xs text-gray-500">
            Không tìm thấy sản phẩm phù hợp
          </p>
        )}
      </div>
    </div>
  );
}

export default memo(Suggestion);
