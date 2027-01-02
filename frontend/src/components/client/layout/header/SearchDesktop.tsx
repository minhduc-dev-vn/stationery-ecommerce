import { memo, useState } from "react";
import { CiSearch } from "react-icons/ci";
import { useNavigate } from "react-router-dom";

function SearchDesktop() {
  const navigate = useNavigate();
  const [search, setSearch] = useState("");

  const handleSearch = (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const query = search.trim();
    if (!query) return;

    navigate(`/products/all?q=${encodeURIComponent(query)}`);
    setSearch("");
  };

  return (
    <div className="relative">
      <form onSubmit={handleSearch}>
        <input
          type="text"
          className="px-3 py-1.5 pr-8 w-[180px] border border-gray-300 rounded-sm text-[0.8rem] placeholder:text-[0.8rem] bg-transparent outline-none focus:border-gray-500"
          maxLength={50}
          placeholder="Tìm văn phòng phẩm..."
          autoComplete="off"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
        <button
          aria-label="Tìm kiếm sản phẩm"
          className="absolute top-1/2 right-2 transform -translate-y-1/2 flex items-center text-gray-600 cursor-pointer"
          type="submit"
        >
          <CiSearch size={19} />
        </button>
      </form>
    </div>
  );
}

export default memo(SearchDesktop);
