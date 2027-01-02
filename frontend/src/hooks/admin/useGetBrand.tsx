import useSWR from "swr";
import { adminFetcher } from "../../api/httpClient";
import type { Brand } from "../../types/type";

export default function useGetBrand(id: string | undefined) {
  const { data, error, isLoading, mutate } = useSWR<Brand>(
    id ? `/api/brand/${id}` : null,
    adminFetcher,
    {
      shouldRetryOnError: false,
      revalidateOnFocus: false,
    }
  );

  return {
    brand: data,
    isLoading,
    error,
    mutate,
  };
}
