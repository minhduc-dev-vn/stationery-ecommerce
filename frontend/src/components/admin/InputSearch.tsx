import { memo, useEffect, useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";

type Props = {
  placeholder?: string;
};

function InputSearch({ placeholder = "Tìm kiếm..." }: Props) {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const [search, setSearch] = useState<string>("");

  const handleSearch = (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const params = new URLSearchParams(searchParams.toString());

    if (search.trim()) {
      params.set("q", search.trim());
    } else {
      params.delete("q");
    }
    params.set("page", "1");

    navigate(`?${params.toString()}`);
  };

  useEffect(() => {
    const q = searchParams.get("q") || "";
    setSearch(q);
  }, [searchParams]);
  return (
    <form onSubmit={handleSearch} className="w-full sm:w-auto">
      <input
        type="search"
        placeholder={placeholder}
        value={search}
        onChange={(e) => setSearch(e.target.value)}
        className="w-full sm:w-[280px] p-[7px_12px] border border-gray-300 rounded-sm outline-none focus:border-gray-500 text-[0.85rem] placeholder:text-[0.82rem]"
      />
    </form>
  );
}

export default memo(InputSearch);
