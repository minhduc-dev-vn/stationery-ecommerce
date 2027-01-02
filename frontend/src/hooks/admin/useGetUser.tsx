import useSWR from "swr";
import { adminFetcher } from "../../api/httpClient";
import type { User } from "../../types/type";

export default function useGetUser(id?: string) {
  const url = id ? `/api/user/${id}` : null;
  const { data, error, isLoading, mutate } = useSWR<User>(url, adminFetcher, {
    shouldRetryOnError: false,
    revalidateOnFocus: false,
  });

  return {
    user: data,
    isLoading,
    error,
    mutate,
  };
}
