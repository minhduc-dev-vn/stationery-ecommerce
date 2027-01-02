import { useState } from "react";
import toast from "react-hot-toast";
import { useSWRConfig } from "swr";
import { adminApi } from "../../api/httpClient";
import type { Brand } from "../../types/type";

export default function useAddBrand() {
  const { mutate } = useSWRConfig();
  const [isLoading, setIsLoading] = useState(false);

  const addBrand = async (data: Pick<Brand, "name">): Promise<Brand> => {
    const loadingToast = toast.loading("Đang thêm thương hiệu...");
    setIsLoading(true);
    try {
      const res = await adminApi.post<Brand>("/api/brand", data);
      await mutate(
        (key) => typeof key === "string" && key.startsWith("/api/brand")
      );
      toast.dismiss(loadingToast);
      toast.success("Thêm thương hiệu thành công");
      return res.data;
    } finally {
      toast.dismiss(loadingToast);
      setIsLoading(false);
    }
  };

  return { addBrand, isLoading };
}
