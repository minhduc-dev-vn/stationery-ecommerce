import useSWR from "swr";
import { clientFetcher } from "../../api/httpClient";
import type { Order } from "../../types/type";

export default function useGetOrder(userId: string, orderCode: string) {
  const key =
    userId && orderCode
      ? ([`/api/order/me/${encodeURIComponent(orderCode)}`, userId] as const)
      : null;

  const { data, error, isLoading, mutate } = useSWR<Order>(
    key,
    ([endpoint]) => clientFetcher<Order>(endpoint),
    {
      shouldRetryOnError: false,
      revalidateOnFocus: false,
    }
  );

  return {
    order: data,
    isLoading,
    error,
    mutate,
  };
}
