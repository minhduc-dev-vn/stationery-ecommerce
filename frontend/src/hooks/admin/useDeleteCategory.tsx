import { useState } from "react";
import toast from "react-hot-toast";
import Swal from "sweetalert2";
import { useSWRConfig } from "swr";
import { adminApi } from "../../api/httpClient";

export default function useDeleteCategory() {
  const { mutate } = useSWRConfig();
  const [isLoading, setIsLoading] = useState(false);

  const deleteCategory = async (
    id: string,
    displayName?: string
  ): Promise<boolean> => {
    if (!id) return false;

    const subject = displayName ? `danh mục "${displayName}"` : "danh mục này";
    const result = await Swal.fire({
      title: "Xác nhận xóa danh mục?",
      text: `Bạn có chắc muốn xóa vĩnh viễn ${subject}? Chỉ có thể xóa danh mục chưa có sản phẩm liên kết.`,
      icon: "warning",
      showCancelButton: true,
      confirmButtonColor: "#C62028",
      confirmButtonText: "Xóa danh mục",
      cancelButtonText: "Hủy",
    });

    if (!result.isConfirmed) {
      return false;
    }

    const loadingToast = toast.loading("Đang xóa danh mục...");
    setIsLoading(true);

    try {
      await adminApi.delete(`/api/category/${id}`);
      await mutate(
        (key) => typeof key === "string" && key.startsWith("/api/category")
      );
      toast.dismiss(loadingToast);
      toast.success("Đã xóa danh mục thành công");
      return true;
    } finally {
      toast.dismiss(loadingToast);
      setIsLoading(false);
    }
  };

  return { deleteCategory, isLoading };
}
