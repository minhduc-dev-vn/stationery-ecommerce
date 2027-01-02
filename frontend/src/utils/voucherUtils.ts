import type { Voucher, VoucherStatusCode } from "../types/type";
import { formatVnd } from "./productUtils";

export function formatVoucherDiscount(
  voucher: Pick<Voucher, "discountType" | "discountValue" | "maxDiscountAmount">
): string {
  if (voucher.discountType === "PERCENTAGE") {
    const cap =
      voucher.maxDiscountAmount && voucher.maxDiscountAmount > 0
        ? ` (tối đa ${formatVnd(voucher.maxDiscountAmount)})`
        : "";
    return `Giảm ${voucher.discountValue}%${cap}`;
  }
  return `Giảm ${formatVnd(voucher.discountValue)}`;
}

export function getVoucherStatusMeta(status: VoucherStatusCode | string): {
  label: string;
  badgeClass: string;
} {
  switch (status) {
    case "ACTIVE":
      return {
        label: "Đang hoạt động",
        badgeClass: "bg-emerald-50 text-emerald-700 border-emerald-200",
      };
    case "UPCOMING":
      return {
        label: "Sắp diễn ra",
        badgeClass: "bg-blue-50 text-blue-700 border-blue-200",
      };
    case "EXPIRED":
      return {
        label: "Đã hết hạn",
        badgeClass: "bg-gray-100 text-gray-600 border-gray-200",
      };
    case "EXHAUSTED":
      return {
        label: "Đã hết lượt",
        badgeClass: "bg-amber-50 text-amber-700 border-amber-200",
      };
    case "PAUSED":
      return {
        label: "Đã tạm dừng",
        badgeClass: "bg-red-50 text-red-700 border-red-200",
      };
    default:
      return {
        label: status || "Không xác định",
        badgeClass: "bg-gray-100 text-gray-600 border-gray-200",
      };
  }
}

export function getUsageStatusMeta(status: string): {
  label: string;
  badgeClass: string;
} {
  switch (status) {
    case "USED":
      return {
        label: "Đã sử dụng",
        badgeClass: "bg-emerald-50 text-emerald-700 border-emerald-200",
      };
    case "RESERVED":
      return {
        label: "Đang giữ lượt",
        badgeClass: "bg-amber-50 text-amber-700 border-amber-200",
      };
    case "RELEASED":
      return {
        label: "Đã giải phóng",
        badgeClass: "bg-gray-100 text-gray-600 border-gray-200",
      };
    case "REFUNDED":
      return {
        label: "Đã hoàn lượt",
        badgeClass: "bg-blue-50 text-blue-700 border-blue-200",
      };
    default:
      return {
        label: status,
        badgeClass: "bg-gray-100 text-gray-600 border-gray-200",
      };
  }
}

export function formatDateTimeVn(iso?: string | null): string {
  if (!iso) return "—";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return iso;
  return d.toLocaleString("vi-VN", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

export function toDateTimeLocalInput(iso?: string | null): string {
  if (!iso) return "";
  // Backend LocalDateTime serialized as "YYYY-MM-DDTHH:mm:ss"
  return iso.slice(0, 16);
}
