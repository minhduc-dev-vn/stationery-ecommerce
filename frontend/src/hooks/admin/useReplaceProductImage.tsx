import { useState } from "react";
import toast from "react-hot-toast";
import { useSWRConfig } from "swr";
import { adminApi } from "../../api/httpClient";

export default function useReplaceProductImage() {
  const { mutate } = useSWRConfig();
  const [isLoading, setIsLoading] = useState(false);

  const replaceProductImage = async (
    productId: string,
    imageId: string,
    file: File
  ): Promise<boolean> => {
    if (!productId || !imageId || !file) return false;

    const formData = new FormData();
    formData.append("oldImageIds", imageId);
    formData.append("productId", productId);
    formData.append("files", file);

    const loadingToast = toast.loading("Đang thay thế hình ảnh...");
    setIsLoading(true);
    try {
      await adminApi.put("/api/product/image", formData, {
        headers: { "Content-Type": "multipart/form-data" },
      });
      await mutate(
        (key) => typeof key === "string" && key.startsWith("/api/product")
      );
      toast.dismiss(loadingToast);
      toast.success("Đã thay thế hình ảnh thành công");
      return true;
    } finally {
      toast.dismiss(loadingToast);
      setIsLoading(false);
    }
  };

  return { replaceProductImage, isLoading };
}
