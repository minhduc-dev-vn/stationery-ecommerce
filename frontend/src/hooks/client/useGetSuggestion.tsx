import { useState } from "react";
import useSWR from "swr";
import { publicFetcher } from "../../api/httpClient";
import type { Product } from "../../types/type";

interface ResponseType {
  products: Product[];
}

export default function useGetSuggestion() {
  const [keyword, setKeyword] = useState("");
  const trimmed = keyword.trim();

  const url = trimmed
    ? `/api/product/active?q=${encodeURIComponent(trimmed)}&page=1`
    : null;

  const { data, error, isLoading, mutate } = useSWR<ResponseType>(
    url,
    publicFetcher,
    {
      shouldRetryOnError: false,
      revalidateOnFocus: false,
    }
  );

  return {
    products: data?.products ?? [],
    setKeyword,
    isLoading,
    error,
    mutate,
  };
}
