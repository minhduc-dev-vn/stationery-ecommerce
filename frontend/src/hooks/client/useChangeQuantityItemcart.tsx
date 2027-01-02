import { useState } from "react";
import { useSWRConfig } from "swr";
import { clientApi } from "../../api/httpClient";

export function useChangeQuantityItemCart() {
  const { mutate } = useSWRConfig();
  const [isLoading, setIsLoading] = useState(false);

  const changeQuantity = async (id: string, quantity: number) => {
    if (!id || quantity <= 0) {
      return;
    }
    setIsLoading(true);
    try {
      await clientApi.put(`/api/cart/item/${id}`, null, {
        params: { quantity },
      });
      await mutate(
        (key) =>
          Array.isArray(key) && key.some((part) => part === "/api/cart/me")
      );
    } finally {
      setIsLoading(false);
    }
  };

  return { changeQuantity, isLoading };
}
