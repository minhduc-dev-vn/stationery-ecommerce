import { memo, useEffect, useState } from "react";
import Overplay from "../../Overplay";
import { FaPlus } from "react-icons/fa6";
import { FaMinus } from "react-icons/fa";
import { Link } from "react-router-dom";
import useGetCategories from "../../../../hooks/client/useGetCategories";

type MenuMobileProps = {
  isOpen: boolean;
  onToggleMenu: () => void;
};

function MenuMobile({ isOpen, onToggleMenu }: MenuMobileProps) {
  const { categories } = useGetCategories();
  const [openMenus, setOpenMenus] = useState<Record<string, boolean>>({});

  const toggleOpen = (menu: string) => {
    setOpenMenus((prev) => ({
      ...prev,
      [menu]: !prev[menu],
    }));
  };

  useEffect(() => {
    document.body.style.overflow = isOpen ? "hidden" : "";
    return () => {
      document.body.style.overflow = "";
    };
  }, [isOpen]);

  return (
    <>
      <nav
        className={`text-[0.9rem] custom-scroll fixed top-0 w-full max-w-[320px] h-screen py-[20px] px-[15px] overflow-y-auto bg-white shadow-md transition-all duration-500 ease-in-out z-[22] ${
          isOpen ? "right-0 visible" : "right-[-100%] invisible"
        }`}
      >
        <div className="flex justify-between items-center border-b border-gray-200 pb-3">
          <span className="font-extrabold text-[#C62028]">GÓC BÚT</span>
          <button
            type="button"
            aria-label="Đóng menu"
            onClick={onToggleMenu}
            className="cursor-pointer p-1"
          >
            <svg
              xmlns="http://www.w3.org/2000/svg"
              fill="none"
              stroke="currentColor"
              strokeWidth="2"
              strokeLinecap="round"
              strokeLinejoin="round"
              className="w-4 h-4"
              viewBox="5 5 14 14"
            >
              <path d="M18 6 6 18"></path>
              <path d="m6 6 12 12"></path>
            </svg>
          </button>
        </div>

        <ul className="py-[10px]">
          <li
            className="border-b border-gray-200 cursor-pointer"
            onClick={() => toggleOpen("categories")}
          >
            <div className="w-full flex justify-between items-center py-[14px] text-black font-semibold">
              <p>Danh mục văn phòng phẩm</p>
              <span>
                {openMenus["categories"] ? (
                  <FaMinus size={14} />
                ) : (
                  <FaPlus size={14} />
                )}
              </span>
            </div>

            <ul
              className={`max-h-0 overflow-hidden invisible transition-all duration-300 ease-in-out pl-3 ${
                openMenus["categories"] ? "max-h-fit visible pb-2" : ""
              }`}
            >
              <li>
                <Link
                  to="/products/all"
                  onClick={onToggleMenu}
                  className="block py-2 font-medium text-gray-700 hover:text-[#C62028]"
                >
                  Tất cả sản phẩm
                </Link>
              </li>
              {categories.map((category) => (
                <li key={category.id}>
                  <Link
                    to={`/products/${category.slug}`}
                    onClick={onToggleMenu}
                    className="block py-2 font-medium text-gray-700 hover:text-[#C62028]"
                  >
                    {category.name}
                  </Link>
                </li>
              ))}
            </ul>
          </li>

          <li className="border-b border-gray-200 text-black font-semibold">
            <Link
              to="/sale"
              onClick={onToggleMenu}
              className="block py-[14px]"
            >
              Khuyến mãi
            </Link>
          </li>

          <li className="border-b border-gray-200 text-black font-semibold">
            <Link
              to="/vouchers"
              onClick={onToggleMenu}
              className="block py-[14px]"
            >
              Mã giảm giá
            </Link>
          </li>

          <li className="border-b border-gray-200 text-black font-semibold">
            <Link
              to="/about"
              onClick={onToggleMenu}
              className="block py-[14px]"
            >
              Giới thiệu
            </Link>
          </li>

          <li className="border-b border-gray-200 text-black font-semibold">
            <Link
              to="/faq"
              onClick={onToggleMenu}
              className="block py-[14px]"
            >
              Câu hỏi thường gặp
            </Link>
          </li>

          <li className="border-b border-gray-200 text-black font-semibold">
            <Link
              to="/contact"
              onClick={onToggleMenu}
              className="block py-[14px]"
            >
              Liên hệ hỗ trợ
            </Link>
          </li>

          <li
            className="border-b border-gray-200 cursor-pointer"
            onClick={() => toggleOpen("policies")}
          >
            <div className="w-full flex justify-between items-center py-[14px] text-black font-semibold">
              <p>Chính sách cửa hàng</p>
              <span>
                {openMenus["policies"] ? (
                  <FaMinus size={14} />
                ) : (
                  <FaPlus size={14} />
                )}
              </span>
            </div>

            <ul
              className={`max-h-0 overflow-hidden invisible transition-all duration-300 ease-in-out pl-3 ${
                openMenus["policies"] ? "max-h-fit visible pb-2" : ""
              }`}
            >
              <li>
                <Link
                  to="/shipping-policy"
                  onClick={onToggleMenu}
                  className="block py-2 font-medium text-gray-700 hover:text-[#C62028]"
                >
                  Chính sách giao hàng
                </Link>
              </li>
              <li>
                <Link
                  to="/return-policy"
                  onClick={onToggleMenu}
                  className="block py-2 font-medium text-gray-700 hover:text-[#C62028]"
                >
                  Đổi trả &amp; hoàn tiền
                </Link>
              </li>
              <li>
                <Link
                  to="/payment-policy"
                  onClick={onToggleMenu}
                  className="block py-2 font-medium text-gray-700 hover:text-[#C62028]"
                >
                  Chính sách thanh toán
                </Link>
              </li>
              <li>
                <Link
                  to="/privacy-policy"
                  onClick={onToggleMenu}
                  className="block py-2 font-medium text-gray-700 hover:text-[#C62028]"
                >
                  Chính sách bảo mật
                </Link>
              </li>
            </ul>
          </li>
        </ul>
      </nav>

      {isOpen && <Overplay onClose={onToggleMenu} IndexForZ={15} />}
    </>
  );
}

export default memo(MenuMobile);
