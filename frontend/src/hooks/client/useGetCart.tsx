import axios from "axios";
import useSWR from "swr";
import { clientApi, type GocButRequestConfig } from "../../api/httpClient";
import type { Cart } from "../../types/type";

const fetchMyCart = async ([, url]: readonly [string, string]): Promise<Cart | null> => {
  try {
    const res = await clientApi.get<Cart>(url, {
      skipAuthErrorHandler: true,
    } as GocButRequestConfig);
    return res.data;
  } catch (error) {
    // Khách hàng mới chưa có giỏ hàng -> backend trả 404 là trạng thái bình thường
    if (axios.isAxiosError(error) && error.response?.status === 404) {
      return { items: [] };
    }
    throw error;
  }
};

export default function useGetCart(userId: string) {
  const key = userId ? ([userId, "/api/cart/me"] as const) : null;

  const { data, error, isLoading, mutate } = useSWR<Cart | null>(
    key,
    fetchMyCart,
    {
      shouldRetryOnError: false,
      revalidateOnFocus: false,
    }
  );

  return {
    cart: data ?? undefined,
    isLoading,
    error,
    mutate,
  };
}
