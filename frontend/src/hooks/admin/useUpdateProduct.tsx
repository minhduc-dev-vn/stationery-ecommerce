import { useState } from "react";
import toast from "react-hot-toast";
import { useSWRConfig } from "swr";
import { adminApi } from "../../api/httpClient";
import type { Product } from "../../types/type";

export default function useUpdateProduct(id: string) {
  const { mutate } = useSWRConfig();
  const [isLoading, setIsLoading] = useState(false);

  const updateProduct = async (
    formData: FormData
  ): Promise<Product | undefined> => {
    if (!id) return undefined;

    const loadingToast = toast.loading("Đang cập nhật sản phẩm...");
    setIsLoading(true);
    try {
      const res = await adminApi.put<Product>(`/api/product/${id}`, formData, {
        headers: { "Content-Type": "multipart/form-data" },
      });
      await mutate(
        (key) => typeof key === "string" && key.startsWith("/api/product")
      );
      toast.dismiss(loadingToast);
      toast.success("Cập nhật sản phẩm thành công");
      return res.data;
    } finally {
      toast.dismiss(loadingToast);
      setIsLoading(false);
    }
  };

  return { updateProduct, isLoading };
}
