import { useState } from "react";
import toast from "react-hot-toast";
import { FiEdit2, FiEye, FiPlus, FiSearch, FiX } from "react-icons/fi";
import { useSearchParams } from "react-router-dom";
import Swal from "sweetalert2";
import useSWR from "swr";
import { adminApi, getApiErrorMessage } from "../../../api/httpClient";
import type {
  Voucher,
  VoucherDiscountType,
  VoucherFormPayload,
  VoucherUsageItem,
} from "../../../types/type";
import { formatVnd } from "../../../utils/productUtils";
import {
  formatDateTimeVn,
  formatVoucherDiscount,
  getUsageStatusMeta,
  getVoucherStatusMeta,
  toDateTimeLocalInput,
} from "../../../utils/voucherUtils";
import Loading from "../../Loading";
import Pagination from "../Pagination";

interface VoucherListResponse {
  vouchers: Voucher[];
  totalPages: number;
  total: number;
}

interface VoucherUsageResponse {
  usages: VoucherUsageItem[];
  totalPages: number;
  total: number;
}

const DEFAULT_FORM: VoucherFormPayload = {
  code: "",
  name: "",
  description: "",
  discountType: "PERCENTAGE",
  discountValue: 10,
  minOrderAmount: 100000,
  maxDiscountAmount: 50000,
  usageLimit: 100,
  perUserLimit: 1,
  startAt: "",
  endAt: "",
  active: true,
};

function getDefaultDateWindow(): { startAt: string; endAt: string } {
  const now = new Date();
  const end = new Date(now.getTime() + 30 * 24 * 60 * 60 * 1000);
  const pad = (n: number) => String(n).padStart(2, "0");
  const fmt = (d: Date) =>
    `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(
      d.getHours()
    )}:${pad(d.getMinutes())}`;
  return { startAt: fmt(now), endAt: fmt(end) };
}

