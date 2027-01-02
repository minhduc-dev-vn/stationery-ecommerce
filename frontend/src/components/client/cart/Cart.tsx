import toast from "react-hot-toast";
import { FiShoppingBag } from "react-icons/fi";
import { Link, useNavigate } from "react-router-dom";
import { getApiErrorMessage } from "../../../api/httpClient";
import { useChangeQuantityItemCart } from "../../../hooks/client/useChangeQuantityItemcart";
import useGetCart from "../../../hooks/client/useGetCart";
import { useRemoveItemCart } from "../../../hooks/client/useRemoveItemCart";
import useGetCurrentUser from "../../../hooks/useGetCurrentUser";
import { formatVnd } from "../../../utils/productUtils";
import Loading from "../../Loading";
import BreadCrumb from "../BreadCrumb";
import CartItem from "./CartItem";

function Cart() {
  const navigate = useNavigate();
  const { user } = useGetCurrentUser("client");
  const { cart, isLoading, error, mutate } = useGetCart(user?.id || "");
  const { changeQuantity, isLoading: isChanging } = useChangeQuantityItemCart();
  const { removeItem, isLoading: isRemoving } = useRemoveItemCart();

  const items = cart?.items ?? [];
  const isBusy = isChanging || isRemoving;

  const subtotalOriginal = items.reduce(
    (sum, item) => sum + item.price * item.quantity,
    0
  );
  const totalDiscount = items.reduce(
    (sum, item) => sum + (item.discount || 0) * item.quantity,
    0
  );
  const grandTotal = Math.max(0, subtotalOriginal - totalDiscount);
  const totalUnits = items.reduce((sum, item) => sum + item.quantity, 0);

  const hasInvalidItem = items.some(
    (item) => (item.stock ?? 0) <= 0 || item.quantity > item.stock
  );

  const handleChangeQuantity = async (cartItemId: string, nextQty: number) => {
    try {
      await changeQuantity(cartItemId, nextQty);
    } catch (err) {
      toast.error(getApiErrorMessage(err, "Không thể cập nhật số lượng."));
      await mutate();
    }
  };

  const handleRemove = async (cartItemId: string) => {
    try {
      await removeItem(cartItemId);
      toast.success("Đã xóa sản phẩm khỏi giỏ hàng");
    } catch (err) {
      toast.error(getApiErrorMessage(err, "Không thể xóa sản phẩm khỏi giỏ."));
      await mutate();
    }
  };

  return (
    <div className="bg-[#F8F9FB] min-h-[70vh] pb-14">
      <BreadCrumb
        items={[
          { name: "Trang chủ", href: "/" },
          { name: "Giỏ hàng của tôi" },
        ]}
      />

      <div className="max-w-[1200px] mx-auto px-[15px]">
        <h1 className="text-xl sm:text-2xl font-bold text-gray-900 mb-5">
          Giỏ hàng ({totalUnits} đơn vị sản phẩm)
        </h1>

        {isLoading ? (
          <div className="py-16 bg-white border border-gray-200 rounded-md">
            <Loading height={40} size={36} color="#C62028" thickness={3} />
          </div>
        ) : error ? (
          <div className="bg-white border border-gray-200 rounded-md p-8 text-center space-y-3">
            <p className="text-sm text-red-600 font-medium">
              {getApiErrorMessage(error, "Không thể tải giỏ hàng lúc này.")}
            </p>
            <button
              type="button"
              onClick={() => mutate()}
              className="px-4 py-2 bg-[#C62028] text-white text-sm font-medium rounded-sm cursor-pointer"
            >
              Thử lại
            </button>
          </div>
        ) : items.length === 0 ? (
          <div className="bg-white border border-gray-200 rounded-md p-12 text-center space-y-4">
            <FiShoppingBag size={44} className="mx-auto text-gray-300" />
            <h2 className="text-lg font-bold text-gray-800">
              Giỏ hàng của bạn đang trống
            </h2>
            <p className="text-sm text-gray-500">
              Hãy chọn thêm bút viết, sổ tay, giấy in hoặc dụng cụ văn phòng tại
              Góc Bút nhé.
            </p>
            <Link
              to="/products/all"
              className="inline-block px-5 py-2.5 bg-[#C62028] text-white text-sm font-semibold rounded-sm hover:bg-[#a91a21]"
            >
              Tiếp tục mua sắm
            </Link>
          </div>
        ) : (
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
            <div className="lg:col-span-8 bg-white border border-gray-200 rounded-md overflow-hidden">
              {items.map((item) => (
                <CartItem
                  key={item.id}
                  item={item}
                  disabled={isBusy}
                  onChangeQuantity={handleChangeQuantity}
                  onRemove={handleRemove}
                />
              ))}
            </div>

            <div className="lg:col-span-4 bg-white border border-gray-200 rounded-md p-5 space-y-4 sticky top-24">
              <h2 className="text-base font-bold text-gray-900 border-b border-gray-100 pb-2.5">
                Tóm tắt đơn hàng
              </h2>

              <div className="space-y-2 text-sm">
                <div className="flex justify-between text-gray-600">
                  <span>Tạm tính ({totalUnits} đơn vị)</span>
                  <span>{formatVnd(subtotalOriginal)}</span>
                </div>
                {totalDiscount > 0 && (
                  <div className="flex justify-between text-emerald-700">
                    <span>Giảm giá sản phẩm</span>
                    <span>-{formatVnd(totalDiscount)}</span>
                  </div>
                )}
                <div className="flex justify-between text-gray-600">
                  <span>Phí vận chuyển</span>
                  <span className="text-emerald-700 font-medium">Miễn phí</span>
                </div>
              </div>

              <div className="pt-3 border-t border-gray-200 flex justify-between items-baseline">
                <span className="font-bold text-gray-900">Tổng thanh toán</span>
                <span
                  data-testid="cart-grand-total"
                  className="text-xl font-extrabold text-[#C62028]"
                >
                  {formatVnd(grandTotal)}
                </span>
              </div>

              {hasInvalidItem && (
                <p className="text-xs text-red-600 bg-red-50 border border-red-200 rounded-sm p-2.5">
                  Có sản phẩm hết hàng hoặc vượt quá tồn kho hiện tại. Vui lòng
                  điều chỉnh trước khi đặt hàng.
                </p>
              )}

              <button
                type="button"
                data-testid="proceed-checkout-btn"
                disabled={hasInvalidItem || isBusy}
                onClick={() => navigate("/checkout")}
                className="w-full py-3 bg-[#C62028] hover:bg-[#a91a21] text-white text-sm font-bold rounded-sm cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed"
              >
                Tiến hành đặt hàng
              </button>

              <Link
                to="/products/all"
                className="block text-center text-xs font-medium text-gray-600 hover:text-[#C62028]"
              >
                ← Tiếp tục xem thêm sản phẩm
              </Link>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}

export default Cart;
