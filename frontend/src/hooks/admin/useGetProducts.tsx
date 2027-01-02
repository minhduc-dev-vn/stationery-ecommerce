import { useSearchParams } from "react-router-dom";
import useSWR from "swr";
import { adminFetcher } from "../../api/httpClient";
import type { Product } from "../../types/type";

interface ResponseType {
  products: Product[];
  totalPages: number;
  total: number;
}

export default function useGetProducts() {
  const [searchParams] = useSearchParams();

  const page = parseInt(searchParams.get("page") || "1", 10);
  const limit = parseInt(searchParams.get("limit") || "12", 10);
  const q = searchParams.get("q");
  const status = searchParams.get("status");
  const categoryId = searchParams.get("categoryId");
  const brandId = searchParams.get("brandId");
  const stockStatus = searchParams.get("stockStatus");

  const query = new URLSearchParams();
  if (page) query.set("page", page.toString());
  if (limit) query.set("limit", limit.toString());
  if (q) query.set("q", q);
  if (status) query.set("status", status);
  if (categoryId) query.set("categoryId", categoryId);
  if (brandId) query.set("brandId", brandId);
  if (stockStatus) query.set("stockStatus", stockStatus);

  const url = `/api/product?${query.toString()}`;

  const { data, error, isLoading, mutate } = useSWR<ResponseType>(
    url,
    adminFetcher,
    {
      shouldRetryOnError: false,
      revalidateOnFocus: false,
    }
  );

  return {
    products: data?.products ?? [],
    totalPages: data?.totalPages || 1,
    totalItems: data?.total || 0,
    currentPage: page,
    limit,
    isLoading,
    error,
    mutate,
  };
}
