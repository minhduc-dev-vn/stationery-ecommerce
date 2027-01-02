import useSWR from "swr";
import { adminFetcher } from "../../api/httpClient";
import type { Brand } from "../../types/type";

export default function useGetBrandsAll() {
  const { data, error, isLoading, mutate } = useSWR<Brand[]>(
    "/api/brand/all",
    adminFetcher,
    {
      shouldRetryOnError: false,
      revalidateOnFocus: false,
    }
  );

  return {
    brands: data ?? [],
    isLoading,
    error,
    mutate,
  };
}
