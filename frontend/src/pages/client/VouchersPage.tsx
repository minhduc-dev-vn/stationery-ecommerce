import { useState } from "react";
import toast from "react-hot-toast";
import { FiCheck, FiCopy, FiTag } from "react-icons/fi";
import { Link } from "react-router-dom";
import useSWR from "swr";
import { clientApi, getApiErrorMessage } from "../../api/httpClient";
import Loading from "../../components/Loading";
import BreadCrumb from "../../components/client/BreadCrumb";
import LayoutPage from "../../components/client/layout/LayoutPage";
import type { Voucher } from "../../types/type";
import { formatVnd } from "../../utils/productUtils";
import {
  formatDateTimeVn,
  formatVoucherDiscount,
} from "../../utils/voucherUtils";

const fetchAvailableVouchers = async (): Promise<Voucher[]> => {
  const res = await clientApi.get<{ vouchers: Voucher[] }>(
    "/api/vouchers/available"
  );
  return res.data.vouchers ?? [];
};

function VouchersPage() {
  const {
    data: vouchers = [],
    isLoading,
    error,
    mutate,
  } = useSWR<Voucher[]>("/api/vouchers/available", fetchAvailableVouchers);
  const [copiedCode, setCopiedCode] = useState<string>("");

  const handleCopy = async (code: string) => {
    try {
      await navigator.clipboard.writeText(code);
      setCopiedCode(code);
      toast.success(`Đã sao chép mã ${code}`);
      window.setTimeout(() => {
        setCopiedCode((prev) => (prev === code ? "" : prev));
      }, 2500);
    } catch {
      toast.error("Không thể sao chép tự động. Vui lòng nhập mã thủ công.");
    }
  };

  return (
    <LayoutPage>
      <div className="bg-[#F8F9FB] min-h-[70vh] pb-14">
        <BreadCrumb
          items={[
            { name: "Trang chủ", href: "/" },
            { name: "Ưu đãi dành cho bạn" },
          ]}
        />

        <div className="max-w-[1200px] mx-auto px-[15px] space-y-6">
          <div className="bg-gradient-to-r from-[#C62028] to-[#9b161d] text-white rounded-lg p-6 sm:p-8 flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
            <div className="space-y-1.5 max-w-2xl">
              <p className="text-xs font-semibold uppercase tracking-wider text-red-100">
                Góc Bút — Khuyến mãi đơn hàng
              </p>
              <h1 className="text-2xl sm:text-3xl font-extrabold">
                Ưu đãi dành cho bạn
              </h1>
              <p className="text-sm text-red-50 leading-relaxed">
                Sao chép mã giảm giá đang hoạt động để áp dụng tại bước thanh
                toán. Mỗi đơn hàng áp dụng tối đa 1 mã giảm giá trên giá bán
                thực tế của sản phẩm.
              </p>
            </div>
            <div className="flex flex-wrap gap-2.5 shrink-0">
              <Link
                to="/sale"
                className="px-4 py-2 rounded-sm border border-white/70 text-white text-xs sm:text-sm font-semibold hover:bg-white/10"
              >
                Sản phẩm đang giảm giá
              </Link>
              <Link
                to="/products/all"
                className="px-4 py-2 rounded-sm bg-white text-[#C62028] text-xs sm:text-sm font-bold hover:bg-red-50"
              >
                Mua sắm ngay
              </Link>
            </div>
          </div>

          {isLoading ? (
            <div className="bg-white border border-gray-200 rounded-md py-12">
              <Loading height={30} size={36} color="#C62028" thickness={3} />
            </div>
          ) : error ? (
            <div className="bg-white border border-red-200 rounded-md p-8 text-center space-y-3">
              <p className="text-sm text-red-600">
                {getApiErrorMessage(error, "Không thể tải danh sách mã giảm giá.")}
              </p>
              <button
                type="button"
                onClick={() => mutate()}
                className="px-4 py-2 bg-[#C62028] text-white text-sm font-semibold rounded-sm cursor-pointer"
              >
                Thử lại
              </button>
            </div>
          ) : vouchers.length === 0 ? (
            <div className="bg-white border border-gray-200 rounded-md p-10 text-center space-y-3">
              <FiTag size={36} className="mx-auto text-gray-300" />
              <h2 className="text-base font-bold text-gray-800">
                Hiện chưa có mã giảm giá nào đang hoạt động
              </h2>
              <p className="text-sm text-gray-500">
                Bạn vẫn có thể xem các sản phẩm văn phòng phẩm đang giảm giá
                trực tiếp tại Góc Bút.
              </p>
              <Link
                to="/sale"
                className="inline-block px-5 py-2 bg-[#C62028] text-white text-sm font-semibold rounded-sm"
              >
                Xem sản phẩm khuyến mãi
              </Link>
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
              {vouchers.map((voucher) => {
                const isCopied = copiedCode === voucher.code;
                const userUsed = voucher.userUsedCount ?? 0;
                const userExhausted = userUsed >= voucher.perUserLimit;

                return (
                  <div
                    key={voucher.id}
                    data-testid={`voucher-card-${voucher.code}`}
                    className="bg-white border border-gray-200 rounded-md overflow-hidden flex flex-col justify-between shadow-2xs hover:border-[#C62028] transition-colors"
                  >
                    <div className="p-5 space-y-3">
                      <div className="flex items-start justify-between gap-2">
                        <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded bg-red-50 border border-red-200 text-[#C62028] font-mono text-sm font-extrabold tracking-wide">
                          <FiTag size={14} />
                          {voucher.code}
                        </span>
                        <span className="text-xs font-medium text-gray-500 whitespace-nowrap">
                          Còn {voucher.remainingCount} lượt
                        </span>
                      </div>

                      <div>
                        <h2 className="text-base font-bold text-gray-900">
                          {voucher.name}
                        </h2>
                        <p className="text-lg font-extrabold text-[#C62028] mt-0.5">
                          {formatVoucherDiscount(voucher)}
                        </p>
                      </div>

                      {voucher.description && (
                        <p className="text-xs text-gray-600 leading-relaxed">
                          {voucher.description}
                        </p>
                      )}

                      <div className="pt-2 border-t border-gray-100 text-xs text-gray-600 space-y-1">
                        <p>
                          <span className="text-gray-500">Đơn tối thiểu:</span>{" "}
                          <strong className="text-gray-800">
                            {formatVnd(voucher.minOrderAmount)}
                          </strong>
                        </p>
                        {voucher.discountType === "PERCENTAGE" &&
                          voucher.maxDiscountAmount && (
                            <p>
                              <span className="text-gray-500">Giảm tối đa:</span>{" "}
                              <strong className="text-gray-800">
                                {formatVnd(voucher.maxDiscountAmount)}
                              </strong>
                            </p>
                          )}
                        <p>
                          <span className="text-gray-500">Giới hạn:</span>{" "}
                          {voucher.perUserLimit} lượt / khách hàng
                        </p>
                        <p>
                          <span className="text-gray-500">Hạn sử dụng:</span>{" "}
                          {formatDateTimeVn(voucher.endAt)}
                        </p>
                        {userExhausted && (
                          <p className="text-amber-700 font-medium">
                            Tài khoản của bạn đã sử dụng hết lượt mã này.
                          </p>
                        )}
                      </div>
                    </div>

                    <div className="px-5 py-3.5 bg-gray-50 border-t border-gray-100 flex items-center gap-2.5">
                      <button
                        type="button"
                        onClick={() => handleCopy(voucher.code)}
                        className="flex-1 inline-flex items-center justify-center gap-1.5 px-3 py-2 text-xs font-semibold rounded-sm border border-[#C62028] text-[#C62028] bg-white hover:bg-red-50 cursor-pointer transition-colors"
                      >
                        {isCopied ? <FiCheck size={14} /> : <FiCopy size={14} />}
                        {isCopied ? "Đã sao chép" : "Sao chép mã"}
                      </button>
                      <Link
                        to="/products/all"
                        className="flex-1 text-center px-3 py-2 text-xs font-semibold rounded-sm bg-[#C62028] hover:bg-[#a91a21] text-white transition-colors"
                      >
                        Mua sắm ngay
                      </Link>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>
    </LayoutPage>
  );
}

export default VouchersPage;
