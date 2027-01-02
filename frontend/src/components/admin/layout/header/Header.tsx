import { AiOutlineMenu } from "react-icons/ai";
import { TbMaximize } from "react-icons/tb";
import ProfileMenu from "./ProfileMenu";
import { useCallback, useState } from "react";

type Props = {
  onToggleMenu: () => void;
};

function Header({ onToggleMenu }: Props) {
  const [profileMenuOpen, setProfileMenuOpen] = useState(false);

  const toggleProfileMenu = useCallback(() => {
    setProfileMenuOpen((prev) => !prev);
  }, []);

  const closeProfileMenu = useCallback(() => {
    setProfileMenuOpen(false);
  }, []);

  const openProfileMenu = useCallback(() => {
    setProfileMenuOpen(true);
  }, []);

  const handleFullscreen = () => {
    if (!document.fullscreenElement) {
      void document.documentElement.requestFullscreen();
    } else if (document.exitFullscreen) {
      void document.exitFullscreen();
    }
  };

  return (
    <header className="sticky top-0 z-10 flex w-full bg-white border-b-gray-200 items-center border-b">
      <div className="w-full flex justify-between items-center sm:px-[20px] py-3.5 px-[15px]">
        <button
          type="button"
          aria-label="Mở hoặc ẩn thanh điều hướng"
          onClick={onToggleMenu}
          className="w-8.5 h-8.5 rounded-lg border border-gray-200 justify-center items-center flex hover:bg-gray-50 cursor-pointer"
        >
          <AiOutlineMenu size={18} />
        </button>

        <div className="flex gap-[15px] sm:gap-[20px] items-center">
          <button
            type="button"
            aria-label="Toàn màn hình"
            onClick={handleFullscreen}
            className="w-8.5 h-8.5 rounded-lg border border-gray-200 justify-center items-center hidden sm:flex hover:bg-gray-50 cursor-pointer"
          >
            <TbMaximize size={18} />
          </button>

          <ProfileMenu
            onToggleMenu={toggleProfileMenu}
            onOpenMenu={openProfileMenu}
            onCloseMenu={closeProfileMenu}
            menuOpen={profileMenuOpen}
          />
        </div>
      </div>
    </header>
  );
}

export default Header;
