import { useState } from "react";
import toast from "react-hot-toast";
import { clientApi } from "../../api/httpClient";
import type { Address } from "../../types/type";

export default function useUpdateAddress(id: string) {
  const [isLoading, setIsLoading] = useState(false);
  const updateAddress = async (data: Address & { userId?: string }) => {
    if (!id || !data) return;
    const loadingToast = toast.loading("Đang cập nhật địa chỉ...");
    setIsLoading(true);
    try {
      await clientApi.put(`/api/address/${id}`, data);
      toast.dismiss(loadingToast);
      toast.success("Cập nhật địa chỉ thành công");
    } finally {
      toast.dismiss(loadingToast);
      setIsLoading(false);
    }
  };

  return { updateAddress, isLoading };
}
