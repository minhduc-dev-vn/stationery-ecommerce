import { useEffect } from "react";
import toast from "react-hot-toast";
import { useNavigate, useParams } from "react-router-dom";
import useGetOrder from "../../../../hooks/client/useGetOrder";
import useGetCurrentUser from "../../../../hooks/useGetCurrentUser";
import BreadCrumb from "../../BreadCrumb";
import SideBarMenu from "../../SideMenuBar";
import OrderInfo from "./OrderInfo";

function OrderDetail() {
  const navigate = useNavigate();
  const { code } = useParams();
  const { user } = useGetCurrentUser("client");
  const { order, isLoading, error, mutate } = useGetOrder(
    user?.id || "",
    code || ""
  );

  const items = [
    { name: "Trang chủ", href: "/" },
    { name: "Đơn hàng", href: "/order" },
    { name: `Mã đơn ${code}` },
  ];

  useEffect(() => {
    if (isLoading || !user?.id) return;
    if (error || !order) {
      toast.error("Không tìm thấy đơn hàng");
      navigate("/order");
    }
  }, [isLoading, user?.id, error, order, navigate]);

  return (
    <>
      <BreadCrumb items={items} />

      <section className="mb-[40px] px-[15px]">
        <div className="w-full max-w-[1200px] mx-auto">
          <div className="flex justify-center flex-wrap gap-5 items-start">
            <SideBarMenu />
            <OrderInfo
              order={order}
              isLoading={isLoading}
              onMutate={() => mutate()}
            />
          </div>
        </div>
      </section>
    </>
  );
}

export default OrderDetail;
