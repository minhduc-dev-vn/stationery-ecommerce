import { useState } from "react";
import toast from "react-hot-toast";
import { useSWRConfig } from "swr";
import { adminApi } from "../../api/httpClient";
import type { Category } from "../../types/type";

export default function useAddCategory() {
  const { mutate } = useSWRConfig();
  const [isLoading, setIsLoading] = useState(false);

  const addCategory = async (
    data: Pick<Category, "name" | "status">
  ): Promise<Category> => {
    const loadingToast = toast.loading("Đang thêm danh mục...");
    setIsLoading(true);
    try {
      const res = await adminApi.post<Category>("/api/category", data);
      await mutate(
        (key) => typeof key === "string" && key.startsWith("/api/category")
      );
      toast.dismiss(loadingToast);
      toast.success("Thêm danh mục thành công");
      return res.data;
    } finally {
      toast.dismiss(loadingToast);
      setIsLoading(false);
    }
  };

  return { addCategory, isLoading };
}
