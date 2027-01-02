import useSWR from "swr";
import { clientFetcher } from "../../api/httpClient";
import type { Address } from "../../types/type";

export default function useGetAddress(id: string, userId: string) {
  const key =
    id && userId ? (`/api/address/${userId}/${id}` as const) : null;

  const { data, error, isLoading, mutate } = useSWR<Address>(
    key,
    clientFetcher,
    {
      shouldRetryOnError: false,
      revalidateOnFocus: false,
    }
  );

  return {
    address: data,
    isLoading,
    error,
    mutate,
  };
}
