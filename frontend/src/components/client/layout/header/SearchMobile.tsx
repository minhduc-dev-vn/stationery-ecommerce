import { memo, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";

type Props = {
  onToggleSearch: () => void;
  searchOpen: boolean;
};

function SearchMobile({ onToggleSearch, searchOpen }: Props) {
  const navigate = useNavigate();
  const [search, setSearch] = useState("");

  const handleSearch = (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const query = search.trim();
    if (!query) return;

    navigate(`/products/all?q=${encodeURIComponent(query)}`);
    setSearch("");
    onToggleSearch();
  };

  useEffect(() => {
    document.body.style.overflow = searchOpen ? "hidden" : "";
    return () => {
      document.body.style.overflow = "";
    };
  }, [searchOpen]);

  return (
    <div
      className={`absolute left-0 w-full bg-white border-t border-gray-300 transition-all duration-300 overflow-hidden ${
        searchOpen
          ? "opacity-100 visible top-full"
          : "opacity-0 invisible top-[90px]"
      }`}
    >
      <div className="relative">
        <div className="flex items-center px-[15px] py-4 gap-3">
          <form onSubmit={handleSearch} className="w-full">
            <input
              type="text"
              placeholder="Tìm văn phòng phẩm..."
              maxLength={50}
              autoComplete="off"
              className="w-full rounded outline-none text-[0.9rem]"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          </form>

          <button
            type="button"
            aria-label="Đóng tìm kiếm"
            onClick={onToggleSearch}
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
      </div>
    </div>
  );
}

export default memo(SearchMobile);
