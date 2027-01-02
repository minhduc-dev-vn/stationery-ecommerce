import { useState } from "react";
import toast from "react-hot-toast";
import Swal from "sweetalert2";
import { useSWRConfig } from "swr";
import { adminApi, getApiErrorMessage } from "../../api/httpClient";

export default function useUpdateStatusOrder() {
  const { mutate } = useSWRConfig();
  const [isLoading, setIsLoading] = useState(false);

  const updateStatusOrder = async (id: string, status: number) => {
    const result = await Swal.fire({
      title: "Xác nhận cập nhật trạng thái?",
      text: "Bạn có chắc muốn cập nhật trạng thái đơn hàng này không?",
      icon: "warning",
      showCancelButton: true,
      confirmButtonColor: "#C62028",
      confirmButtonText: "Đồng ý",
      cancelButtonText: "Hủy",
    });

    if (!result.isConfirmed || !id) {
      return;
    }

    const loadingToast = toast.loading("Đang cập nhật...");

    setIsLoading(true);
    try {
      await adminApi.put(`/api/order/${id}`, null, {
        params: { status },
      });
      await mutate(
        (key) =>
          typeof key === "string" &&
          (key.startsWith("/api/order") ||
            key.startsWith("/api/product") ||
            key.startsWith("/api/payment"))
      );
      toast.dismiss(loadingToast);
      toast.success("Cập nhật trạng thái đơn hàng thành công");
    } catch (err: unknown) {
      toast.dismiss(loadingToast);
      toast.error(getApiErrorMessage(err, "Cập nhật trạng thái thất bại."));
      throw err;
    } finally {
      toast.dismiss(loadingToast);
      setIsLoading(false);
    }
  };

  return { updateStatusOrder, isLoading };
}
