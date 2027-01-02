import { useState } from "react";
import toast from "react-hot-toast";
import Swal from "sweetalert2";
import { adminApi } from "../../api/httpClient";

export default function useUpdateStatusUser() {
  const [isLoading, setIsLoading] = useState(false);

  const updateStatusUser = async (
    id: string,
    targetStatus: number,
    displayName?: string
  ): Promise<boolean> => {
    if (!id) {
      return false;
    }

    const isLocking = targetStatus === 0;
    const action = isLocking ? "khóa" : "mở khóa";
    const subject = displayName ? `tài khoản "${displayName}"` : "tài khoản này";

    const result = await Swal.fire({
      title: `Xác nhận ${action} tài khoản?`,
      text: isLocking
        ? `Bạn có chắc muốn khóa ${subject}? Tài khoản bị khóa sẽ không thể đăng nhập và phiên hiện tại sẽ bị từ chối.`
        : `Bạn có chắc muốn mở khóa ${subject} để cho phép đăng nhập trở lại?`,
      icon: "warning",
      showCancelButton: true,
      confirmButtonColor: isLocking ? "#C62028" : "#0d9488",
      confirmButtonText: isLocking ? "Khóa tài khoản" : "Mở khóa",
      cancelButtonText: "Hủy",
    });

    if (!result.isConfirmed) {
      return false;
    }

    const loadingToast = toast.loading(
      isLocking ? "Đang khóa tài khoản..." : "Đang mở khóa tài khoản..."
    );

    setIsLoading(true);
    try {
      await adminApi.patch(`/api/user/status/${id}`, { status: targetStatus });
      toast.dismiss(loadingToast);
      toast.success(
        isLocking ? "Đã khóa tài khoản thành công" : "Đã mở khóa tài khoản thành công"
      );
      return true;
    } finally {
      toast.dismiss(loadingToast);
      setIsLoading(false);
    }
  };

  return { updateStatusUser, isLoading };
}
