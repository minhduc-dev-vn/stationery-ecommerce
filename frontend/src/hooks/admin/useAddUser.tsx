import { useState } from "react";
import toast from "react-hot-toast";
import { useSWRConfig } from "swr";
import { adminApi } from "../../api/httpClient";
import type { User } from "../../types/type";

export default function useAddUser() {
  const { mutate } = useSWRConfig();
  const [isLoading, setIsLoading] = useState(false);

  const addUser = async (data: User): Promise<User | undefined> => {
    if (!data) {
      return undefined;
    }
    const loadingToast = toast.loading("Đang tạo tài khoản...");
    setIsLoading(true);
    try {
      const res = await adminApi.post<User>("/api/user", data);
      await mutate(
        (key) =>
          typeof key === "string" &&
          (key.startsWith("/api/user/customer") ||
            key.startsWith("/api/user/admin"))
      );
      toast.dismiss(loadingToast);
      toast.success("Thêm tài khoản thành công");
      return res.data;
    } finally {
      toast.dismiss(loadingToast);
      setIsLoading(false);
    }
  };

  return { addUser, isLoading };
}
