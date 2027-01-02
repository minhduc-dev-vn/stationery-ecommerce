import { useState } from "react";
import toast from "react-hot-toast";
import { useSWRConfig } from "swr";
import { adminApi } from "../../api/httpClient";
import { confirmCategoryStatusChange } from "../../utils/categoryStatusConfirm";

export default function useUpdateStatusCategory() {
  const { mutate } = useSWRConfig();
  const [isLoading, setIsLoading] = useState(false);

  const updateStatusCategory = async (
    id: string,
    targetStatus: number,
    displayName?: string
  ): Promise<boolean> => {
    if (!id) return false;

    const confirmed = await confirmCategoryStatusChange(
      targetStatus,
      displayName
    );
    if (!confirmed) {
      return false;
    }

    const isHiding = targetStatus === 0;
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
