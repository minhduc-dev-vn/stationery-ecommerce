import { useState } from "react";
import toast from "react-hot-toast";
import { useNavigate } from "react-router-dom";
import { useSWRConfig } from "swr";
import {
  adminApi,
  clientApi,
  type GocButRequestConfig,
} from "../api/httpClient";
import {
  type AuthScope,
  clearAuthToken,
  getAuthToken,
  getLoginPathByScope,
  isScopedCacheKey,
} from "../utils/auth";

export default function useLogout() {
  const [isLoading, setIsLoading] = useState(false);
  const navigate = useNavigate();
  const { mutate } = useSWRConfig();

  const handleLogout = async (type: AuthScope) => {
    if (isLoading) return;
    setIsLoading(true);
    try {
      const token = getAuthToken(type);
      if (token) {
        const api = type === "admin" ? adminApi : clientApi;
        try {
          await api.post("/api/auth/logout", null, {
            skipAuthErrorHandler: true,
          } as GocButRequestConfig);
        } catch {
          // JWT stateless: vẫn dọn phiên client kể cả khi token đã hết hạn
        }
      }

      clearAuthToken(type);
      await mutate((key) => isScopedCacheKey(key, type), undefined, {
        revalidate: false,
      });
      toast.success("Đã đăng xuất");
      navigate(getLoginPathByScope(type), { replace: true });
    } finally {
      setIsLoading(false);
    }
  };

  return { handleLogout, isLoading };
}
