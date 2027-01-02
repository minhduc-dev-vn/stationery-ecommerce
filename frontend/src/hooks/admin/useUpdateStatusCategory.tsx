import { useState } from "react";
import toast from "react-hot-toast";
import Swal from "sweetalert2";
import { useSWRConfig } from "swr";
import { adminApi } from "../../api/httpClient";

export default function useUpdateStatusCategory() {
  const { mutate } = useSWRConfig();
  const [isLoading, setIsLoading] = useState(false);

  const updateStatusCategory = async (
    id: string,
    targetStatus: number,
    displayName?: string
  ): Promise<boolean> => {
    if (!id) return false;

    const isHiding = targetStatus === 0;
    const subject = displayName ? `danh mục "${displayName}"` : "danh mục này";

    const result = await Swal.fire({
      title: isHiding ? "Xác nhận ẩn danh mục?" : "Xác nhận hiển thị danh mục?",
      text: isHiding
        ? `Bạn có chắc muốn ẩn ${subject}? Các sản phẩm đang bán thuộc danh mục này cũng sẽ được ẩn theo.`
        : `Bạn có chắc muốn hiển thị lại ${subject}? Các sản phẩm đã bị ẩn trước đó sẽ không tự động hiển thị lại.`,
      icon: "warning",
      showCancelButton: true,
      confirmButtonColor: isHiding ? "#C62028" : "#0d9488",
      confirmButtonText: isHiding ? "Ẩn danh mục" : "Hiển thị danh mục",
      cancelButtonText: "Hủy",
    });

    if (!result.isConfirmed) {
      return false;
    }

    const loadingToast = toast.loading(
      isHiding ? "Đang ẩn danh mục..." : "Đang hiển thị danh mục..."
    );
    setIsLoading(true);

    try {
      await adminApi.patch(`/api/category/status/${id}`, {
        status: targetStatus,
      });
      await mutate(
        (key) => typeof key === "string" && key.startsWith("/api/category")
      );
      toast.dismiss(loadingToast);
      toast.success(
        isHiding
          ? "Đã ẩn danh mục thành công"
          : "Đã hiển thị lại danh mục thành công"
      );
      return true;
    } finally {
      toast.dismiss(loadingToast);
      setIsLoading(false);
    }
  };

  return { updateStatusCategory, isLoading };
}
