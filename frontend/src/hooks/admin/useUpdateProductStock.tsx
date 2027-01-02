import { useState } from "react";
import toast from "react-hot-toast";
import { useSWRConfig } from "swr";
import { adminApi } from "../../api/httpClient";

interface UpdateStockResponse {
  id: string;
  stock: number;
}

export default function useUpdateProductStock() {
  const { mutate } = useSWRConfig();
  const [isLoading, setIsLoading] = useState(false);

  const updateProductStock = async (
    id: string,
    stock: number
  ): Promise<UpdateStockResponse | undefined> => {
    if (!id) return undefined;

    const loadingToast = toast.loading("Đang cập nhật tồn kho...");
    setIsLoading(true);
    try {
      const res = await adminApi.patch<UpdateStockResponse>(
        `/api/product/stock/${id}`,
        { stock }
      );
      await mutate(
        (key) => typeof key === "string" && key.startsWith("/api/product")
      );
      toast.dismiss(loadingToast);
      toast.success("Cập nhật tồn kho thành công");
      return res.data;
    } finally {
      toast.dismiss(loadingToast);
      setIsLoading(false);
    }
  };

  return { updateProductStock, isLoading };
}
