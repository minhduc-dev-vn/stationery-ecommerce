import Swal from "sweetalert2";

/**
 * Hộp thoại xác nhận dùng chung cho thao tác ẩn/hiện danh mục
 * tại cả trang danh sách (useUpdateStatusCategory) và trang chỉnh sửa (EditCategory).
 */
export async function confirmCategoryStatusChange(
  targetStatus: number,
  displayName?: string
): Promise<boolean> {
  const isHiding = targetStatus === 0;
  const subject = displayName ? `danh mục "${displayName}"` : "danh mục này";

  const result = await Swal.fire({
    title: isHiding ? "Xác nhận ẩn danh mục?" : "Xác nhận hiển thị danh mục?",
    text: isHiding
      ? `Bạn có chắc muốn ẩn ${subject}? Các sản phẩm đang bán thuộc danh mục này cũng sẽ bị ẩn theo, và khi hiện lại danh mục các sản phẩm sẽ không tự động hiển thị lại.`
      : `Bạn có chắc muốn hiển thị lại ${subject}? Các sản phẩm đã bị ẩn trước đó sẽ không tự động được kích hoạt lại.`,
    icon: "warning",
    showCancelButton: true,
    confirmButtonColor: isHiding ? "#C62028" : "#0d9488",
    confirmButtonText: isHiding ? "Ẩn danh mục" : "Hiển thị danh mục",
    cancelButtonText: "Hủy",
  });

  return result.isConfirmed;
}
