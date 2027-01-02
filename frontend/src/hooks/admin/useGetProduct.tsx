import useSWR from "swr";
import { adminFetcher } from "../../api/httpClient";
import type { Product } from "../../types/type";

export default function useGetProduct(id: string | undefined) {
  const { data, error, isLoading, mutate } = useSWR<Product>(
    id ? `/api/product/${id}` : null,
    adminFetcher,
    {
      shouldRetryOnError: false,
      revalidateOnFocus: false,
    }
  );

  return {
    product: data,
    isLoading,
    error,
    mutate,
  };
}
