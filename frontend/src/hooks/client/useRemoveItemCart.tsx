import { useState } from "react";
import { useSWRConfig } from "swr";
import { clientApi } from "../../api/httpClient";

export function useRemoveItemCart() {
  const { mutate } = useSWRConfig();
  const [isLoading, setIsLoading] = useState(false);

  const removeItem = async (id: string) => {
    if (!id) {
      return;
    }
    setIsLoading(true);
    try {
      await clientApi.delete(`/api/cart/item/${id}`);
      await mutate(
        (key) =>
          Array.isArray(key) && key.some((part) => part === "/api/cart/me")
      );
    } finally {
      setIsLoading(false);
    }
  };

  return { removeItem, isLoading };
}
