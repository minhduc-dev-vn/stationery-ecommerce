import { CiCalendar } from "react-icons/ci";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import useGetOrders from "../../../hooks/client/useGetOrders";
import useGetCurrentUser from "../../../hooks/useGetCurrentUser";
import {
  FALLBACK_PRODUCT_IMAGE,
  formatVnd,
  resolveProductImageUrl,
} from "../../../utils/productUtils";
import Image from "../../Image";
import Loading from "../../Loading";
import Pagination from "../Pagination";

const STATUS_OPTIONS = [
  { status: "", name: "Tất cả" },
  { status: "0", name: "Chờ xác nhận" },
  { status: "1", name: "Đã xác nhận" },
  { status: "2", name: "Đang giao" },
  { status: "3", name: "Giao thành công" },
  { status: "4", name: "Đã hủy" },
  { status: "5", name: "Đã trả hàng" },
];

const getStatusBadge = (status: number) => {
  switch (status) {
    case -1:
      return { label: "Chờ thanh toán", cls: "text-amber-700 bg-amber-50 border-amber-200" };
    case 0:
      return { label: "Chờ xác nhận", cls: "text-blue-700 bg-blue-50 border-blue-200" };
    case 1:
      return { label: "Đã xác nhận", cls: "text-indigo-700 bg-indigo-50 border-indigo-200" };
    case 2:
      return { label: "Đang giao", cls: "text-purple-700 bg-purple-50 border-purple-200" };
    case 3:
      return { label: "Giao thành công", cls: "text-emerald-700 bg-emerald-50 border-emerald-200" };
    case 4:
      return { label: "Đã hủy", cls: "text-red-700 bg-red-50 border-red-200" };
    case 5:
      return { label: "Đã trả hàng", cls: "text-rose-700 bg-rose-50 border-rose-200" };
    default:
      return { label: "Không xác định", cls: "text-gray-600 bg-gray-100 border-gray-200" };
  }
};

