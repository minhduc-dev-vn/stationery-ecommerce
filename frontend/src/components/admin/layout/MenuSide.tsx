import { type ReactNode } from "react";
import { Link, useLocation } from "react-router-dom";
import { AiOutlineCreditCard } from "react-icons/ai";
import { FaRegAddressCard } from "react-icons/fa";
import { FaRegCircleUser } from "react-icons/fa6";
import {
  LuBoxes,
  LuChartNoAxesCombined,
  LuPackage,
  LuTag,
  LuTicket,
} from "react-icons/lu";
import { RiShoppingBag4Line } from "react-icons/ri";
import { TbCategoryPlus } from "react-icons/tb";
import Overplay from "../Overplay";
import useGetCurrentUser from "../../../hooks/useGetCurrentUser";
import {
  getRoleLabel,
  USER_ROLE,
  type UserRoleCode,
} from "../../../utils/auth";

type Props = {
  menuOpen: boolean;
  onToggleMenu: () => void;
};

interface MenuItem {
  icon: ReactNode;
  label: string;
  path: string;
  allowedRoles: readonly UserRoleCode[];
}

interface MenuGroup {
  title: string;
  items: MenuItem[];
}

const ADMIN_MENU_GROUPS: MenuGroup[] = [
  {
    title: "Tổng quan",
    items: [
      {
        icon: <LuChartNoAxesCombined size={20} />,
        label: "Dashboard & Thống kê",
        path: "/admin/dashboard",
        allowedRoles: [USER_ROLE.ADMIN],
      },
    ],
  },
  {
    title: "Sản phẩm & Kho",
    items: [
      {
        icon: <LuPackage size={20} />,
        label: "Danh sách sản phẩm",
        path: "/admin/products",
        allowedRoles: [
          USER_ROLE.ADMIN,
          USER_ROLE.SALES_STAFF,
          USER_ROLE.WAREHOUSE_STAFF,
        ],
      },
      {
        icon: <LuBoxes size={20} />,
        label: "Quản lý tồn kho",
        path: "/admin/inventory",
        allowedRoles: [USER_ROLE.ADMIN, USER_ROLE.WAREHOUSE_STAFF],
      },
      {
        icon: <TbCategoryPlus size={20} />,
        label: "Danh mục",
        path: "/admin/categories",
        allowedRoles: [USER_ROLE.ADMIN],
      },
      {
        icon: <LuTag size={20} />,
        label: "Thương hiệu",
        path: "/admin/brands",
        allowedRoles: [USER_ROLE.ADMIN],
      },
    ],
  },
  {
    title: "Đơn hàng & Thanh toán",
    items: [
      {
        icon: <RiShoppingBag4Line size={20} />,
        label: "Quản lý đơn hàng",
        path: "/admin/orders",
        allowedRoles: [USER_ROLE.ADMIN, USER_ROLE.SALES_STAFF],
      },
      {
        icon: <AiOutlineCreditCard size={20} />,
        label: "Giao dịch thanh toán",
        path: "/admin/payments",
        allowedRoles: [USER_ROLE.ADMIN, USER_ROLE.SALES_STAFF],
      },
      {
        icon: <LuTicket size={20} />,
        label: "Mã giảm giá",
        path: "/admin/vouchers",
        allowedRoles: [USER_ROLE.ADMIN],
      },
    ],
  },
  {
    title: "Tài khoản",
    items: [
      {
        icon: <FaRegAddressCard size={20} />,
        label: "Tài khoản nhân viên",
        path: "/admin/admins",
        allowedRoles: [USER_ROLE.ADMIN],
      },
      {
        icon: <FaRegCircleUser size={20} />,
        label: "Khách hàng",
        path: "/admin/customers",
        allowedRoles: [USER_ROLE.ADMIN],
      },
      {
        icon: <FaRegCircleUser size={20} />,
        label: "Thông tin cá nhân",
        path: "/admin/account",
        allowedRoles: [
          USER_ROLE.ADMIN,
          USER_ROLE.SALES_STAFF,
          USER_ROLE.WAREHOUSE_STAFF,
        ],
      },
    ],
  },
];

function MenuSide({ menuOpen, onToggleMenu }: Props) {
  const location = useLocation();
  const pathname = location.pathname;
  const { user } = useGetCurrentUser("admin");

  const currentRole = user?.role as UserRoleCode | undefined;

  const visibleGroups = ADMIN_MENU_GROUPS.map((group) => ({
    ...group,
    items: group.items.filter(
      (item) =>
        currentRole !== undefined && item.allowedRoles.includes(currentRole)
    ),
  })).filter((group) => group.items.length > 0);

  return (
    <>
      <nav
        aria-label="Menu quản trị Góc Bút"
        className={`${menuOpen ? "left-0" : "left-[-100%]"} ${
          menuOpen ? "xl:translate-x-[-100%] xl:p-0 xl:w-0" : "xl:translate-x-0"
        } custom-scroll fixed border-r top-0 h-screen w-[280px] pb-6 bg-white transition-all duration-300 ease-in-out z-50 xl:sticky overflow-y-auto border-gray-200 shrink-0`}
      >
        <div className="mb-4 border-b border-gray-200 sticky top-0 bg-white px-4 py-4 text-center">
          <p className="text-lg font-extrabold tracking-tight text-[#C62028]">
            GÓC BÚT
          </p>
          <p className="text-xs text-gray-500 mt-0.5">
            {currentRole !== undefined ? getRoleLabel(currentRole) : "Quản trị"}
          </p>
        </div>

        <ul className="flex flex-col gap-5 font-semibold px-3.5">
          {visibleGroups.map((group) => (
            <li key={group.title} className="flex flex-col gap-1.5">
              <p className="text-xs font-bold uppercase tracking-wider text-gray-400 px-3">
                {group.title}
              </p>
              <ul className="flex flex-col gap-1">
                {group.items.map((item) => {
                  const isActive =
                    pathname === item.path ||
                    (item.path === "/admin/orders" &&
                      pathname.startsWith("/admin/order/")) ||
                    (item.path === "/admin/products" &&
                      (pathname === "/admin/add-product" ||
                        pathname.startsWith("/admin/edit-product/"))) ||
                    (item.path === "/admin/categories" &&
                      (pathname === "/admin/add-category" ||
                        pathname.startsWith("/admin/edit-category/"))) ||
                    (item.path === "/admin/brands" &&
                      (pathname === "/admin/add-brand" ||
                        pathname.startsWith("/admin/edit-brand/"))) ||
                    (item.path === "/admin/admins" &&
                      (pathname === "/admin/add-admin" ||
                        pathname.startsWith("/admin/edit-admin/"))) ||
                    (item.path === "/admin/customers" &&
                      (pathname === "/admin/add-customer" ||
                        pathname.startsWith("/admin/edit-customer/")));

                  return (
                    <li key={item.path}>
                      <Link
                        to={item.path}
                        onClick={() => {
                          if (window.innerWidth < 1280 && menuOpen) {
                            onToggleMenu();
                          }
                        }}
                        className={`${
                          isActive
                            ? "text-white bg-[#C62028]"
                            : "text-gray-700 hover:bg-gray-100"
                        } rounded-lg px-3 py-2.5 w-full text-[0.9rem] font-medium transition-colors`}
                      >
                        <div className="flex items-center gap-2.5">
                          <span className="shrink-0">{item.icon}</span>
                          <span>{item.label}</span>
                        </div>
                      </Link>
                    </li>
                  );
                })}
              </ul>
            </li>
          ))}
        </ul>
      </nav>

      {menuOpen && <Overplay onClose={onToggleMenu} />}
    </>
  );
}

export default MenuSide;
