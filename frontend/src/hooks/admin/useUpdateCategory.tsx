import { useState } from "react";
import toast from "react-hot-toast";
import { useSWRConfig } from "swr";
import { adminApi } from "../../api/httpClient";
import type { Category } from "../../types/type";

export default function useUpdateCategory(id: string) {
  const { mutate } = useSWRConfig();
  const [isLoading, setIsLoading] = useState(false);

  const updateCategory = async (
    data: Pick<Category, "name" | "status">
  ): Promise<Category | undefined> => {
    if (!id) return undefined;

    const loadingToast = toast.loading("Đang cập nhật danh mục...");
    setIsLoading(true);
    try {
      const res = await adminApi.put<Category>(`/api/category/${id}`, data);
      await mutate(
        (key) => typeof key === "string" && key.startsWith("/api/category")
      );
      toast.dismiss(loadingToast);
      toast.success("Cập nhật danh mục thành công");
      return res.data;
    } finally {
      toast.dismiss(loadingToast);
      setIsLoading(false);
    }
  };

  return { updateCategory, isLoading };
}
