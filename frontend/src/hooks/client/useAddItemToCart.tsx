import { useState } from "react";
import toast from "react-hot-toast";
import { useSWRConfig } from "swr";
import { clientApi, getApiErrorMessage } from "../../api/httpClient";

export function useAddItemToCart() {
  const { mutate } = useSWRConfig();
  const [isLoading, setIsLoading] = useState(false);

  const addItem = async (
    productId: string,
    quantity: number
  ): Promise<boolean> => {
    if (!productId || quantity <= 0) {
      return false;
    }
    setIsLoading(true);
    try {
      await clientApi.post("/api/cart", null, {
        params: { productId, quantity },
      });
      await mutate(
        (key) =>
          Array.isArray(key) &&
          key.some((part) => part === "/api/cart/me")
      );
      toast.success("Đã thêm vào giỏ hàng");
      return true;
    } catch (err) {
      toast.error(getApiErrorMessage(err, "Không thể thêm vào giỏ hàng."));
      return false;
    } finally {
      setIsLoading(false);
    }
  };

  return { addItem, isLoading };
}
