import useSWR from "swr";
import { publicFetcher } from "../../api/httpClient";
import type { Product } from "../../types/type";

interface ResponseType {
  products: Product[];
}

export default function useGetBestsellerProducts() {
  const { data, error, isLoading, mutate } = useSWR<ResponseType>(
    "/api/product/active/bestseller",
    publicFetcher,
    {
      shouldRetryOnError: false,
      revalidateOnFocus: false,
    }
  );

  return {
    products: data?.products ?? [],
    isLoading,
    error,
    mutate,
  };
}
