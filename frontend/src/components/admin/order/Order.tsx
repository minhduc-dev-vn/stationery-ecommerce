import { useEffect, useState } from "react";
import toast from "react-hot-toast";
import { LiaExternalLinkAltSolid } from "react-icons/lia";
import { LuClock } from "react-icons/lu";
import { RiTruckLine } from "react-icons/ri";
import { TbCancel, TbPackageImport } from "react-icons/tb";
import {
  Link,
  useLocation,
  useNavigate,
  useSearchParams,
} from "react-router-dom";
import useGetOrders from "../../../hooks/admin/useGetOrders";
import useUpdateStatusOrder from "../../../hooks/admin/useUpdateStatusOrder";
import { formatVnd } from "../../../utils/productUtils";
import Image from "../../Image";
import Loading from "../../Loading";
import FilterDropDownMenu from "../FilterDropDownMenu";
import InputSearch from "../InputSearch";
import Pagination from "../Pagination";
import StaticCard from "../StaticCard";

const STATUS_OPTIONS = [
  { name: "Tất cả", value: null },
  { name: "Chờ thanh toán", value: -1 },
  { name: "Chờ xác nhận", value: 0 },
  { name: "Xác nhận", value: 1 },
  { name: "Đang giao", value: 2 },
  { name: "Giao thành công", value: 3 },
  { name: "Đã hủy", value: 4 },
  { name: "Trả hàng", value: 5 },
];

