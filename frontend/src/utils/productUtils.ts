import Swal from "sweetalert2";
import { BACKEND_URL } from "../api/httpClient";

export const ALLOWED_SALE_UNITS = [
  "cây",
  "bộ",
  "quyển",
  "xấp",
  "ram",
  "cái",
  "hộp",
  "chiếc",
] as const;

export const MAX_PRODUCT_NAME_LENGTH = 100;
export const MAX_PRODUCT_SPEC_LENGTH = 255;
export const MAX_PRODUCT_PRICE = 1_000_000_000;
export const MAX_PRODUCT_STOCK = 1_000_000;
export const MAX_PRODUCT_IMAGES = 10;
export const MAX_PRODUCT_IMAGE_SIZE = 5 * 1024 * 1024;
export const FALLBACK_PRODUCT_IMAGE = "/assets/notfound1.png";

const ALLOWED_IMAGE_EXTENSIONS = new Set(["jpg", "jpeg", "png", "webp"]);
const ALLOWED_IMAGE_MIME_TYPES = new Set([
  "image/jpeg",
  "image/png",
  "image/webp",
]);

export function formatVnd(value: number | undefined | null): string {
  const safe = typeof value === "number" && Number.isFinite(value) ? value : 0;
  return `${new Intl.NumberFormat("vi-VN").format(safe)} ₫`;
}

export function resolveProductImageUrl(imagePath?: string | null): string {
  if (!imagePath || !imagePath.trim()) {
    return FALLBACK_PRODUCT_IMAGE;
  }
  const clean = imagePath.trim();
  if (/^https?:\/\//i.test(clean) || clean.startsWith("blob:")) {
    return clean;
  }
  const base = BACKEND_URL.replace(/\/+$/, "");
  const suffix = clean.startsWith("/") ? clean : `/${clean}`;
  return `${base}${suffix}`;
}

export function validateImageFileClient(file: File): string | null {
  if (!file || file.size <= 0) {
    return "File hình ảnh rỗng hoặc không hợp lệ.";
  }
  if (file.size > MAX_PRODUCT_IMAGE_SIZE) {
    return `File "${file.name}" vượt quá giới hạn dung lượng 5MB.`;
  }
  const ext = file.name.includes(".")
    ? file.name.substring(file.name.lastIndexOf(".") + 1).toLowerCase()
    : "";
  if (!ALLOWED_IMAGE_EXTENSIONS.has(ext)) {
    return `File "${file.name}" không đúng định dạng. Chỉ chấp nhận JPG, PNG hoặc WEBP.`;
  }
  if (file.type && !ALLOWED_IMAGE_MIME_TYPES.has(file.type)) {
    return `File "${file.name}" có loại nội dung không hợp lệ. Chỉ chấp nhận JPG, PNG hoặc WEBP.`;
  }
  return null;
}

export async function confirmProductStatusChange(
  targetStatus: number,
  displayName?: string
): Promise<boolean> {
  const isHiding = targetStatus === 0;
  const subject = displayName ? `sản phẩm "${displayName}"` : "sản phẩm này";

  const result = await Swal.fire({
    title: isHiding ? "Xác nhận ẩn sản phẩm?" : "Xác nhận hiện sản phẩm?",
    text: isHiding
      ? `Bạn có chắc muốn ẩn ${subject}? Sản phẩm sẽ ngừng hiển thị trên cửa hàng nhưng vẫn giữ nguyên dữ liệu lịch sử và đơn hàng cũ.`
      : `Bạn có chắc muốn hiển thị bán lại ${subject}? Sản phẩm cần thuộc danh mục đang hiển thị và có ít nhất một hình ảnh hợp lệ.`,
    icon: "warning",
    showCancelButton: true,
    confirmButtonColor: isHiding ? "#C62028" : "#0d9488",
    confirmButtonText: isHiding ? "Ẩn sản phẩm" : "Hiện sản phẩm",
    cancelButtonText: "Hủy",
  });

  return result.isConfirmed;
}