function OrderHistory() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const { user } = useGetCurrentUser("client");
  const { orders, isLoading, totalItems, totalPages, currentPage } =
    useGetOrders(user?.id || "");

  const handleStatusChange = (e: React.ChangeEvent<HTMLSelectElement>) => {
    const status = e.target.value;
    const params = new URLSearchParams(searchParams.toString());
    if (status !== "") {
      params.set("status", status);
    } else {
      params.delete("status");
    }
    params.set("page", "1");
    navigate(`?${params.toString()}`);
  };

  return (
    <div className="w-full max-w-full flex-1 sm:px-[15px] px-[10px]">
      <div className="flex justify-between items-center mb-[20px] flex-wrap gap-3">
        <h2 className="text-xl font-bold text-gray-900">
          Đơn hàng của tôi ({totalItems})
        </h2>

        <select
          aria-label="Lọc trạng thái đơn hàng"
          onChange={handleStatusChange}
          value={searchParams.get("status") ?? ""}
          className="bg-white border border-gray-300 text-gray-900 text-sm rounded-sm px-3 py-2 outline-0"
        >
          {STATUS_OPTIONS.map((item) => (
            <option value={item.status} key={item.status}>
              {item.name}
            </option>
          ))}
        </select>
      </div>

      <div className="flex gap-5 flex-col">
        {isLoading ? (
          <Loading height={60} size={42} color="#C62028" thickness={3} />
        ) : orders.length > 0 ? (
          orders.map((order) => {
            const badge = getStatusBadge(order.status);
            return (
              <div
                className="bg-white border border-gray-200 rounded-md px-4 sm:px-5"
                key={order.id}
              >
                <div className="py-3.5 border-b border-gray-100 flex justify-between items-center flex-wrap gap-2">
                  <div>
                    <h5 className="font-bold text-gray-900">
                      Đơn hàng #{order.orderCode}
                    </h5>
                    <div className="text-xs text-gray-500 flex items-center gap-1.5 mt-0.5">
                      <CiCalendar size={15} />
                      <span>
                        {new Date(order.createdAt).toLocaleString("vi-VN", {
                          year: "numeric",
                          month: "2-digit",
                          day: "2-digit",
                          hour: "2-digit",
                          minute: "2-digit",
                        })}
                      </span>
                      <span>•</span>
                      <span className="uppercase font-medium">
                        {order.paymethod}
                      </span>
                    </div>
                  </div>

                  <span
                    className={`px-2.5 py-0.5 rounded-full text-xs font-semibold border ${badge.cls}`}
                  >
                    {badge.label}
                  </span>
                </div>

                <div className="divide-y divide-gray-100">
                  {order.items.map((item, index) => {
                    const effectivePrice = Math.max(
                      0,
                      item.price - (item.discount || 0)
                    );
                    const imgUrl = resolveProductImageUrl(item.images?.[0]);
                    return (
                      <Link
                        key={`${order.id}-${item.productId}-${index}`}
                        to={`/order/${order.orderCode}`}
                        className="py-3.5 flex items-center gap-3.5 hover:bg-gray-50/70 transition-colors"
                      >
                        <div className="w-16 h-16 rounded border border-gray-200 overflow-hidden bg-white shrink-0">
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

                        <div className="flex-1 min-w-0">
                          <p className="font-semibold text-gray-900 text-sm truncate">
                            {item.name}
                          </p>
                          <p className="text-xs text-gray-500 mt-0.5">
                            {item.quantity} {item.saleUnit} •{" "}
                            {item.specification}
                          </p>
                          <div className="flex items-center gap-2 mt-1 text-sm">
                            <span className="font-semibold text-[#C62028]">
                              {formatVnd(effectivePrice)} / {item.saleUnit}
                            </span>
                            {item.discount > 0 && (
                              <del className="text-xs text-gray-400">
                                {formatVnd(item.price)}
                              </del>
                            )}
                          </div>
                        </div>
                      </Link>
                    );
                  })}
                </div>

                <div className="py-3.5 border-t border-gray-100 flex justify-between items-center flex-wrap gap-2">
                  <div className="space-y-0.5">
                    {(order.voucherDiscount ?? 0) > 0 && (
                      <p className="text-xs text-emerald-700 font-medium">
                        Mã giảm giá{" "}
                        <span className="font-mono font-bold">
                          {order.voucherCode}
                        </span>
                        : -{formatVnd(order.voucherDiscount ?? 0)}
                      </p>
                    )}
                    <p className="text-sm font-semibold text-gray-800">
                      Tổng thanh toán:{" "}
                      <span className="text-base font-bold text-[#C62028]">
                        {formatVnd(order.total)}
                      </span>
                    </p>
                  </div>

                  <Link
                    to={`/order/${order.orderCode}`}
                    className="text-white text-xs sm:text-sm font-medium px-3.5 py-1.5 rounded-sm bg-[#C62028] hover:bg-[#a91a21]"
                  >
                    Xem chi tiết
                  </Link>
                </div>
              </div>
            );
          })
        ) : (
          <div className="flex justify-center items-center h-[50vh] bg-white border border-gray-200 rounded-md">
            <div className="flex flex-col justify-center items-center gap-3">
              <Image
                source="/assets/empty-order.png"
                alt=""
                className="w-[100px]"
                loading="eager"
              />
              <h4 className="font-semibold text-gray-700">
                Chưa có đơn hàng nào
              </h4>
              <Link
                to="/products/all"
                className="px-4 py-2 bg-[#C62028] text-white text-sm font-medium rounded-sm"
              >
                Mua sắm ngay
              </Link>
            </div>
          </div>
        )}

        <Pagination
          totalPages={totalPages}
          currentPage={currentPage}
          totalItems={totalItems}
        />
      </div>
    </div>
  );
}

export default OrderHistory;
