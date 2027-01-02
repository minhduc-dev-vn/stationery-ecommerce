import { useEffect } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { formatVnd } from "../../utils/productUtils";
import Image from "../Image";

interface OrderResultSummary {
  orderCode: string;
  subtotal: number;
  voucherCode?: string | null;
  voucherDiscount?: number;
  total: number;
}

function OrderResult() {
  const location = useLocation();
  const navigate = useNavigate();
  const searchParams = new URLSearchParams(location.search);

  const result = searchParams.get("result");
  const orderCode = searchParams.get("orderCode");
  const orderSummary =
    ((location.state as { orderSummary?: OrderResultSummary } | null)
      ?.orderSummary) ?? null;

  useEffect(() => {
    if (!result) {
      navigate("/", { replace: true });
    }
  }, [result, navigate]);

  if (!result) return null;

  return (
    <section className="my-[40px] px-[15px]">
      <div className="mx-auto max-w-[760px] w-full bg-white border border-gray-200 rounded-md p-8 sm:p-10 text-center space-y-5">
        {result === "successful" ? (
          <>
            <Image
              source="/assets/successful.png"
              alt="Đặt hàng thành công"
              className="w-[90px] mx-auto"
              loading="eager"
            />
            <h1 className="text-xl sm:text-2xl font-bold uppercase text-emerald-700">
              Đặt hàng thành công
            </h1>
            {orderCode && (
              <p className="text-sm font-semibold text-gray-800">
                Mã đơn hàng:{" "}
                <span className="font-mono text-[#C62028]">#{orderCode}</span>
              </p>
            )}
            <p className="text-sm text-gray-600">
              Cảm ơn Quý khách đã mua văn phòng phẩm tại Góc Bút. Đơn hàng của
              bạn đã được ghi nhận và đang chờ cửa hàng xác nhận.
            </p>
            {orderSummary && (
              <div className="max-w-sm mx-auto bg-gray-50 border border-gray-200 rounded-sm p-4 text-left text-sm space-y-1.5">
                <div className="flex justify-between text-gray-600">
                  <span>Tạm tính</span>
                  <span>{formatVnd(orderSummary.subtotal)}</span>
                </div>
                {(orderSummary.voucherDiscount ?? 0) > 0 && (
                  <div className="flex justify-between text-emerald-700 font-medium">
                    <span>
                      Mã giảm giá{" "}
                      {orderSummary.voucherCode
                        ? `(${orderSummary.voucherCode})`
                        : ""}
                    </span>
                    <span>-{formatVnd(orderSummary.voucherDiscount ?? 0)}</span>
                  </div>
                )}
                <div className="flex justify-between font-bold text-gray-900 pt-1.5 border-t border-gray-200">
                  <span>Tổng thanh toán</span>
                  <span className="text-[#C62028]">
                    {formatVnd(orderSummary.total)}
                  </span>
                </div>
              </div>
            )}
          </>
        ) : result === "pending" ? (
          <>
            <h1 className="text-xl sm:text-2xl font-bold uppercase text-amber-700">
              Đang chờ xác nhận thanh toán MoMo
            </h1>
            {orderCode && (
              <p className="text-sm font-semibold text-gray-800">
                Mã đơn hàng:{" "}
                <span className="font-mono text-[#C62028]">#{orderCode}</span>
              </p>
            )}
            <p className="text-sm text-gray-600">
              Trạng thái thanh toán sẽ được hệ thống tự động cập nhật sau khi
              nhận và xác minh chữ ký IPN từ cổng MoMo. Bạn có thể theo dõi tiến
              trình trong mục Đơn hàng của tôi.
            </p>
          </>
        ) : (
          <>
            <Image
              source="/assets/fail.png"
              alt="Đặt hàng thất bại"
              className="w-[100px] mx-auto"
              loading="eager"
            />
            <h1 className="text-xl sm:text-2xl font-bold uppercase text-red-600">
              Thanh toán chưa thành công
            </h1>
            <p className="text-sm text-gray-600">
              Rất tiếc, đơn hàng chưa thể hoàn tất. Nếu số tiền đã được trừ trên
              cổng MoMo và sản phẩm hết tồn kho, hệ thống sẽ hoàn tiền tự động.
            </p>
          </>
        )}

        <div className="flex flex-wrap justify-center gap-3 pt-2">
          {orderCode && result === "successful" ? (
            <Link
              to={`/order/${encodeURIComponent(orderCode)}`}
              className="px-5 py-2.5 bg-[#C62028] hover:bg-[#a91a21] text-white text-sm font-semibold rounded-sm"
            >
              Xem chi tiết đơn hàng
            </Link>
          ) : (
            <Link
              to="/order"
              className="px-5 py-2.5 bg-[#C62028] hover:bg-[#a91a21] text-white text-sm font-semibold rounded-sm"
            >
              Xem đơn hàng của tôi
            </Link>
          )}
          <Link
            to="/products/all"
            className="px-5 py-2.5 border border-gray-300 bg-white hover:bg-gray-50 text-gray-800 text-sm font-medium rounded-sm"
          >
            Tiếp tục mua sắm
          </Link>
        </div>
      </div>
    </section>
  );
}

export default OrderResult;
