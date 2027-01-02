import { useState } from "react";
import toast from "react-hot-toast";
import { useSWRConfig } from "swr";
import { adminApi } from "../../api/httpClient";
import type { User } from "../../types/type";

export default function useUpdateUser(id: string) {
  const { mutate } = useSWRConfig();
  const [isLoading, setIsLoading] = useState(false);

  const updateUser = async (data: Partial<User>): Promise<User | undefined> => {
    if (!id || !data) return undefined;
    const loadingToast = toast.loading("Đang cập nhật tài khoản...");
    setIsLoading(true);
    try {
      const res = await adminApi.put<User>(`/api/user/${id}`, data);
      await mutate(
        (key) =>
          typeof key === "string" &&
          (key.startsWith("/api/user/customer") ||
            key.startsWith("/api/user/admin") ||
            key === `/api/user/${id}`)
      );
      toast.dismiss(loadingToast);
      toast.success("Cập nhật tài khoản thành công");
      return res.data;
    } finally {
      toast.dismiss(loadingToast);
      setIsLoading(false);
    }
  };

  return { updateUser, isLoading };
}
