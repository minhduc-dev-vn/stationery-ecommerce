import { useState } from "react";
import toast from "react-hot-toast";
import Swal from "sweetalert2";
import { useSWRConfig } from "swr";
import { adminApi } from "../../api/httpClient";

export default function useDeleteBrand() {
  const { mutate } = useSWRConfig();
  const [isLoading, setIsLoading] = useState(false);

  const deleteBrand = async (
    id: string,
    displayName?: string
  ): Promise<boolean> => {
    if (!id) return false;

    const subject = displayName
      ? `thương hiệu "${displayName}"`
      : "thương hiệu này";
    const result = await Swal.fire({
      title: "Xác nhận xóa thương hiệu?",
      text: `Bạn có chắc muốn xóa vĩnh viễn ${subject}? Chỉ có thể xóa thương hiệu chưa có sản phẩm liên kết.`,
      icon: "warning",
      showCancelButton: true,
      confirmButtonColor: "#C62028",
      confirmButtonText: "Xóa thương hiệu",
      cancelButtonText: "Hủy",
    });

    if (!result.isConfirmed) {
      return false;
    }

    const loadingToast = toast.loading("Đang xóa thương hiệu...");
    setIsLoading(true);

    try {
      await adminApi.delete(`/api/brand/${id}`);
      await mutate(
        (key) => typeof key === "string" && key.startsWith("/api/brand")
      );
      toast.dismiss(loadingToast);
      toast.success("Đã xóa thương hiệu thành công");
      return true;
    } finally {
      toast.dismiss(loadingToast);
      setIsLoading(false);
    }
  };

  return { deleteBrand, isLoading };
}