function Order() {
  const navigate = useNavigate();
  const location = useLocation();
  const [searchParams] = useSearchParams();
  const {
    orders,
    totalByStatus,
    mutate,
    isLoading,
    error,
    totalItems,
    totalPages,
    limit,
    currentPage,
  } = useGetOrders();
  const { updateStatusOrder, isLoading: isLoadingUpdate } =
    useUpdateStatusOrder();

  const [startDate, setStartDate] = useState(searchParams.get("start") || "");
  const [endDate, setEndDate] = useState(searchParams.get("end") || "");

  useEffect(() => {
    setStartDate(searchParams.get("start") || "");
    setEndDate(searchParams.get("end") || "");
  }, [searchParams]);

  const currentStatusParam = searchParams.get("status") ?? "";
  const hasActiveFilter = Boolean(
    searchParams.get("q") ||
      searchParams.get("status") ||
      searchParams.get("start") ||
      searchParams.get("end")
  );

  const handleUpdateStatus = async (id: string, status: number) => {
    if (!id || Number.isNaN(status)) {
      return;
    }
    try {
      await updateStatusOrder(id, status);
      mutate();
    } catch {
      mutate();
    }
  };

  const summaryCards = [
    {
      title: "Chờ xác nhận",
      number: totalByStatus?.["0"] || 0,
      icon1: <LuClock size={25} />,
    },
    {
      title: "Giao thành công",
      number: totalByStatus?.["3"] || 0,
      icon1: <RiTruckLine size={25} />,
    },
    {
      title: "Đã hủy",
      number: totalByStatus?.["4"] || 0,
      icon1: <TbCancel size={25} />,
    },
    {
      title: "Trả hàng",
      number: totalByStatus?.["5"] || 0,
      icon1: <TbPackageImport size={25} />,
    },
  ];

  const handleDateFilterSubmit = (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    if (startDate && endDate && startDate > endDate) {
      toast.error("Ngày bắt đầu không được lớn hơn ngày kết thúc");
      return;
    }

    const params = new URLSearchParams(searchParams.toString());
    if (startDate) params.set("start", startDate);
    else params.delete("start");

    if (endDate) params.set("end", endDate);
    else params.delete("end");

    params.set("page", "1");
    navigate(`${location.pathname}?${params.toString()}`);
  };

  const handleStatusFilterChange = (value: string) => {
    const params = new URLSearchParams(searchParams.toString());
    if (value !== "") params.set("status", value);
    else params.delete("status");
    params.set("page", "1");
    navigate(`${location.pathname}?${params.toString()}`);
  };

  const handleClearFilters = () => {
    setStartDate("");
    setEndDate("");
    navigate(location.pathname);
  };

  return (
    <>
      <div className="py-[1.3rem] px-[1.2rem] bg-[#f1f4f9] space-y-5">
        <div>
          <h2 className="text-xl font-bold text-[#4a4d55]">
            Quản lý đơn hàng ({totalItems})
          </h2>
          <p className="text-xs text-gray-500 mt-0.5">
            Tìm theo mã đơn hàng, họ tên hoặc số điện thoại người nhận; kết hợp
            lọc trạng thái và khoảng ngày tạo đơn.
          </p>
        </div>

        <StaticCard array={summaryCards} />

        <form
          onSubmit={handleDateFilterSubmit}
          className="bg-white border border-gray-200 rounded-md p-3.5 flex flex-wrap items-end gap-3"
        >
          <div className="flex flex-col gap-1">
            <label
              htmlFor="order-filter-start"
              className="text-xs font-medium text-gray-600"
            >
              Từ ngày
            </label>
            <input
              id="order-filter-start"
              name="start"
              type="date"
              value={startDate}
              max={endDate || undefined}
              onChange={(e) => setStartDate(e.target.value)}
              className="bg-gray-50 border border-gray-300 rounded text-sm px-2.5 py-1.5 outline-none focus:border-gray-500"
            />
          </div>

          <div className="flex flex-col gap-1">
            <label
              htmlFor="order-filter-end"
              className="text-xs font-medium text-gray-600"
            >
              Đến ngày
            </label>
            <input
              id="order-filter-end"
              name="end"
              type="date"
              value={endDate}
              min={startDate || undefined}
              onChange={(e) => setEndDate(e.target.value)}
              className="bg-gray-50 border border-gray-300 rounded text-sm px-2.5 py-1.5 outline-none focus:border-gray-500"
            />
          </div>

          <div className="flex flex-col gap-1">
            <label
              htmlFor="order-filter-status"
              className="text-xs font-medium text-gray-600"
            >
              Trạng thái
            </label>
            <select
              id="order-filter-status"
              value={currentStatusParam}
              onChange={(e) => handleStatusFilterChange(e.target.value)}
              className="bg-gray-50 border border-gray-300 rounded text-sm px-2.5 py-1.5 outline-none focus:border-gray-500"
            >
              {STATUS_OPTIONS.map((opt) => (
                <option
                  key={opt.name}
                  value={opt.value === null ? "" : String(opt.value)}
                >
                  {opt.name}
                </option>
              ))}
            </select>
          </div>

          <button
            type="submit"
            className="px-4 py-1.5 text-sm font-semibold rounded bg-[#C62028] text-white hover:bg-[#a91b22] transition-colors cursor-pointer"
          >
            Lọc đơn hàng
          </button>

          {hasActiveFilter && (
            <button
              type="button"
              onClick={handleClearFilters}
              className="px-3.5 py-1.5 text-sm font-medium rounded border border-gray-300 text-gray-700 hover:bg-gray-100 transition-colors cursor-pointer"
            >
              Xóa bộ lọc
            </button>
          )}
        </form>
      </div>

      <div className="bg-white w-full border-t border-gray-200">
        <div className="p-[1.2rem] flex flex-wrap items-center justify-between gap-3">
          <InputSearch placeholder="Tìm theo mã đơn, họ tên hoặc SĐT người nhận..." />
        </div>

        <div className="w-full overflow-x-auto">
          <table className="w-full min-w-[900px] border-collapse text-[0.9rem]">
            <thead>
              <tr className="bg-[#E9EDF2] text-left">
                <th className="p-[1rem]">Mã đơn</th>
                <th className="p-[1rem]">Người nhận</th>
                <th className="p-[1rem]">Tài khoản</th>
                <th className="p-[1rem]">Thanh toán</th>
                <th className="p-[1rem]">Tổng tiền</th>
                <th className="p-[1rem]">Ngày tạo</th>
                <th className="p-[1rem] relative">
                  <FilterDropDownMenu
                    title="Tình trạng"
                    array={STATUS_OPTIONS}
                    paramName="status"
                  />
                </th>
                <th className="p-[1rem] text-center">Thao tác</th>
              </tr>
            </thead>
            <tbody>
              {isLoading ? (
                <tr>
                  <td colSpan={8} className="w-full">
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
                  <td colSpan={8} className="p-10 text-center">
                    <p className="text-sm text-red-600 mb-3">
                      Không thể tải danh sách đơn hàng. Vui lòng kiểm tra bộ lọc
                      hoặc thử lại.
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
              ) : orders.length > 0 ? (
                orders.map((order) => (
                  <tr
                    key={order.id}
                    className="hover:bg-[#f2f3f8] border-b border-gray-100"
                  >
                    <td className="p-[1rem] font-semibold whitespace-nowrap">
                      {order.orderCode}
                    </td>
                    <td className="p-[1rem]">
                      <p className="font-medium text-gray-900">
                        {order.fullname}
                      </p>
                      <p className="text-xs text-gray-500">{order.phone}</p>
                    </td>
                    <td className="p-[1rem] text-gray-600">
                      {order.accountEmail}
                    </td>
                    <td className="p-[1rem] uppercase font-medium">
                      {order.paymethod}
                    </td>
                    <td className="p-[1rem] font-semibold text-[#C62028] whitespace-nowrap">
                      {formatVnd(order.total)}
                    </td>
                    <td className="p-[1rem] whitespace-nowrap text-gray-600">
                      {new Date(order.createdAt).toLocaleString("vi-VN", {
                        year: "numeric",
                        month: "2-digit",
                        day: "2-digit",
                        hour: "2-digit",
                        minute: "2-digit",
                      })}
                    </td>

                    <td className="p-[1rem]">
                      <select
                        name="status"
                        aria-label={`Trạng thái đơn ${order.orderCode}`}
                        disabled={isLoadingUpdate}
                        onChange={(e) =>
                          handleUpdateStatus(
                            order.id,
                            parseInt(e.target.value, 10)
                          )
                        }
                        value={order.status}
                        className="border border-gray-300 rounded px-2.5 py-1.5 text-[0.88rem] bg-white outline-none focus:border-gray-500"
                      >
                        {order.status === -1 && (
                          <>
                            <option value="-1">Chờ thanh toán</option>
                            <option value="4">Đã hủy</option>
                          </>
                        )}
                        {order.status === 0 && (
                          <>
                            <option value="0">Chờ xác nhận</option>
                            <option value="1">Xác nhận</option>
                            <option value="4">Đã hủy</option>
                          </>
                        )}
                        {order.status === 1 && (
                          <>
                            <option value="1">Xác nhận</option>
                            <option value="2">Đang giao</option>
                            <option value="4">Đã hủy</option>
                          </>
                        )}
                        {order.status === 2 && (
                          <>
                            <option value="2">Đang giao</option>
                            <option value="3">Giao thành công</option>
                            <option value="4">Đã hủy</option>
                          </>
                        )}
                        {order.status === 3 && (
                          <>
                            <option value="3">Giao thành công</option>
                            <option value="5">Trả hàng</option>
                          </>
                        )}
                        {order.status === 4 && (
                          <option value="4">Đã hủy</option>
                        )}
                        {order.status === 5 && (
                          <option value="5">Trả hàng</option>
                        )}
                      </select>
                    </td>
                    <td className="p-[1rem] text-center">
                      <Link
                        to={`/admin/order/${order.id}`}
                        aria-label={`Xem chi tiết đơn ${order.orderCode}`}
                        className="inline-flex items-center justify-center p-1.5 rounded hover:bg-blue-50 text-[#076ffe]"
                      >
                        <LiaExternalLinkAltSolid size={22} />
                      </Link>
                    </td>
                  </tr>
                ))
              ) : (
                <tr>
                  <td colSpan={8} className="w-full py-16">
                    <div className="flex flex-col justify-center items-center gap-2 text-gray-500">
                      <Image
                        source={"/assets/notfound1.png"}
                        alt={""}
                        className={"w-[110px]"}
                        loading="lazy"
                      />
                      <p className="text-sm">
                        Không tìm thấy đơn hàng nào phù hợp.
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

export default Order;
