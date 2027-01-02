import { Link } from "react-router-dom";
import MenuDropDown from "./MenuDropDown";
import SearchDesktop from "./SearchDesktop";
import ProfileMenu from "./ProfileMenu";
import { CiShoppingCart, CiUser, CiSearch } from "react-icons/ci";
import { AiOutlineMenu } from "react-icons/ai";
import SearchMobile from "./SearchMobile";
import MenuMobile from "./MenuMobile";
import Overplay from "../../Overplay";
import { useCallback, useEffect, useMemo, useState } from "react";
import useGetCategories from "../../../../hooks/client/useGetCategories";
import useGetCurrentUser from "../../../../hooks/useGetCurrentUser";
import useGetCart from "../../../../hooks/client/useGetCart";
import { isCustomerRole } from "../../../../utils/auth";

function Header() {
  const { user } = useGetCurrentUser("client");
  const activeCustomerId = isCustomerRole(user?.role) ? user?.id || "" : "";
  const { cart } = useGetCart(activeCustomerId);
  const { categories } = useGetCategories();

  const [searchOpen, setSearchOpen] = useState(false);
  const [menuMobileOpen, setMenuMobileOpen] = useState(false);
  const [profileMenuOpen, setProfileMenuOpen] = useState(false);

  const toggleProfileMenu = useCallback(() => {
    setProfileMenuOpen((prev) => !prev);
    setMenuMobileOpen(false);
    setSearchOpen(false);
  }, []);

  const openProfileMenu = useCallback(() => {
    setProfileMenuOpen(true);
  }, []);

  const closeProfileMenu = useCallback(() => {
    setProfileMenuOpen(false);
  }, []);

  const totalQuantity = useMemo(() => {
    return (
      cart?.items?.reduce((sum, item) => {
        return sum + (item?.quantity || 0);
      }, 0) || 0
    );
  }, [cart?.items]);

  const toggleSearch = useCallback(() => {
    setSearchOpen((prev) => !prev);
    setMenuMobileOpen(false);
  }, []);

  const toggleMobileMenu = useCallback(() => {
    setMenuMobileOpen((prev) => !prev);
    setSearchOpen(false);
  }, []);

  useEffect(() => {
    const handleResize = () => {
      if (window.innerWidth >= 1024) {
        setMenuMobileOpen(false);
        setSearchOpen(false);
      }
    };

    window.addEventListener("resize", handleResize);
    return () => window.removeEventListener("resize", handleResize);
  }, []);

  return (
    <>
      <header className="w-full bg-white sticky top-0 border-b border-gray-200 z-[15] text-black">
        <div className="py-[16px] px-[15px] relative">
          <div className="w-full max-w-[1200px] mx-auto flex justify-between items-center gap-4">
            <Link to="/" className="flex items-center gap-2 shrink-0">
              <span className="text-xl font-extrabold tracking-tight text-[#C62028]">
                GÓC BÚT
              </span>
              <span className="hidden sm:inline text-xs font-medium text-gray-500 border-l border-gray-300 pl-2">
                Văn phòng phẩm
              </span>
            </Link>

            <nav className="hidden lg:block">
              <ul className="flex items-center gap-[24px] text-[0.88rem] font-semibold uppercase">
                <li className="relative group">
                  <span className="cursor-pointer relative after:content-[''] after:absolute after:-bottom-2.5 after:left-0 after:w-full after:h-[1.5px] after:bg-black after:origin-left after:scale-x-0 after:transition-transform after:duration-200 after:ease-in-out hover:after:scale-x-100">
                    Danh mục
                  </span>

                  <MenuDropDown
                    items={[
                      { name: "Tất cả sản phẩm", href: "/products/all" },
                      ...categories.map((c) => ({
                        name: c.name,
                        href: `/products/${c.slug}`,
                      })),
                    ]}
                  />
                </li>

                <li className="cursor-pointer relative after:content-[''] after:absolute after:-bottom-2.5 after:left-0 after:w-full after:h-[1.5px] after:bg-black after:origin-left after:scale-x-0 after:transition-transform after:duration-200 after:ease-in-out hover:after:scale-x-100">
                  <Link to="/sale">Khuyến mãi</Link>
                </li>

                <li className="cursor-pointer relative after:content-[''] after:absolute after:-bottom-2.5 after:left-0 after:w-full after:h-[1.5px] after:bg-black after:origin-left after:scale-x-0 after:transition-transform after:duration-200 after:ease-in-out hover:after:scale-x-100">
                  <Link to="/vouchers">Mã giảm giá</Link>
                </li>

                <li className="cursor-pointer relative after:content-[''] after:absolute after:-bottom-2.5 after:left-0 after:w-full after:h-[1.5px] after:bg-black after:origin-left after:scale-x-0 after:transition-transform after:duration-200 after:ease-in-out hover:after:scale-x-100">
                  <Link to="/about">Giới thiệu</Link>
                </li>

                <li className="cursor-pointer relative after:content-[''] after:absolute after:-bottom-2.5 after:left-0 after:w-full after:h-[1.5px] after:bg-black after:origin-left after:scale-x-0 after:transition-transform after:duration-200 after:ease-in-out hover:after:scale-x-100">
                  <Link to="/faq">Hỏi đáp</Link>
                </li>

                <li className="cursor-pointer relative after:content-[''] after:absolute after:-bottom-2.5 after:left-0 after:w-full after:h-[1.5px] after:bg-black after:origin-left after:scale-x-0 after:transition-transform after:duration-200 after:ease-in-out hover:after:scale-x-100">
                  <Link to="/contact">Liên hệ</Link>
                </li>
              </ul>
            </nav>

            <div className="hidden lg:flex items-center gap-5">
              <SearchDesktop />

              <div
                className="relative cursor-pointer"
                onMouseEnter={openProfileMenu}
                onMouseLeave={closeProfileMenu}
              >
                <button
                  type="button"
                  aria-label="Menu tài khoản"
                  onClick={toggleProfileMenu}
                  className="flex items-center gap-1.5 py-1 cursor-pointer"
                >
                  <CiUser size={24} />
                  {activeCustomerId && user?.fullname && (
                    <span className="text-xs font-medium text-gray-700 max-w-[110px] truncate">
                      {user.fullname}
                    </span>
                  )}
                </button>
                <ProfileMenu
                  profileMenuOpen={profileMenuOpen}
                  onClose={closeProfileMenu}
                />
              </div>

              <Link to="/cart" className="relative" data-testid="cart">
                <CiShoppingCart size={26} />
                <small className="absolute flex items-center justify-center top-[-9px] right-[-11px] bg-[#C62028] text-white text-[0.7rem] font-medium leading-none rounded-full w-[20px] h-[20px]">
                  {totalQuantity}
                </small>
              </Link>
            </div>

            {/* Mobile Search */}
            <SearchMobile
              onToggleSearch={toggleSearch}
              searchOpen={searchOpen}
            />

            {/* Mobile actions */}
            <div className="flex lg:hidden items-center gap-4 relative">
              <button
                type="button"
                aria-label="Tìm kiếm"
                onClick={toggleSearch}
                className="text-gray-800 cursor-pointer"
              >
                <CiSearch size={24} />
              </button>

              <div className="relative">
                <button
                  type="button"
                  aria-label="Menu tài khoản"
                  onClick={toggleProfileMenu}
                  className="flex items-center text-gray-800 cursor-pointer"
                >
                  <CiUser size={24} />
                </button>
                <ProfileMenu
                  profileMenuOpen={profileMenuOpen}
                  onClose={closeProfileMenu}
                />
              </div>

              <Link to="/cart" className="relative" data-testid="cart">
                <CiShoppingCart size={26} />
                <small className="absolute flex items-center justify-center top-[-9px] right-[-11px] bg-[#C62028] text-white text-[0.7rem] font-medium leading-none rounded-full w-[20px] h-[20px]">
                  {totalQuantity}
                </small>
              </Link>

              <button
                type="button"
                aria-label="Mở menu danh mục"
                onClick={toggleMobileMenu}
                className="cursor-pointer"
              >
                <AiOutlineMenu size={24} />
              </button>
            </div>
          </div>

          <MenuMobile isOpen={menuMobileOpen} onToggleMenu={toggleMobileMenu} />
        </div>
      </header>

      {searchOpen && <Overplay onClose={toggleSearch} IndexForZ={12} />}
    </>
  );
}

export default Header;
