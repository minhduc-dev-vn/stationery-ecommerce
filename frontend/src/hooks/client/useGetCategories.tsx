import useSWR from "swr";
import { publicFetcher } from "../../api/httpClient";
import type { Category } from "../../types/type";

interface ResponseType {
  categories: Category[];
}

export default function useGetCategories() {
  const { data, error, isLoading, mutate } = useSWR<ResponseType>(
    "/api/category/active",
    publicFetcher,
    {
      shouldRetryOnError: false,
      revalidateOnFocus: false,
    }
  );

  return {
    categories: data?.categories ?? [],
    isLoading,
    error,
    mutate,
  };
}
