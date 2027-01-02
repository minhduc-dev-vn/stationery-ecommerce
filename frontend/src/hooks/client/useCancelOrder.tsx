import { useState } from "react";
import toast from "react-hot-toast";
import Swal from "sweetalert2";
import { useSWRConfig } from "swr";
import { clientApi, getApiErrorMessage } from "../../api/httpClient";
import type { Order } from "../../types/type";

export default function useCancelOrder() {
  const { mutate } = useSWRConfig();
  const [isLoading, setIsLoading] = useState(false);

  const cancelOrder = async (
    orderId: string,
    orderCode?: string
  ): Promise<Order | undefined> => {
    if (!orderId) return undefined;

    const result = await Swal.fire({
      title: "Xác nhận hủy đơn hàng?",
      text: orderCode
        ? `Bạn có chắc muốn hủy đơn hàng ${orderCode}? Số lượng tồn kho sẽ được hoàn lại.`
        : "Bạn có chắc muốn hủy đơn hàng này?",
      icon: "warning",
      showCancelButton: true,
      confirmButtonColor: "#C62028",
      confirmButtonText: "Hủy đơn hàng",
      cancelButtonText: "Giữ lại",
    });

    if (!result.isConfirmed) return undefined;

    const loadingToast = toast.loading("Đang hủy đơn hàng...");
    setIsLoading(true);
    try {
      const res = await clientApi.patch<Order>(
        `/api/order/me/${orderId}/cancel`
      );
      await mutate(
        (key) =>
          (Array.isArray(key) &&
            key.some(
              (part) =>
                typeof part === "string" && part.startsWith("/api/order/me")
            )) ||
          (typeof key === "string" && key.startsWith("/api/product"))
      );
      toast.dismiss(loadingToast);
      toast.success("Đã hủy đơn hàng thành công");
      return res.data;
    } catch (err) {
      toast.dismiss(loadingToast);
      toast.error(getApiErrorMessage(err, "Không thể hủy đơn hàng."));
      return undefined;
    } finally {
      toast.dismiss(loadingToast);
      setIsLoading(false);
    }
  };

  return { cancelOrder, isLoading };
}
