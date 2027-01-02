import useSWR from "swr";
import { adminFetcher } from "../../api/httpClient";

interface ResponseType {
  totalRevenue: number;
  todayRevenue: number;
  totalSoldQuantity: number;
  todaySoldQuantity: number;
}

export default function useGetStatistic() {
  const { data, error, isLoading, mutate } = useSWR<ResponseType>(
    "/api/order/statistics",
    adminFetcher,
    {
      shouldRetryOnError: false,
      revalidateOnFocus: false,
    }
  );

  return {
    totalRevenue: data?.totalRevenue ?? 0,
    todayRevenue: data?.todayRevenue ?? 0,
    totalSoldQuantity: data?.totalSoldQuantity ?? 0,
    todaySoldQuantity: data?.todaySoldQuantity ?? 0,
    isLoading,
    error,
    mutate,
  };
}
