import { useState } from "react";
import toast from "react-hot-toast";
import Swal from "sweetalert2";
import { useSWRConfig } from "swr";
import { adminApi } from "../../api/httpClient";

export default function useDeleteProductImage() {
  const { mutate } = useSWRConfig();
  const [isLoading, setIsLoading] = useState(false);

  const deleteProductImage = async (
    imageId: string,
    productId: string
  ): Promise<boolean> => {
    if (!imageId || !productId) return false;

    const result = await Swal.fire({
      title: "Xác nhận xóa hình ảnh?",
      text: "Bạn có chắc muốn xóa hình ảnh này khỏi sản phẩm? Sản phẩm đang bán phải giữ lại ít nhất một hình ảnh hợp lệ.",
      icon: "warning",
      showCancelButton: true,
      confirmButtonColor: "#C62028",
      confirmButtonText: "Xóa ảnh",
      cancelButtonText: "Hủy",
    });

    if (!result.isConfirmed) {
      return false;
    }

    const loadingToast = toast.loading("Đang xóa hình ảnh...");
    setIsLoading(true);
    try {
      await adminApi.delete(`/api/product/image/${imageId}`, {
        params: { productId },
      });
      await mutate(
        (key) => typeof key === "string" && key.startsWith("/api/product")
      );
      toast.dismiss(loadingToast);
      toast.success("Đã xóa hình ảnh thành công");
      return true;
    } finally {
      toast.dismiss(loadingToast);
      setIsLoading(false);
    }
  };

  return { deleteProductImage, isLoading };
}
