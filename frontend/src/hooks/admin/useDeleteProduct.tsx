import { useState } from "react";
import toast from "react-hot-toast";
import Swal from "sweetalert2";
import { useSWRConfig } from "swr";
import { adminApi } from "../../api/httpClient";

export default function useDeleteProduct() {
  const { mutate } = useSWRConfig();
  const [isLoading, setIsLoading] = useState(false);

  const deleteProduct = async (
    id: string,
    displayName?: string
  ): Promise<boolean> => {
    if (!id) return false;

    const subject = displayName ? `sản phẩm "${displayName}"` : "sản phẩm này";
    const result = await Swal.fire({
      title: "Xác nhận xóa sản phẩm?",
      text: `Bạn có chắc muốn xóa vĩnh viễn ${subject}? Chỉ có thể xóa sản phẩm chưa phát sinh đơn hàng và không nằm trong giỏ hàng; nếu cần giữ dữ liệu lịch sử hãy dùng chức năng Ẩn sản phẩm.`,
      icon: "warning",
      showCancelButton: true,
      confirmButtonColor: "#C62028",
      confirmButtonText: "Xóa sản phẩm",
      cancelButtonText: "Hủy",
    });

    if (!result.isConfirmed) {
      return false;
    }

    const loadingToast = toast.loading("Đang xóa sản phẩm...");
    setIsLoading(true);
    try {
      await adminApi.delete(`/api/product/${id}`);
      await mutate(
        (key) => typeof key === "string" && key.startsWith("/api/product")
      );
      toast.dismiss(loadingToast);
      toast.success("Đã xóa sản phẩm thành công");
      return true;
    } finally {
      toast.dismiss(loadingToast);
      setIsLoading(false);
    }
  };

  return { deleteProduct, isLoading };
}
