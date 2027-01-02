import useSWR from "swr";
import { publicFetcher } from "../../api/httpClient";
import type { Product } from "../../types/type";

interface ResponseType {
  products: Product[];
  totalPages: number;
  total: number;
}

export default function useGetProductsByCategory(
  slug: string | undefined,
  params?: {
    page?: number;
    q?: string | null;
    sort?: string | null;
    min?: string | null;
    max?: string | null;
    discountedOnly?: boolean;
  }
) {
  const query = new URLSearchParams();
  query.set("page", String(params?.page ?? 1));
  if (params?.q) query.set("q", params.q);
  if (params?.sort) query.set("sort", params.sort);
  if (params?.min) query.set("min", params.min);
  if (params?.max) query.set("max", params.max);

  let basePath = "/api/product/active";
  if (params?.discountedOnly) {
    basePath = "/api/product/active/discount";
  } else if (slug && slug !== "all") {
    basePath = `/api/product/active/category/${encodeURIComponent(slug)}`;
  }

  const url = `${basePath}?${query.toString()}`;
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
    totalPages: data?.totalPages || 1,
    totalItems: data?.total || 0,
    isLoading,
    error,
    mutate,
  };
}
