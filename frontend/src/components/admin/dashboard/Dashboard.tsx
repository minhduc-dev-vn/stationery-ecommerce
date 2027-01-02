import { FaRegMoneyBillAlt } from "react-icons/fa";
import { LuClock, LuPackageCheck } from "react-icons/lu";
import { RiTruckLine } from "react-icons/ri";
import { TbCancel, TbPackageImport } from "react-icons/tb";
import { Link } from "react-router-dom";
import useSWR from "swr";
import { adminFetcher } from "../../../api/httpClient";
import useGetStatistic from "../../../hooks/admin/useGetStatistic";
import { formatVnd } from "../../../utils/productUtils";
import Loading from "../../Loading";
import StaticCard from "../StaticCard";
import BestsellerProduct from "./BestsellerProduct";

interface OrderStatusSummaryResponse {
  totalByStatus?: Record<string, number>;
}

function Dashboard() {
  const {
    totalRevenue,
    todayRevenue,
    todaySoldQuantity,
    totalSoldQuantity,
    isLoading: isLoadingStats,
    error: statsError,
    mutate: mutateStats,
  } = useGetStatistic();

  const {
    data: orderSummary,
    isLoading: isLoadingOrderSummary,
    error: orderSummaryError,
    mutate: mutateOrderSummary,
  } = useSWR<OrderStatusSummaryResponse>(
    "/api/order?page=1&limit=1",
    adminFetcher,
    {
      shouldRetryOnError: false,
      revalidateOnFocus: false,
    }
  );

  const totalByStatus = orderSummary?.totalByStatus;

  const stats = [
    {
      title: "Tổng doanh thu",
      number: formatVnd(totalRevenue),
      subtitle: "Tất cả đơn giao thành công (trạng thái 3)",
      icon1: <FaRegMoneyBillAlt size={24} />,
    },
    {
      title: "Doanh thu hôm nay",
      number: formatVnd(todayRevenue),
      subtitle: "Đơn giao thành công tạo trong ngày (UTC+7)",
      icon1: <FaRegMoneyBillAlt size={24} />,
    },
    {
      title: "Tổng đơn vị đã bán",
      number: `${(totalSoldQuantity || 0).toLocaleString("vi-VN")} đv`,
      subtitle: "Cộng dồn số lượng từ đơn giao thành công",
      icon1: <LuPackageCheck size={24} />,
    },
    {
      title: "Đơn vị bán hôm nay",
      number: `${(todaySoldQuantity || 0).toLocaleString("vi-VN")} đv`,
      subtitle: "Đơn giao thành công tạo trong ngày (UTC+7)",
      icon1: <LuPackageCheck size={24} />,
    },
  ];

  const orderStatusCards = [
    {
      label: "Chờ xác nhận",
      count: totalByStatus?.["0"] ?? 0,
      to: "/admin/orders?status=0",
      icon: <LuClock size={20} className="text-amber-600" />,
    },
    {
      label: "Giao thành công",
      count: totalByStatus?.["3"] ?? 0,
      to: "/admin/orders?status=3",
      icon: <RiTruckLine size={20} className="text-emerald-600" />,
    },
    {
      label: "Đã hủy",
      count: totalByStatus?.["4"] ?? 0,
      to: "/admin/orders?status=4",
      icon: <TbCancel size={20} className="text-rose-600" />,
    },
    {
      label: "Trả hàng",
      count: totalByStatus?.["5"] ?? 0,
      to: "/admin/orders?status=5",
      icon: <TbPackageImport size={20} className="text-slate-600" />,
    },
  ];

  return (
    <div className="py-[1.3rem] px-[1.2rem] bg-[#f1f4f9] min-h-[calc(100vh-65px)] space-y-6">
      <div>
        <h2 className="text-xl font-bold text-[#4a4d55]">
          Dashboard — Thống kê Góc Bút
        </h2>
        <p className="text-xs text-gray-500 mt-1">
          Doanh thu và sản lượng chỉ tính các đơn giao thành công (trạng thái
          3), không tính đơn chờ thanh toán, đã hủy hoặc trả hàng. Thống kê hôm
          nay lọc theo ngày Việt Nam (UTC+7) dựa trên ngày tạo đơn
          (created_at).
        </p>
      </div>

      {isLoadingStats ? (
        <div className="bg-white border border-gray-200 rounded-md py-8">
          <Loading height={12} size={32} color="#C62028" thickness={3} />
        </div>
      ) : statsError ? (
        <div className="bg-white border border-red-200 rounded-md p-6 text-center">
          <p className="text-sm text-red-600 mb-3">
            Không thể tải số liệu thống kê doanh thu.
          </p>
          <button
            type="button"
            onClick={() => mutateStats()}
            className="px-4 py-1.5 text-sm font-semibold rounded bg-[#C62028] text-white hover:bg-[#a91b22] cursor-pointer"
          >
            Thử lại
          </button>
        </div>
      ) : (
        <StaticCard array={stats} />
      )}

      <div className="bg-white border border-gray-200 rounded-md p-4">
        <div className="flex items-center justify-between gap-2 mb-3">
          <h3 className="text-sm font-bold text-[#4a4d55]">
            Thống kê trạng thái đơn hàng
          </h3>
          <Link
            to="/admin/orders"
            className="text-xs font-semibold text-[#C62028] hover:underline"
          >
            Xem tất cả đơn hàng →
          </Link>
        </div>
        {isLoadingOrderSummary ? (
          <div className="py-6">
            <Loading height={10} size={28} color="#C62028" thickness={3} />
          </div>
        ) : orderSummaryError || !totalByStatus ? (
          <div className="border border-red-200 bg-red-50/40 rounded-md p-4 text-center">
            <p className="text-sm text-red-600 mb-2.5">
              Không thể tải thống kê trạng thái đơn hàng.
            </p>
            <button
              type="button"
              onClick={() => mutateOrderSummary()}
              className="px-3.5 py-1.5 text-xs font-semibold rounded bg-[#C62028] text-white hover:bg-[#a91b22] cursor-pointer"
            >
              Thử lại
            </button>
          </div>
        ) : (
          <div className="grid grid-cols-2 lg:grid-cols-4 gap-3">
            {orderStatusCards.map((card) => (
              <Link
                key={card.label}
                to={card.to}
                className="flex items-center justify-between rounded-md border border-gray-200 px-3.5 py-3 hover:border-gray-300 hover:bg-gray-50 transition-colors"
              >
                <div>
                  <p className="text-xs text-gray-500">{card.label}</p>
                  <p className="text-lg font-bold text-gray-900 mt-0.5">
                    {card.count.toLocaleString("vi-VN")}
                  </p>
                </div>
                {card.icon}
              </Link>
            ))}
          </div>
        )}
      </div>

      <BestsellerProduct />
    </div>
  );
}

export default Dashboard;
