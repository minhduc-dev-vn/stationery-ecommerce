import useSWR from "swr";
import { adminFetcher } from "../../api/httpClient";
import type { Category } from "../../types/type";

export default function useGetCategories1() {
  const { data, error, isLoading, mutate } = useSWR<Category[]>(
    "/api/category/all",
    adminFetcher,
    {
      shouldRetryOnError: false,
      revalidateOnFocus: false,
    }
  );

  return {
    categories: data ?? [],
    isLoading,
    error,
    mutate,
  };
}
