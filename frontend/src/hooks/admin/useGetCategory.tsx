import useSWR from "swr";
import { adminFetcher } from "../../api/httpClient";
import type { Category } from "../../types/type";

export default function useGetCategory(id: string | undefined) {
  const { data, error, isLoading, mutate } = useSWR<Category>(
    id ? `/api/category/${id}` : null,
    adminFetcher,
    {
      shouldRetryOnError: false,
      revalidateOnFocus: false,
    }
  );

  return {
    category: data,
    isLoading,
    error,
    mutate,
  };
}
