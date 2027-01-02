import { memo, useEffect, useRef, useState } from "react";
import { CiSearch } from "react-icons/ci";
import { useNavigate } from "react-router-dom";
import Suggestion from "../../Suggestion";

function SearchDesktop() {
  const navigate = useNavigate();
  const [search, setSearch] = useState("");
  const [openSuggest, setOpenSuggest] = useState(false);
  const wrapperRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const handleClickOutside = (event: MouseEvent) => {
      if (
        wrapperRef.current &&
        !wrapperRef.current.contains(event.target as Node)
      ) {
        setOpenSuggest(false);
      }
    };
    document.addEventListener("mousedown", handleClickOutside);
    return () => document.removeEventListener("mousedown", handleClickOutside);
  }, []);

  const handleSearch = (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const query = search.trim();
    if (!query) return;

    navigate(`/products/all?q=${encodeURIComponent(query)}`);
    setSearch("");
    setOpenSuggest(false);
  };

  return (
    <div ref={wrapperRef} className="relative">
      <form onSubmit={handleSearch}>
        <input
          type="text"
          className="px-3 py-1.5 pr-8 w-[220px] border border-gray-300 rounded-sm text-[0.85rem] placeholder:text-[0.8rem] bg-transparent outline-none focus:border-gray-500"
          maxLength={60}
          placeholder="Tìm văn phòng phẩm..."
          autoComplete="off"
          value={search}
          onFocus={() => setOpenSuggest(true)}
          onChange={(e) => {
            setSearch(e.target.value);
            setOpenSuggest(true);
          }}
        />
        <button
          aria-label="Tìm kiếm sản phẩm"
          className="absolute top-1/2 right-2 transform -translate-y-1/2 flex items-center text-gray-600 cursor-pointer"
          type="submit"
        >
          <CiSearch size={19} />
        </button>
      </form>

      {openSuggest && search.trim().length > 0 && (
        <div className="absolute right-0 top-full mt-2 w-[340px] z-30">
          <Suggestion
            search={search}
            onSelect={() => {
              setSearch("");
              setOpenSuggest(false);
            }}
          />
        </div>
      )}
    </div>
  );
}

export default memo(SearchDesktop);
