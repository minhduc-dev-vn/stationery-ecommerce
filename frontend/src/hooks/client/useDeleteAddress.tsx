import { useState } from "react";
import toast from "react-hot-toast";
import Swal from "sweetalert2";
import { clientApi } from "../../api/httpClient";

export default function useDeleteAddress() {
  const [isLoading, setIsLoading] = useState(false);
  const deleteAddress = async (id: string): Promise<boolean> => {
    const result = await Swal.fire({
      title: "Xác nhận xóa địa chỉ?",
      text: "Bạn có chắc muốn xóa địa chỉ này khỏi sổ địa chỉ không?",
      icon: "warning",
      showCancelButton: true,
      confirmButtonColor: "#C62028",
      confirmButtonText: "Xóa",
      cancelButtonText: "Hủy",
    });

    if (!result.isConfirmed || !id) return false;

    const loadingToast = toast.loading("Đang xóa địa chỉ...");
    setIsLoading(true);
    try {
      await clientApi.delete(`/api/address/${id}`);
      toast.dismiss(loadingToast);
      toast.success("Xóa địa chỉ thành công");
      return true;
    } finally {
      toast.dismiss(loadingToast);
      setIsLoading(false);
    }
  };

  return { deleteAddress, isLoading };
}
