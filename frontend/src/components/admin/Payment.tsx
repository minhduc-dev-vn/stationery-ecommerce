import { useLocation, useNavigate, useSearchParams } from "react-router-dom";
import useGetPayments from "../../hooks/admin/useGetPayments";
import { formatVnd } from "../../utils/productUtils";
import Image from "../Image";
import Loading from "../Loading";
import FilterDropDownMenu from "./FilterDropDownMenu";
import InputSearch from "./InputSearch";
import Pagination from "./Pagination";

function Payment() {
  const navigate = useNavigate();
  const location = useLocation();
  const [searchParams] = useSearchParams();
  const {
    payments,
    isLoading,
    error,
    mutate,
    totalItems,
    totalPages,
    currentPage,
    limit,
  } = useGetPayments();

  const statusOptions = [
    { name: "Tất cả", value: null },
    { name: "Thành công", value: 1 },
    { name: "Hoàn tiền", value: 0 },
  ];

  const hasActiveFilter = Boolean(
    searchParams.get("q") || searchParams.get("status")
  );

  return (
    <>
      <div className="py-[1.3rem] px-[1.2rem] bg-[#f1f4f9]">
        <div className="flex justify-between items-center flex-wrap gap-2">
          <div>
            <h2 className="text-xl font-bold text-[#4a4d55]">
              Giao dịch thanh toán ({totalItems})
            </h2>
            <p className="text-xs text-gray-500 mt-0.5">
              Theo dõi giao dịch thanh toán và hoàn tiền điện tử (MoMo) theo mã
              đơn hàng.
            </p>
          </div>
        </div>
      </div>

      <div className="bg-white w-full border-t border-gray-200">
        <div className="p-[1.2rem] flex flex-wrap items-center gap-3">
          <InputSearch placeholder="Tìm theo mã đơn hàng..." />
          {hasActiveFilter && (
            <button
              type="button"
              onClick={() => navigate(location.pathname)}
              className="px-3.5 py-1.5 text-sm font-medium rounded border border-gray-300 text-gray-700 hover:bg-gray-100 transition-colors cursor-pointer"
            >
              Xóa bộ lọc
            </button>
          )}
        </div>

        <div className="w-full overflow-x-auto">
          <table className="w-full min-w-[760px] border-collapse text-[0.9rem]">
            <thead>
              <tr className="bg-[#E9EDF2] text-left">
                <th className="p-[1rem]">Mã đơn</th>
                <th className="p-[1rem]">Mã giao dịch</th>
                <th className="p-[1rem]">Cổng thanh toán</th>
                <th className="p-[1rem]">Số tiền</th>
                <th className="p-[1rem] relative">
                  <FilterDropDownMenu
                    title="Tình trạng"
                    array={statusOptions}
                    paramName="status"
                  />
                </th>
                <th className="p-[1rem]">Ngày tạo</th>
              </tr>
            </thead>
            <tbody>
              {isLoading ? (
                <tr>
                  <td colSpan={6} className="w-full">
                    <Loading
                      height={50}
                      size={42}
                      color="#C62028"
                      thickness={3}
                    />
                  </td>
                </tr>
              ) : error ? (
                <tr>
                  <td colSpan={6} className="p-10 text-center">
                    <p className="text-sm text-red-600 mb-3">
                      Không thể tải danh sách giao dịch thanh toán.
                    </p>
                    <button
                      type="button"
                      onClick={() => mutate()}
                      className="px-4 py-1.5 text-sm font-semibold rounded bg-[#C62028] text-white hover:bg-[#a91b22] cursor-pointer"
                    >
                      Thử lại
                    </button>
                  </td>
                </tr>
              ) : payments.length > 0 ? (
                payments.map((payment) => (
                  <tr
                    key={payment.id}
                    className="hover:bg-[#f2f3f8] border-b border-gray-100"
                  >
                    <td className="p-[1rem] font-semibold whitespace-nowrap">
                      {payment.orderCode}
                    </td>
                    <td className="p-[1rem] font-mono text-xs">
                      {payment.transactionId}
                    </td>
                    <td className="p-[1rem] uppercase font-medium">
                      {payment.paymethod}
                    </td>
                    <td className="p-[1rem] font-semibold text-[#C62028] whitespace-nowrap">
                      {formatVnd(payment.amount)}
                    </td>
                    <td className="p-[1rem]">
                      {payment.status === 1 ? (
                        <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold bg-emerald-50 text-emerald-700 border border-emerald-200">
                          Thành công
                        </span>
                      ) : payment.status === 0 ? (
                        <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold bg-amber-50 text-amber-800 border border-amber-200">
                          Hoàn tiền
                        </span>
                      ) : (
                        "—"
                      )}
                    </td>
                    <td className="p-[1rem] text-gray-600 whitespace-nowrap">
                      {new Date(payment.createdAt).toLocaleString("vi-VN", {
                        year: "numeric",
                        month: "2-digit",
                        day: "2-digit",
                        hour: "2-digit",
                        minute: "2-digit",
                      })}
                    </td>
                  </tr>
                ))
              ) : (
                <tr>
                  <td colSpan={6} className="w-full py-16">
                    <div className="flex flex-col justify-center items-center gap-2 text-gray-500">
                      <Image
                        source="/assets/notfound1.png"
                        alt=""
                        className="w-[100px]"
                        loading="lazy"
                      />
                      <p className="text-sm">
                        Chưa có giao dịch thanh toán nào.
                      </p>
                    </div>
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      <Pagination
        totalPages={totalPages}
        currentPage={currentPage}
        limit={limit}
        totalItems={totalItems}
      />
    </>
  );
}

export default Payment;
