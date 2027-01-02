import { useState } from "react";
import toast from "react-hot-toast";
import { clientApi } from "../../api/httpClient";
import type { Address } from "../../types/type";

export default function useAddAddress() {
  const [isLoading, setIsLoading] = useState(false);
  const addAddress = async (data: Address & { userId?: string }) => {
    if (!data) {
      return;
    }
    const loadingToast = toast.loading("Đang thêm địa chỉ...");
    setIsLoading(true);
    try {
      await clientApi.post("/api/address", data);
      toast.dismiss(loadingToast);
      toast.success("Thêm địa chỉ thành công");
    } finally {
      toast.dismiss(loadingToast);
      setIsLoading(false);
    }
  };

  return { addAddress, isLoading };
}
