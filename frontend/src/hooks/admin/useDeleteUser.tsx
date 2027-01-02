import { useState } from "react";
import toast from "react-hot-toast";
import Swal from "sweetalert2";
import { adminApi } from "../../api/httpClient";

export default function useDeleteUser() {
  const [isLoading, setIsLoading] = useState(false);

  const deleteUser = async (
    id: string,
    displayName?: string
  ): Promise<boolean> => {
    if (!id) return false;

    const subject = displayName ? `tài khoản "${displayName}"` : "tài khoản này";
    const result = await Swal.fire({
      title: "Xác nhận xóa tài khoản?",
      text: `Bạn có chắc muốn xóa vĩnh viễn ${subject}? Thao tác này không thể hoàn tác.`,
      icon: "warning",
      showCancelButton: true,
      confirmButtonColor: "#C62028",
      confirmButtonText: "Xóa tài khoản",
      cancelButtonText: "Hủy",
    });

    if (!result.isConfirmed) return false;

    const loadingToast = toast.loading("Đang xóa tài khoản...");
    setIsLoading(true);

    try {
      await adminApi.delete(`/api/user/${id}`);
      toast.dismiss(loadingToast);
      toast.success("Đã xóa tài khoản thành công");
      return true;
    } finally {
      toast.dismiss(loadingToast);
      setIsLoading(false);
    }
  };

  return { deleteUser, isLoading };
}
