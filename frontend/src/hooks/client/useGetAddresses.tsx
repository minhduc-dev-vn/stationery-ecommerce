import useSWR from "swr";
import { clientFetcher } from "../../api/httpClient";
import type { Address } from "../../types/type";

export default function useGetAddresses(userId: string) {
  const key = userId ? ["/api/address/me", userId] : null;

  const { data, error, isLoading, mutate } = useSWR<Address[]>(
    key,
    ([url]: [string, string]) => clientFetcher<Address[]>(url),
    {
      shouldRetryOnError: false,
      revalidateOnFocus: false,
    }
  );

  return {
    addresses: data ?? [],
    isLoading,
    error,
    mutate,
  };
}
