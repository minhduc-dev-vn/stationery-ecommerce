import { FaRegMoneyBillAlt } from "react-icons/fa";
import { LuPackageCheck } from "react-icons/lu";
import useGetStatistic from "../../../hooks/admin/useGetStatistic";
import { formatVnd } from "../../../utils/productUtils";
import StaticCard from "../StaticCard";
import BestsellerProduct from "./BestsellerProduct";

function Dashboard() {
  const { totalRevenue, todayRevenue, todaySoldQuantity, totalSoldQuantity } =
    useGetStatistic();

  const stats = [
    {
      title: "Tổng doanh thu",
      number: formatVnd(totalRevenue),
      icon1: <FaRegMoneyBillAlt size={25} />,
    },
    {
      title: "Doanh thu hôm nay",
      number: formatVnd(todayRevenue),
      icon1: <FaRegMoneyBillAlt size={25} />,
    },
    {
      title: "Tổng đơn vị đã bán",
      number: `${(totalSoldQuantity || 0).toLocaleString("vi-VN")} đv`,
      icon1: <LuPackageCheck size={25} />,
    },
    {
      title: "Đơn vị bán hôm nay",
      number: `${(todaySoldQuantity || 0).toLocaleString("vi-VN")} đv`,
      icon1: <LuPackageCheck size={25} />,
    },
  ];

  return (
    <div className="py-[1.3rem] px-[1.2rem] bg-[#f1f4f9] min-h-[calc(100vh-65px)] space-y-6">
      <div>
        <h2 className="text-xl font-bold text-[#4a4d55]">
          Dashboard — Thống kê Góc Bút
        </h2>
        <p className="text-xs text-gray-500 mt-1">
          Doanh thu và sản lượng bán được tổng hợp từ các đơn hàng giao thành
          công (trạng thái 3); đơn vị bán tính theo từng mã sản phẩm (cây,
          quyển, ram, hộp...).
        </p>
      </div>

      <StaticCard array={stats} />

      <BestsellerProduct />
    </div>
  );
}

export default Dashboard;
