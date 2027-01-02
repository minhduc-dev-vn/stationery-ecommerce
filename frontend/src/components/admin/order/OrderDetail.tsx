import { useEffect } from "react";
import toast from "react-hot-toast";
import { LuArchive, LuCheck, LuStar, LuTruck } from "react-icons/lu";
import { RiArrowLeftSLine } from "react-icons/ri";
import { TbCancel } from "react-icons/tb";
import { Link, useNavigate, useParams } from "react-router-dom";
import useGetOrder from "../../../hooks/admin/useGetOrder";
import {
  FALLBACK_PRODUCT_IMAGE,
  formatVnd,
  resolveProductImageUrl,
} from "../../../utils/productUtils";
import Loading from "../../Loading";

function OrderDetail() {
  const navigate = useNavigate();
  const { id } = useParams();
  const { order, isLoading, error } = useGetOrder(id || "");

  const steps = [
    { label: "Chờ xác nhận", icon: <LuArchive size={22} /> },
    { label: "Đã xác nhận", icon: <LuCheck size={22} /> },
    { label: "Đang giao", icon: <LuTruck size={22} /> },
    { label: "Giao thành công", icon: <LuStar size={22} /> },
  ];

  useEffect(() => {
    if (isLoading) return;
    if (error || !order) {
      toast.error("Đơn hàng không tìm thấy");
      navigate("/admin/orders");
    }
  }, [isLoading, error, order, navigate]);

  return (
    <section className="py-[25px] px-[15px] bg-[#F1F4F9] min-h-[calc(100vh-65px)]">
      <div className="w-full max-w-[920px] mx-auto bg-white border border-gray-200 rounded-md">
        {isLoading || !order ? (
          <Loading height={60} size={42} color="#C62028" thickness={3} />
        ) : (
          <div className="pb-5">
            <div className="flex justify-between items-start px-5 py-4 border-b border-gray-200 flex-wrap gap-3">
              <div className="space-y-1">
                <h4 className="uppercase font-bold text-gray-900">
                  Đơn hàng #{order.orderCode}
                </h4>
                <p className="text-xs text-gray-500">
                  Tài khoản đặt: {order.accountEmail || "—"} • Ngày tạo:{" "}
                  {order.createdAt &&
                    new Date(order.createdAt).toLocaleString("vi-VN", {
                      day: "2-digit",
                      month: "2-digit",
                      year: "numeric",
                      hour: "2-digit",
                      minute: "2-digit",
                    })}
                </p>
              </div>

              <Link
                to="/admin/orders"
                className="inline-flex items-center text-sm font-semibold text-gray-600 hover:text-black"
              >
                <RiArrowLeftSLine size={20} /> Trở về danh sách
              </Link>
            </div>

            {order.status === 4 ? (
              <div className="flex items-center justify-center py-5 px-5 border-b border-gray-200">
                <span className="font-semibold text-red-600 flex items-center gap-2">
                  <TbCancel size={22} /> Đã hủy đơn hàng
                </span>
              </div>
            ) : order.status === 5 ? (
              <div className="flex items-center justify-center py-5 px-5 border-b border-gray-200">
                <span className="font-semibold text-rose-600 flex items-center gap-2">
                  <TbCancel size={22} /> Đã trả hàng
                </span>
              </div>
            ) : order.status === -1 ? (
              <div className="flex items-center justify-center py-5 px-5 border-b border-gray-200">
                <span className="font-semibold text-amber-700">
                  Đang chờ thanh toán MoMo (chưa trừ tồn kho)
                </span>
              </div>
            ) : (
              <div className="grid grid-cols-2 md:grid-cols-4 gap-y-4 py-5 px-5 border-b border-gray-200">
                {steps.map((step, index) => {
                  const isActive = order.status >= index;
                  return (
                    <div
                      key={step.label}
                      className="flex flex-col items-center bg-white"
                    >
                      <div
                        className={`w-11 h-11 rounded-full flex items-center justify-center mb-1.5 border-2 ${
                          isActive
                            ? "border-emerald-600 text-emerald-600"
                            : "border-gray-300 text-gray-400"
                        }`}
                      >
                        {step.icon}
                      </div>
                      <span
                        className={`text-xs sm:text-sm font-medium text-center ${
                          isActive ? "text-emerald-700" : "text-gray-500"
                        }`}
                      >
                        {step.label}
                      </span>
                    </div>
                  );
                })}
              </div>
            )}

            <div className="px-5 py-4 space-y-1.5 text-sm border-b border-gray-200">
              <h5 className="uppercase font-bold text-gray-800 mb-2">
                Thông tin giao hàng
              </h5>
              <p>
                <span className="text-gray-500">Họ tên:</span>{" "}
                <span className="font-medium">{order.fullname}</span>
              </p>
              <p>
                <span className="text-gray-500">Số điện thoại:</span>{" "}
                <span className="font-medium">{order.phone}</span>
              </p>
              <p>
                <span className="text-gray-500">Địa chỉ:</span>{" "}
                <span className="font-medium">
                  {order.speaddress}, {order.ward}, {order.city}
                </span>
              </p>
              <p>
                <span className="text-gray-500">Phương thức thanh toán:</span>{" "}
                <span className="font-semibold uppercase">
                  {order.paymethod}
                </span>
              </p>
            </div>

            <div className="w-full overflow-x-auto">
              <table className="w-full min-w-[600px] border-collapse text-sm">
                <thead>
                  <tr className="text-left bg-[#F1F2F4] text-gray-700">
                    <th className="p-4">Sản phẩm (Snapshot lúc đặt)</th>
                    <th className="p-4 text-right">Đơn giá</th>
                    <th className="p-4 text-center">Số lượng</th>
                    <th className="p-4 text-right">Thành tiền</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-100">
                  {order.items.map((item, index) => {
                    const unitEffective = Math.max(
                      0,
                      item.price - (item.discount || 0)
                    );
                    const imgUrl = resolveProductImageUrl(item.images?.[0]);
                    return (
                      <tr key={`${item.productId}-${index}`}>
                        <td className="p-4">
                          <div className="flex items-center gap-3">
                            <img
                              src={imgUrl}
                              alt={item.name}
                              onError={(e) => {
                                const el = e.currentTarget;
                                if (!el.src.endsWith(FALLBACK_PRODUCT_IMAGE)) {
                                  el.src = FALLBACK_PRODUCT_IMAGE;
                                }
                              }}
                              className="w-14 h-14 rounded border border-gray-200 object-cover bg-white shrink-0"
                            />
                            <div>
                              <p className="font-semibold text-gray-900">
                                {item.name}
                              </p>
                              <p className="text-xs text-gray-500">
                                Đơn vị: {item.saleUnit} • {item.specification}
                              </p>
                            </div>
                          </div>
                        </td>
                        <td className="p-4 text-right whitespace-nowrap">
                          <p className="font-semibold text-[#C62028]">
                            {formatVnd(unitEffective)}
                          </p>
                          {item.discount > 0 && (
                            <del className="text-xs text-gray-400">
                              {formatVnd(item.price)}
                            </del>
                          )}
                        </td>
                        <td className="p-4 text-center whitespace-nowrap">
                          {item.quantity} {item.saleUnit}
                        </td>
                        <td className="p-4 text-right font-bold whitespace-nowrap">
                          {formatVnd(unitEffective * item.quantity)}
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
                <tfoot>
                  {(order.voucherDiscount ?? 0) > 0 && (
                    <>
                      <tr className="border-t border-gray-200 bg-gray-50/60">
                        <td
                          colSpan={3}
                          className="px-4 py-2.5 text-right text-gray-600 font-medium"
                        >
                          Tổng tiền hàng trước voucher:
                        </td>
                        <td className="px-4 py-2.5 text-right font-semibold text-gray-800 whitespace-nowrap">
                          {formatVnd(
                            order.subtotal && order.subtotal > 0
                              ? order.subtotal
                              : order.total + (order.voucherDiscount ?? 0)
                          )}
                        </td>
                      </tr>
                      <tr className="bg-emerald-50/40 text-emerald-700">
                        <td
                          colSpan={3}
                          className="px-4 py-2.5 text-right font-medium"
                        >
                          Giảm giá voucher{" "}
                          {order.voucherCode ? `(${order.voucherCode})` : ""}:
                        </td>
                        <td className="px-4 py-2.5 text-right font-bold whitespace-nowrap">
                          -{formatVnd(order.voucherDiscount ?? 0)}
                        </td>
                      </tr>
                    </>
                  )}
                  <tr className="border-t-2 border-gray-200 bg-gray-50">
                    <td
                      colSpan={3}
                      className="p-4 text-right font-bold text-base"
                    >
                      Tổng thanh toán:
                    </td>
                    <td className="p-4 text-right font-extrabold text-lg text-[#C62028] whitespace-nowrap">
                      {formatVnd(order.total)}
                    </td>
                  </tr>
                </tfoot>
              </table>
            </div>
          </div>
        )}
      </div>
    </section>
  );
}

export default OrderDetail;
