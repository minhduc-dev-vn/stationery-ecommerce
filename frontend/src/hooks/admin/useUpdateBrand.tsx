import { useState } from "react";
import toast from "react-hot-toast";
import { useSWRConfig } from "swr";
import { adminApi } from "../../api/httpClient";
import type { Brand } from "../../types/type";

export default function useUpdateBrand(id: string) {
  const { mutate } = useSWRConfig();
  const [isLoading, setIsLoading] = useState(false);

  const updateBrand = async (
    data: Pick<Brand, "name">
  ): Promise<Brand | undefined> => {
    if (!id) return undefined;

    const loadingToast = toast.loading("Đang cập nhật thương hiệu...");
    setIsLoading(true);
    try {
      const res = await adminApi.put<Brand>(`/api/brand/${id}`, data);
      await mutate(
        (key) => typeof key === "string" && key.startsWith("/api/brand")
      );
      toast.dismiss(loadingToast);
      toast.success("Cập nhật thương hiệu thành công");
      return res.data;
    } finally {
      toast.dismiss(loadingToast);
      setIsLoading(false);
    }
  };

  return { updateBrand, isLoading };
}
