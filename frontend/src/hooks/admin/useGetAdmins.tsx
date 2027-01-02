import { useSearchParams } from "react-router-dom";
import useSWR from "swr";
import { adminFetcher } from "../../api/httpClient";
import type { User } from "../../types/type";

interface ResponseType {
  admins: User[];
  totalPages: number;
  total: number;
}

export default function useGetAdmins() {
  const [searchParams] = useSearchParams();

  const page = parseInt(searchParams.get("page") || "1", 10);
  const limit = parseInt(searchParams.get("limit") || "12", 10);
  const q = searchParams.get("q");
  const status = searchParams.get("status");
  const role = searchParams.get("role");

  const query = new URLSearchParams();
  if (page) query.set("page", page.toString());
  if (limit) query.set("limit", limit.toString());
  if (q) query.set("q", q);
  if (status !== null && status !== "") query.set("status", status);
  if (role !== null && role !== "") query.set("role", role);

  const url = `/api/user/admin?${query.toString()}`;

  const { data, error, isLoading, mutate } = useSWR<ResponseType>(
    url,
    adminFetcher,
    {
      shouldRetryOnError: false,
      revalidateOnFocus: false,
    }
  );

  return {
    admins: data?.admins ?? [],
    totalPages: data?.totalPages || 1,
    totalItems: data?.total || 0,
    currentPage: page,
    limit,
    isLoading,
    error,
    mutate,
  };
}
