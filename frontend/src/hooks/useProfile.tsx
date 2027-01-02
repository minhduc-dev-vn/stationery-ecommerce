import { useState } from "react";
import useSWR from "swr";
import { adminApi, clientApi } from "../api/httpClient";
import type {
  ChangePasswordPayload,
  UpdateProfilePayload,
  User,
} from "../types/type";
import type { AuthScope } from "../utils/auth";
import useGetCurrentUser from "./useGetCurrentUser";

type ProfileCacheKey = readonly ["/api/user/me", AuthScope, string];

const fetchProfile = async ([, scope]: ProfileCacheKey): Promise<User> => {
  const api = scope === "admin" ? adminApi : clientApi;
  const res = await api.get<User>("/api/user/me");
  return res.data;
};

export default function useProfile(scope: AuthScope) {
  const { user: authUser, mutate: mutateAuthMe } = useGetCurrentUser(scope);
  const [isUpdatingProfile, setIsUpdatingProfile] = useState(false);
  const [isChangingPassword, setIsChangingPassword] = useState(false);

  // Phân biệt cache theo cả scope lẫn userId để hai khu vực không ghi đè nhau
  const swrKey: ProfileCacheKey | null = authUser?.id
    ? ["/api/user/me", scope, authUser.id]
    : null;

  const { data, error, isLoading, mutate } = useSWR<User>(
    swrKey,
    fetchProfile,
    {
      shouldRetryOnError: false,
      revalidateOnFocus: false,
      fallbackData: authUser,
    }
  );

  const api = scope === "admin" ? adminApi : clientApi;

  const updateProfile = async (payload: UpdateProfilePayload): Promise<User> => {
    setIsUpdatingProfile(true);
    try {
      const res = await api.put<User>("/api/user/me", payload);
      const updated = res.data;
      // Đồng bộ tức thì cả /api/user/me và /api/auth/me (Header & ProfileMenu)
      await mutate(updated, { revalidate: false });
      await mutateAuthMe(updated, { revalidate: false });
      return updated;
    } finally {
      setIsUpdatingProfile(false);
    }
  };

  const changePassword = async (
    payload: ChangePasswordPayload
  ): Promise<string> => {
    setIsChangingPassword(true);
    try {
      const res = await api.patch<{ message?: string }>(
        "/api/user/me/password",
        payload
      );
      return (
        res.data?.message ||
        "Đổi mật khẩu thành công. Vui lòng đăng nhập lại."
      );
    } finally {
      setIsChangingPassword(false);
    }
  };

  return {
    profile: data ?? authUser,
    isLoading: Boolean(swrKey) && isLoading && !authUser,
    error,
    isUpdatingProfile,
    isChangingPassword,
    updateProfile,
    changePassword,
    mutate,
  };
}
