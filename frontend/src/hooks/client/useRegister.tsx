import { useState } from "react";
import toast from "react-hot-toast";
import {
  type GocButRequestConfig,
  publicApi,
} from "../../api/httpClient";
import type { RegisterPayload, User } from "../../types/type";

export default function useRegister() {
  const [isLoading, setIsLoading] = useState(false);

  const handleRegister = async (data: RegisterPayload): Promise<User> => {
    setIsLoading(true);
    try {
      const payload: RegisterPayload = {
        fullname: data.fullname.trim(),
        email: data.email.trim().toLowerCase(),
        password: data.password,
      };
      const res = await publicApi.post<User>("/api/auth/register", payload, {
        skipAuthErrorHandler: true,
      } as GocButRequestConfig);
      toast.success("Đăng ký tài khoản thành công. Vui lòng đăng nhập.");
      return res.data;
    } finally {
      setIsLoading(false);
    }
  };

  return { handleRegister, isLoading };
}
