import useSWR from "swr";
import { publicFetcher } from "../../api/httpClient";
import type { Product } from "../../types/type";

export default function useGetProductDetail(slug: string | undefined) {
  const key = slug ? `/api/product/slug/${encodeURIComponent(slug)}` : null;

  const { data, error, isLoading, mutate } = useSWR<Product>(
    key,
    publicFetcher,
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
