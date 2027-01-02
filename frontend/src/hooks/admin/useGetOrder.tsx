import useSWR from "swr";
import { adminFetcher } from "../../api/httpClient";
import type { Order } from "../../types/type";

export default function useGetOrder(id: string) {
  const url = id ? `/api/order/${id}` : null;
  const { data, error, isLoading, mutate } = useSWR<Order>(url, adminFetcher, {
    shouldRetryOnError: false,
    revalidateOnFocus: false,
  });

  return {
    order: data,
    isLoading,
    error,
    mutate,
  };
}
