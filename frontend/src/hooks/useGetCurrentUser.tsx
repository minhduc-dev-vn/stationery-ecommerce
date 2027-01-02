import { useEffect, useState } from "react";
import useSWR from "swr";
import {
  adminApi,
  clientApi,
  type GocButRequestConfig,
  isUnauthorizedError,
} from "../api/httpClient";
import type { User } from "../types/type";
import {
  AUTH_CHANGED_EVENT,
  type AuthScope,
  clearAuthToken,
  getAuthToken,
  notifySessionExpired,
} from "../utils/auth";

type AuthMeKey = readonly ["/api/auth/me", AuthScope, string];

const fetchCurrentUser = async ([, scope]: AuthMeKey): Promise<User> => {
  const api = scope === "admin" ? adminApi : clientApi;
  try {
    const res = await api.get<User>("/api/auth/me", {
      skipAuthErrorHandler: true,
    } as GocButRequestConfig);
    return res.data;
  } catch (error) {
    if (isUnauthorizedError(error)) {
      const hadToken = Boolean(getAuthToken(scope));
      clearAuthToken(scope);
      if (hadToken) {
        notifySessionExpired(
          scope,
          "Phiên đăng nhập đã hết hạn hoặc tài khoản đã bị khóa. Vui lòng đăng nhập lại."
        );
      }
    }
    throw error;
  }
};

export default function useGetCurrentUser(type: AuthScope) {
  const [token, setToken] = useState<string | null>(() => getAuthToken(type));

  useEffect(() => {
    const syncToken = () => {
      setToken(getAuthToken(type));
    };

    syncToken();
    window.addEventListener(AUTH_CHANGED_EVENT, syncToken);
    window.addEventListener("storage", syncToken);
    return () => {
      window.removeEventListener(AUTH_CHANGED_EVENT, syncToken);
      window.removeEventListener("storage", syncToken);
    };
  }, [type]);

  const swrKey: AuthMeKey | null = token
    ? ["/api/auth/me", type, token]
    : null;

  const { data, error, isLoading, isValidating, mutate } = useSWR<User>(
    swrKey,
    fetchCurrentUser,
    {
      shouldRetryOnError: false,
      revalidateOnFocus: true,
      revalidateOnReconnect: true,
      dedupingInterval: 2000,
    }
  );

  return {
    user: token ? data : undefined,
    hasToken: Boolean(token),
    isLoading: Boolean(token) && isLoading,
    isValidating: Boolean(token) && isValidating,
    error: token ? error : undefined,
    mutate,
  };
}
