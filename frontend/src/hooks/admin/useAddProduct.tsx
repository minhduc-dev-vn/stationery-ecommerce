import { useState } from "react";
import toast from "react-hot-toast";
import { useSWRConfig } from "swr";
import { adminApi } from "../../api/httpClient";
import type { Product } from "../../types/type";

export default function useAddProduct() {
  const { mutate } = useSWRConfig();
  const [isLoading, setIsLoading] = useState(false);

  const addProduct = async (formData: FormData): Promise<Product> => {
    const loadingToast = toast.loading("Đang thêm sản phẩm...");
    setIsLoading(true);
    try {
      const res = await adminApi.post<Product>("/api/product", formData, {
        headers: { "Content-Type": "multipart/form-data" },
      });
      await mutate(
        (key) => typeof key === "string" && key.startsWith("/api/product")
      );
      toast.dismiss(loadingToast);
      toast.success("Thêm sản phẩm thành công");
      return res.data;
    } finally {
      toast.dismiss(loadingToast);
      setIsLoading(false);
    }
  };

  return { addProduct, isLoading };
}
