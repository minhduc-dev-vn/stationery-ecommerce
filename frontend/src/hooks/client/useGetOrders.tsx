import { useSearchParams } from "react-router-dom";
import useSWR from "swr";
import { clientFetcher } from "../../api/httpClient";
import type { Order } from "../../types/type";

interface ResponseType {
  orders: Order[];
  totalPages: number;
  total: number;
}

export default function useGetOrders(userId: string) {
  const [searchParams] = useSearchParams();

  const page = parseInt(searchParams.get("page") || "1", 10);
  const status = searchParams.get("status");

  const query = new URLSearchParams();
  if (page) query.set("page", page.toString());
  if (status) query.set("status", status);

  const url = `/api/order/me?${query.toString()}`;
  const key = userId ? ([url, userId] as const) : null;

  const { data, error, isLoading, mutate } = useSWR<ResponseType>(
    key,
    ([endpoint]) => clientFetcher<ResponseType>(endpoint),
    {
      shouldRetryOnError: false,
      revalidateOnFocus: false,
    }
  );

  return {
    orders: data?.orders ?? [],
    totalPages: data?.totalPages || 1,
    totalItems: data?.total || 0,
    currentPage: page,
    isLoading,
    error,
    mutate,
  };
}
