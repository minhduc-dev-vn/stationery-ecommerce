import { useState } from "react";
import toast from "react-hot-toast";
import { useSWRConfig } from "swr";
import { adminApi } from "../../api/httpClient";
import { confirmProductStatusChange } from "../../utils/productUtils";

export default function useUpdateStatusProduct() {
  const { mutate } = useSWRConfig();
  const [isLoading, setIsLoading] = useState(false);

  const updateStatusProduct = async (
    id: string,
    targetStatus: number,
    displayName?: string
  ): Promise<boolean> => {
    if (!id) return false;

    const confirmed = await confirmProductStatusChange(
      targetStatus,
      displayName
    );
    if (!confirmed) {
      return false;
    }

    const isHiding = targetStatus === 0;
    const loadingToast = toast.loading(
      isHiding ? "Đang ẩn sản phẩm..." : "Đang hiện sản phẩm..."
    );
    setIsLoading(true);
    try {
      await adminApi.patch(`/api/product/status/${id}`, {
        status: targetStatus,
      });
      await mutate(
        (key) => typeof key === "string" && key.startsWith("/api/product")
      );
      toast.dismiss(loadingToast);
      toast.success(
        isHiding ? "Đã ẩn sản phẩm thành công" : "Đã hiện sản phẩm thành công"
      );
      return true;
    } finally {
      toast.dismiss(loadingToast);
      setIsLoading(false);
    }
  };

  return { updateStatusProduct, isLoading };
}
