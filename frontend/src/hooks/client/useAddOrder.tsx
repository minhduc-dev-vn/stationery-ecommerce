import { useState } from "react";
import { useSWRConfig } from "swr";
import { clientApi } from "../../api/httpClient";
import type { Order, OrderAdd } from "../../types/type";

export default function useAddOrder() {
  const { mutate } = useSWRConfig();
  const [isLoading, setIsLoading] = useState(false);

  const addOrder = async (data: OrderAdd): Promise<Order | undefined> => {
    if (!data) {
      return undefined;
    }
    setIsLoading(true);
    try {
      const res = await clientApi.post<Order>("/api/order/me", data);
      await mutate(
        (key) =>
          (Array.isArray(key) &&
            key.some(
              (part) =>
                typeof part === "string" &&
                (part === "/api/cart/me" || part.startsWith("/api/order/me"))
            )) ||
          (typeof key === "string" && key.startsWith("/api/product"))
      );
      return res.data;
    } finally {
      setIsLoading(false);
    }
  };

  return { addOrder, isLoading };
}