function VoucherManager() {
  const [searchParams, setSearchParams] = useSearchParams();
  const page = Math.max(1, parseInt(searchParams.get("page") || "1", 10) || 1);
  const q = searchParams.get("q") || "";
  const statusFilter = searchParams.get("status") || "";
  const typeFilter = searchParams.get("discountType") || "";

  const [searchInput, setSearchInput] = useState(q);
  const [formOpen, setFormOpen] = useState(false);
  const [editingVoucher, setEditingVoucher] = useState<Voucher | null>(null);
  const [form, setForm] = useState<VoucherFormPayload>(DEFAULT_FORM);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [togglingId, setTogglingId] = useState<string | null>(null);

  const [detailVoucher, setDetailVoucher] = useState<Voucher | null>(null);
  const [usagePage, setUsagePage] = useState(1);

  const queryKey = [
    "/api/admin/vouchers",
    page,
    q,
    statusFilter,
    typeFilter,
  ] as const;

  const { data, isLoading, error, mutate } = useSWR<VoucherListResponse>(
    queryKey,
    async () => {
      const params = new URLSearchParams({ page: String(page), limit: "12" });
      if (q) params.set("q", q);
      if (statusFilter) params.set("status", statusFilter);
      if (typeFilter) params.set("discountType", typeFilter);
      const res = await adminApi.get<VoucherListResponse>(
        `/api/admin/vouchers?${params.toString()}`
      );
      return res.data;
    }
  );

  const { data: usageData, isLoading: usageLoading } =
    useSWR<VoucherUsageResponse>(
      detailVoucher
        ? ["/api/admin/vouchers/usages", detailVoucher.id, usagePage]
        : null,
      async () => {
        const res = await adminApi.get<VoucherUsageResponse>(
          `/api/admin/vouchers/${detailVoucher?.id}/usages?page=${usagePage}&limit=10`
        );
        return res.data;
      }
    );

  const vouchers = data?.vouchers ?? [];
  const totalPages = data?.totalPages ?? 1;
  const totalItems = data?.total ?? 0;

  const updateFilter = (key: string, value: string) => {
    const next = new URLSearchParams(searchParams.toString());
    if (!value) {
      next.delete(key);
    } else {
      next.set(key, value);
    }
    next.set("page", "1");
    setSearchParams(next);
  };

  const handleSearchSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    updateFilter("q", searchInput.trim());
  };

  const clearFilters = () => {
    setSearchInput("");
    setSearchParams(new URLSearchParams({ page: "1" }));
  };

  const openCreateModal = () => {
    const win = getDefaultDateWindow();
    setEditingVoucher(null);
    setForm({
      ...DEFAULT_FORM,
      startAt: win.startAt,
      endAt: win.endAt,
    });
    setFormOpen(true);
  };

  const openEditModal = (v: Voucher) => {
    setEditingVoucher(v);
    setForm({
      code: v.code,
      name: v.name,
      description: v.description || "",
      discountType: v.discountType,
      discountValue: v.discountValue,
      minOrderAmount: v.minOrderAmount,
      maxDiscountAmount: v.maxDiscountAmount ?? null,
      usageLimit: v.usageLimit,
      perUserLimit: v.perUserLimit,
      startAt: toDateTimeLocalInput(v.startAt),
      endAt: toDateTimeLocalInput(v.endAt),
      active: v.active,
    });
    setFormOpen(true);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (isSubmitting) return;

    const payload: VoucherFormPayload = {
      ...form,
      code: form.code.trim().toUpperCase(),
      name: form.name.trim(),
      description: (form.description || "").trim(),
      discountValue: Number(form.discountValue),
      minOrderAmount: Number(form.minOrderAmount || 0),
      maxDiscountAmount:
        form.discountType === "PERCENTAGE" && form.maxDiscountAmount
          ? Number(form.maxDiscountAmount)
          : null,
      usageLimit: Number(form.usageLimit),
      perUserLimit: Number(form.perUserLimit),
      startAt: form.startAt.length === 16 ? `${form.startAt}:00` : form.startAt,
      endAt: form.endAt.length === 16 ? `${form.endAt}:00` : form.endAt,
    };

    setIsSubmitting(true);
    try {
      if (editingVoucher) {
        await adminApi.put(`/api/admin/vouchers/${editingVoucher.id}`, payload);
        toast.success("Cập nhật mã giảm giá thành công");
      } else {
        await adminApi.post("/api/admin/vouchers", payload);
        toast.success("Tạo mã giảm giá thành công");
      }
      setFormOpen(false);
      await mutate();
    } catch (err) {
      toast.error(getApiErrorMessage(err, "Không thể lưu mã giảm giá."));
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleToggleStatus = async (v: Voucher) => {
    if (togglingId) return;
    const nextActive = !v.active;
    const confirmed = await Swal.fire({
      title: nextActive ? "Bật mã giảm giá?" : "Tạm dừng mã giảm giá?",
      text: nextActive
        ? `Kích hoạt lại mã ${v.code} cho khách hàng áp dụng (nếu còn hạn và còn lượt).`
        : `Tạm dừng mã ${v.code}. Các đơn hàng cũ vẫn được bảo toàn.`,
      icon: "question",
      showCancelButton: true,
      confirmButtonColor: "#C62028",
      cancelButtonColor: "#6b7280",
      confirmButtonText: nextActive ? "Bật mã" : "Tạm dừng",
      cancelButtonText: "Hủy",
    });
    if (!confirmed.isConfirmed) return;

    setTogglingId(v.id);
    try {
      await adminApi.patch(`/api/admin/vouchers/${v.id}/status`, {
        active: nextActive,
      });
      toast.success(
        nextActive
          ? `Đã bật mã ${v.code}`
          : `Đã tạm dừng mã ${v.code}`
      );
      await mutate();
    } catch (err) {
      toast.error(getApiErrorMessage(err, "Không thể cập nhật trạng thái."));
    } finally {
      setTogglingId(null);
    }
  };

  const hasHistory = Boolean(editingVoucher?.hasUsageHistory);

  return (
    <div className="py-[1.3rem] px-[1.2rem] bg-[#f1f4f9] min-h-[calc(100vh-65px)] space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-xl font-bold text-[#4a4d55]">
            Quản lý mã giảm giá (Voucher)
          </h2>
          <p className="text-xs text-gray-500 mt-0.5">
            Tổng cộng {totalItems} chương trình • Trạng thái hiệu lực tự động
            tính theo thời gian Việt Nam (UTC+7)
          </p>
        </div>
        <button
          type="button"
          data-testid="btn-create-voucher"
          onClick={openCreateModal}
          className="inline-flex items-center gap-1.5 px-4 py-2 bg-[#C62028] hover:bg-[#a91a21] text-white text-sm font-semibold rounded-sm cursor-pointer"
        >
          <FiPlus size={16} /> Tạo mã giảm giá
        </button>
      </div>

      {/* Bộ lọc */}
      <div className="bg-white border border-gray-200 rounded-md p-4 flex flex-wrap items-center gap-3">
        <form
          onSubmit={handleSearchSubmit}
          className="flex items-center gap-2 flex-1 min-w-[220px]"
        >
          <div className="relative flex-1">
            <input
              type="text"
              value={searchInput}
              onChange={(e) => setSearchInput(e.target.value)}
              placeholder="Tìm theo mã hoặc tên chương trình..."
              className="w-full border border-gray-300 rounded-sm pl-3 pr-9 py-2 text-sm outline-none focus:border-gray-500"
            />
            <FiSearch
              size={16}
              className="absolute right-2.5 top-1/2 -translate-y-1/2 text-gray-400"
            />
          </div>
          <button
            type="submit"
            className="px-3.5 py-2 bg-gray-800 hover:bg-black text-white text-sm font-medium rounded-sm cursor-pointer"
          >
            Tìm
          </button>
        </form>

        <select
          aria-label="Lọc trạng thái voucher"
          value={statusFilter}
          onChange={(e) => updateFilter("status", e.target.value)}
          className="border border-gray-300 rounded-sm px-3 py-2 text-sm bg-white outline-none"
        >
          <option value="">Tất cả trạng thái</option>
          <option value="ACTIVE">Đang hoạt động</option>
          <option value="UPCOMING">Sắp diễn ra</option>
          <option value="EXPIRED">Đã hết hạn</option>
          <option value="EXHAUSTED">Đã hết lượt</option>
          <option value="PAUSED">Đã tạm dừng</option>
        </select>

        <select
          aria-label="Lọc loại giảm giá"
          value={typeFilter}
          onChange={(e) => updateFilter("discountType", e.target.value)}
          className="border border-gray-300 rounded-sm px-3 py-2 text-sm bg-white outline-none"
        >
          <option value="">Tất cả loại giảm</option>
          <option value="PERCENTAGE">Theo phần trăm (%)</option>
          <option value="FIXED_AMOUNT">Số tiền cố định (VNĐ)</option>
        </select>

        {(q || statusFilter || typeFilter) && (
          <button
            type="button"
            onClick={clearFilters}
            className="px-3 py-2 text-xs font-semibold bg-gray-100 hover:bg-gray-200 text-gray-700 rounded-sm cursor-pointer"
          >
            Xóa bộ lọc
          </button>
        )}
      </div>

      {/* Bảng danh sách */}
      <div className="bg-white border border-gray-200 rounded-md overflow-hidden">
        {isLoading ? (
          <div className="py-12">
            <Loading height={30} size={36} color="#C62028" thickness={3} />
          </div>
        ) : error ? (
          <div className="p-8 text-center space-y-3">
            <p className="text-sm text-red-600">
              {getApiErrorMessage(error, "Không thể tải danh sách mã giảm giá.")}
            </p>
            <button
              type="button"
              onClick={() => mutate()}
              className="px-4 py-1.5 bg-[#C62028] text-white text-xs font-semibold rounded-sm cursor-pointer"
            >
              Thử lại
            </button>
          </div>
        ) : vouchers.length === 0 ? (
          <div className="p-10 text-center text-sm text-gray-500">
            Không có mã giảm giá nào phù hợp.
          </div>
        ) : (
          <div className="w-full overflow-x-auto">
            <table className="w-full min-w-[920px] border-collapse text-sm">
              <thead>
                <tr className="bg-[#F1F2F4] text-left text-gray-700">
                  <th className="p-3.5">Mã &amp; Chương trình</th>
                  <th className="p-3.5">Mức giảm</th>
                  <th className="p-3.5">Đơn tối thiểu</th>
                  <th className="p-3.5 text-center">Đã dùng / Giới hạn</th>
                  <th className="p-3.5">Hiệu lực</th>
                  <th className="p-3.5 text-center">Trạng thái</th>
                  <th className="p-3.5 text-right">Thao tác</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {vouchers.map((v) => {
                  const st = getVoucherStatusMeta(v.status);
                  return (
                    <tr key={v.id} className="hover:bg-gray-50/70">
                      <td className="p-3.5">
                        <p className="font-mono font-bold text-[#C62028]">
                          {v.code}
                        </p>
                        <p className="text-gray-800 font-medium">{v.name}</p>
                        <p className="text-xs text-gray-500">
                          Tối đa {v.perUserLimit} lượt/khách
                        </p>
                      </td>
                      <td className="p-3.5 whitespace-nowrap">
                        <p className="font-semibold text-gray-900">
                          {formatVoucherDiscount(v)}
                        </p>
                        <p className="text-xs text-gray-500">
                          {v.discountType === "PERCENTAGE"
                            ? "Phần trăm"
                            : "Số tiền cố định"}
                        </p>
                      </td>
                      <td className="p-3.5 whitespace-nowrap">
                        {formatVnd(v.minOrderAmount)}
                      </td>
                      <td className="p-3.5 text-center whitespace-nowrap">
                        <span className="font-bold text-gray-900">
                          {v.usedCount}
                        </span>{" "}
                        / {v.usageLimit}
                        <p className="text-xs text-gray-500">
                          Còn {v.remainingCount} lượt
                        </p>
                      </td>
                      <td className="p-3.5 text-xs text-gray-600 whitespace-nowrap">
                        <p>Từ: {formatDateTimeVn(v.startAt)}</p>
                        <p>Đến: {formatDateTimeVn(v.endAt)}</p>
                      </td>
                      <td className="p-3.5 text-center whitespace-nowrap">
                        <span
                          className={`inline-block px-2.5 py-0.5 text-xs font-semibold rounded-full border ${st.badgeClass}`}
                        >
                          {st.label}
                        </span>
                      </td>
                      <td className="p-3.5 text-right whitespace-nowrap">
                        <div className="inline-flex items-center gap-2">
                          <button
                            type="button"
                            title="Chi tiết & lịch sử sử dụng"
                            onClick={() => {
                              setDetailVoucher(v);
                              setUsagePage(1);
                            }}
                            className="p-1.5 text-gray-600 hover:text-black border border-gray-200 rounded cursor-pointer"
                          >
                            <FiEye size={15} />
                          </button>
                          <button
                            type="button"
                            title="Chỉnh sửa"
                            onClick={() => openEditModal(v)}
                            className="p-1.5 text-blue-600 hover:text-blue-800 border border-blue-200 rounded cursor-pointer"
                          >
                            <FiEdit2 size={15} />
                          </button>
                          <button
                            type="button"
                            disabled={togglingId === v.id}
                            onClick={() => handleToggleStatus(v)}
                            className={`px-2.5 py-1 text-xs font-semibold rounded border cursor-pointer disabled:opacity-50 ${
                              v.active
                                ? "border-amber-300 text-amber-800 bg-amber-50 hover:bg-amber-100"
                                : "border-emerald-300 text-emerald-800 bg-emerald-50 hover:bg-emerald-100"
                            }`}
                          >
                            {v.active ? "Tạm dừng" : "Bật lại"}
                          </button>
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {totalPages > 1 && (
        <Pagination
          totalPages={totalPages}
          currentPage={page}
          limit={12}
          totalItems={totalItems}
        />
      )}

      {/* Modal tạo / sửa voucher */}
      {formOpen && (
        <div className="fixed inset-0 z-50 bg-black/45 flex items-center justify-center p-4 overflow-y-auto">
          <div className="bg-white rounded-md w-full max-w-2xl shadow-xl my-8 overflow-hidden">
            <div className="px-5 py-4 border-b border-gray-200 flex items-center justify-between">
              <h3 className="text-base font-bold text-gray-900">
                {editingVoucher
                  ? `Chỉnh sửa mã ${editingVoucher.code}`
                  : "Tạo mã giảm giá mới"}
              </h3>
              <button
                type="button"
                onClick={() => setFormOpen(false)}
                className="p-1 text-gray-500 hover:text-black cursor-pointer"
              >
                <FiX size={20} />
              </button>
            </div>

            <form onSubmit={handleSave} className="p-5 space-y-4 text-sm">
              {hasHistory && (
                <div className="p-3 rounded bg-amber-50 border border-amber-200 text-xs text-amber-800">
                  Voucher này đã phát sinh lịch sử sử dụng. Không thể đổi mã,
                  loại giảm giá, mức giảm hoặc giảm giới hạn thấp hơn số lượt đã
                  dùng ({editingVoucher?.usedCount}).
                </div>
              )}

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div className="space-y-1">
                  <label className="font-medium text-gray-700">
                    Mã giảm giá <span className="text-red-500">*</span>
                  </label>
                  <input
                    type="text"
                    required
                    disabled={hasHistory}
                    value={form.code}
                    onChange={(e) =>
                      setForm((prev) => ({
                        ...prev,
                        code: e.target.value.toUpperCase(),
                      }))
                    }
                    placeholder="VD: TUUTRUONG20"
                    className="w-full border border-gray-300 rounded-sm px-3 py-2 font-mono uppercase disabled:bg-gray-100"
                  />
                </div>

                <div className="space-y-1">
                  <label className="font-medium text-gray-700">
                    Tên chương trình <span className="text-red-500">*</span>
                  </label>
                  <input
                    type="text"
                    required
                    value={form.name}
                    onChange={(e) =>
                      setForm((prev) => ({ ...prev, name: e.target.value }))
                    }
                    placeholder="VD: Chào mùa tựu trường"
                    className="w-full border border-gray-300 rounded-sm px-3 py-2"
                  />
                </div>

                <div className="space-y-1">
                  <label className="font-medium text-gray-700">
                    Loại giảm giá <span className="text-red-500">*</span>
                  </label>
                  <select
                    disabled={hasHistory}
                    value={form.discountType}
                    onChange={(e) => {
                      const nextType = e.target.value as VoucherDiscountType;
                      setForm((prev) => ({
                        ...prev,
                        discountType: nextType,
                        maxDiscountAmount:
                          nextType === "PERCENTAGE"
                            ? prev.maxDiscountAmount || 50000
                            : null,
                      }));
                    }}
                    className="w-full border border-gray-300 rounded-sm px-3 py-2 bg-white disabled:bg-gray-100"
                  >
                    <option value="PERCENTAGE">Theo phần trăm (%)</option>
                    <option value="FIXED_AMOUNT">Số tiền cố định (VNĐ)</option>
                  </select>
                </div>

                <div className="space-y-1">
                  <label className="font-medium text-gray-700">
                    {form.discountType === "PERCENTAGE"
                      ? "Phần trăm giảm (1–100%)"
                      : "Số tiền giảm (VNĐ)"}{" "}
                    <span className="text-red-500">*</span>
                  </label>
                  <input
                    type="number"
                    required
                    min={1}
                    max={form.discountType === "PERCENTAGE" ? 100 : undefined}
                    disabled={hasHistory}
                    value={form.discountValue}
                    onChange={(e) =>
                      setForm((prev) => ({
                        ...prev,
                        discountValue: Number(e.target.value),
                      }))
                    }
                    className="w-full border border-gray-300 rounded-sm px-3 py-2 disabled:bg-gray-100"
                  />
                </div>

                <div className="space-y-1">
                  <label className="font-medium text-gray-700">
                    Giá trị đơn tối thiểu (VNĐ)
                  </label>
                  <input
                    type="number"
                    required
                    min={0}
                    value={form.minOrderAmount}
                    onChange={(e) =>
                      setForm((prev) => ({
                        ...prev,
                        minOrderAmount: Number(e.target.value),
                      }))
                    }
                    className="w-full border border-gray-300 rounded-sm px-3 py-2"
                  />
                </div>

                {form.discountType === "PERCENTAGE" && (
                  <div className="space-y-1">
                    <label className="font-medium text-gray-700">
                      Mức giảm tối đa (VNĐ, để trống nếu không giới hạn)
                    </label>
                    <input
                      type="number"
                      min={1}
                      value={form.maxDiscountAmount ?? ""}
                      onChange={(e) =>
                        setForm((prev) => ({
                          ...prev,
                          maxDiscountAmount: e.target.value
                            ? Number(e.target.value)
                            : null,
                        }))
                      }
                      className="w-full border border-gray-300 rounded-sm px-3 py-2"
                    />
                  </div>
                )}

                <div className="space-y-1">
                  <label className="font-medium text-gray-700">
                    Tổng số lượt tối đa <span className="text-red-500">*</span>
                  </label>
                  <input
                    type="number"
                    required
                    min={Math.max(1, editingVoucher?.usedCount ?? 1)}
                    value={form.usageLimit}
                    onChange={(e) =>
                      setForm((prev) => ({
                        ...prev,
                        usageLimit: Number(e.target.value),
                      }))
                    }
                    className="w-full border border-gray-300 rounded-sm px-3 py-2"
                  />
                </div>

                <div className="space-y-1">
                  <label className="font-medium text-gray-700">
                    Giới hạn mỗi khách hàng{" "}
                    <span className="text-red-500">*</span>
                  </label>
                  <input
                    type="number"
                    required
                    min={1}
                    value={form.perUserLimit}
                    onChange={(e) =>
                      setForm((prev) => ({
                        ...prev,
                        perUserLimit: Number(e.target.value),
                      }))
                    }
                    className="w-full border border-gray-300 rounded-sm px-3 py-2"
                  />
                </div>

                <div className="space-y-1">
                  <label className="font-medium text-gray-700">
                    Thời gian bắt đầu <span className="text-red-500">*</span>
                  </label>
                  <input
                    type="datetime-local"
                    required
                    value={form.startAt}
                    onChange={(e) =>
                      setForm((prev) => ({ ...prev, startAt: e.target.value }))
                    }
                    className="w-full border border-gray-300 rounded-sm px-3 py-2"
                  />
                </div>

                <div className="space-y-1">
                  <label className="font-medium text-gray-700">
                    Thời gian kết thúc <span className="text-red-500">*</span>
                  </label>
                  <input
                    type="datetime-local"
                    required
                    value={form.endAt}
                    onChange={(e) =>
                      setForm((prev) => ({ ...prev, endAt: e.target.value }))
                    }
                    className="w-full border border-gray-300 rounded-sm px-3 py-2"
                  />
                </div>

                <div className="sm:col-span-2 space-y-1">
                  <label className="font-medium text-gray-700">Mô tả ngắn</label>
                  <textarea
                    rows={2}
                    value={form.description || ""}
                    onChange={(e) =>
                      setForm((prev) => ({
                        ...prev,
                        description: e.target.value,
                      }))
                    }
                    placeholder="Điều kiện áp dụng ngắn gọn hiển thị cho khách hàng..."
                    className="w-full border border-gray-300 rounded-sm px-3 py-2"
                  />
                </div>

                <label className="sm:col-span-2 inline-flex items-center gap-2 cursor-pointer">
                  <input
                    type="checkbox"
                    checked={form.active}
                    onChange={(e) =>
                      setForm((prev) => ({ ...prev, active: e.target.checked }))
                    }
                    className="accent-[#C62028]"
                  />
                  <span className="font-medium text-gray-700">
                    Bật mã giảm giá (cho phép áp dụng trong thời gian hiệu lực)
                  </span>
                </label>
              </div>

              <div className="pt-3 border-t border-gray-200 flex justify-end gap-2.5">
                <button
                  type="button"
                  onClick={() => setFormOpen(false)}
                  className="px-4 py-2 bg-gray-100 hover:bg-gray-200 text-gray-700 font-medium rounded-sm cursor-pointer"
                >
                  Hủy
                </button>
                <button
                  type="submit"
                  disabled={isSubmitting}
                  className="px-5 py-2 bg-[#C62028] hover:bg-[#a91a21] text-white font-semibold rounded-sm cursor-pointer disabled:opacity-60"
                >
                  {isSubmitting
                    ? "Đang lưu..."
                    : editingVoucher
                    ? "Lưu thay đổi"
                    : "Tạo voucher"}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal chi tiết & lịch sử sử dụng voucher */}
      {detailVoucher && (
        <div className="fixed inset-0 z-50 bg-black/45 flex items-center justify-center p-4 overflow-y-auto">
          <div className="bg-white rounded-md w-full max-w-3xl shadow-xl my-8 overflow-hidden">
            <div className="px-5 py-4 border-b border-gray-200 flex items-center justify-between">
              <div>
                <h3 className="text-base font-bold text-gray-900">
                  Chi tiết &amp; Lịch sử sử dụng:{" "}
                  <span className="font-mono text-[#C62028]">
                    {detailVoucher.code}
                  </span>
                </h3>
                <p className="text-xs text-gray-500">{detailVoucher.name}</p>
              </div>
              <button
                type="button"
                onClick={() => setDetailVoucher(null)}
                className="p-1 text-gray-500 hover:text-black cursor-pointer"
              >
                <FiX size={20} />
              </button>
            </div>

            <div className="p-5 space-y-4 text-sm">
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 bg-gray-50 border border-gray-200 rounded p-3 text-xs">
                <div>
                  <p className="text-gray-500">Mức giảm</p>
                  <p className="font-bold text-gray-900 mt-0.5">
                    {formatVoucherDiscount(detailVoucher)}
                  </p>
                </div>
                <div>
                  <p className="text-gray-500">Đơn tối thiểu</p>
                  <p className="font-bold text-gray-900 mt-0.5">
                    {formatVnd(detailVoucher.minOrderAmount)}
                  </p>
                </div>
                <div>
                  <p className="text-gray-500">Đã dùng / Giới hạn</p>
                  <p className="font-bold text-gray-900 mt-0.5">
                    {detailVoucher.usedCount} / {detailVoucher.usageLimit} (còn{" "}
                    {detailVoucher.remainingCount})
                  </p>
                </div>
                <div>
                  <p className="text-gray-500">Tối đa/khách</p>
                  <p className="font-bold text-gray-900 mt-0.5">
                    {detailVoucher.perUserLimit} lượt
                  </p>
                </div>
              </div>

              <div>
                <h4 className="font-bold text-gray-800 mb-2">
                  Lịch sử sử dụng ({usageData?.total ?? 0})
                </h4>
                {usageLoading ? (
                  <Loading height={20} size={28} color="#C62028" thickness={3} />
                ) : !usageData?.usages?.length ? (
                  <p className="text-xs text-gray-500 py-6 text-center border border-gray-100 rounded">
                    Chưa có đơn hàng nào sử dụng mã giảm giá này.
                  </p>
                ) : (
                  <div className="overflow-x-auto border border-gray-200 rounded">
                    <table className="w-full text-xs border-collapse">
                      <thead>
                        <tr className="bg-gray-50 text-left text-gray-600">
                          <th className="p-2.5">Mã đơn</th>
                          <th className="p-2.5">Khách hàng</th>
                          <th className="p-2.5 text-right">Số tiền giảm</th>
                          <th className="p-2.5 text-center">Trạng thái</th>
                          <th className="p-2.5">Thời gian</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-gray-100">
                        {usageData.usages.map((u) => {
                          const meta = getUsageStatusMeta(u.status);
                          return (
                            <tr key={u.id}>
                              <td className="p-2.5 font-mono font-semibold text-gray-900">
                                #{u.orderCode}
                              </td>
                              <td className="p-2.5">
                                <p className="font-medium text-gray-800">
                                  {u.userFullname}
                                </p>
                                <p className="text-gray-500">{u.userEmail}</p>
                              </td>
                              <td className="p-2.5 text-right font-semibold text-[#C62028]">
                                -{formatVnd(u.discountAmount)}
                              </td>
                              <td className="p-2.5 text-center">
                                <span
                                  className={`inline-block px-2 py-0.5 rounded-full border font-semibold ${meta.badgeClass}`}
                                >
                                  {meta.label}
                                </span>
                              </td>
                              <td className="p-2.5 text-gray-600 whitespace-nowrap">
                                {formatDateTimeVn(u.createdAt)}
                              </td>
                            </tr>
                          );
                        })}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

export default VoucherManager;
