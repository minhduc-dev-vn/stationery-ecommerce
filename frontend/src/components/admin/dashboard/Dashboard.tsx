import StaticCard from "../StaticCard";
import useGetStatistic from "../../../hooks/admin/useGetStatistic";
import { FaRegMoneyBillAlt } from "react-icons/fa";
import { LuPackageCheck } from "react-icons/lu";

function Dashboard() {
  const { totalRevenue, todayRevenue, todaySoldQuantity, totalSoldQuantity } =
    useGetStatistic();

  const stats = [
    {
      title: "Tổng doanh thu",
      number: `${totalRevenue.toLocaleString("vi-VN")}₫`,
      icon1: <FaRegMoneyBillAlt size={25} />,
    },
    {
      title: "Doanh thu hôm nay",
      number: `${todayRevenue.toLocaleString("vi-VN")}₫`,
      icon1: <FaRegMoneyBillAlt size={25} />,
    },
    {
      title: "Tổng số lượng đã bán",
      number: totalSoldQuantity || 0,
      icon1: <LuPackageCheck size={25} />,
    },
    {
      title: "Số lượng bán hôm nay",
      number: todaySoldQuantity || 0,
      icon1: <LuPackageCheck size={25} />,
    },
  ];

  return (
    <div className="py-[1.3rem] px-[1.2rem] bg-[#f1f4f9] min-h-[calc(100vh-65px)] space-y-6">
      <div>
        <h2 className="text-[#74767d]">Dashboard — Thống kê Góc Bút</h2>
        <p className="text-xs text-gray-500 mt-1">
          Dữ liệu doanh thu và sản lượng bán tính từ các đơn hàng giao thành công (trạng thái 3).
        </p>
      </div>

      <StaticCard array={stats} />

      <div className="bg-white border border-gray-200 rounded-md p-5 space-y-1.5">
        <h3 className="text-base font-semibold text-gray-800">
          Bảng sản phẩm văn phòng phẩm bán chạy
        </h3>
        <p className="text-sm text-gray-600">
          Thành phần top bán chạy của bản sách cũ đã được tạm ngưng gọi API{" "}
          <code className="text-xs bg-gray-100 px-1.5 py-0.5 rounded">/api/book/bestseller</code>{" "}
          và sẽ được chuyển đổi sang mô hình sản phẩm văn phòng phẩm tại T06 và T11.
        </p>
      </div>
    </div>
  );
}

export default Dashboard;
