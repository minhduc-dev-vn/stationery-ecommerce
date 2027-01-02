import { IoMdAddCircle } from "react-icons/io";
import { LiaEdit } from "react-icons/lia";
import { MdOutlineVisibility, MdOutlineVisibilityOff } from "react-icons/md";
import { VscTrash } from "react-icons/vsc";
import toast from "react-hot-toast";
import { Link, useSearchParams } from "react-router-dom";
import { getApiErrorMessage } from "../../../api/httpClient";
import useDeleteCategory from "../../../hooks/admin/useDeleteCategory";
import useGetCategories from "../../../hooks/admin/useGetCategories";
import useUpdateStatusCategory from "../../../hooks/admin/useUpdateStatusCategory";
import Image from "../../Image";
import Loading from "../../Loading";
import InputSearch from "../InputSearch";
import Pagination from "../Pagination";

function Category() {
  const [searchParams, setSearchParams] = useSearchParams();
  const statusFilter = searchParams.get("status") ?? "";

  const {
    categories,
    mutate,
    isLoading,
    error,
    totalPages,
    totalItems,
    currentPage,
    limit,
  } = useGetCategories();
  const { deleteCategory, isLoading: isLoadingDelete } = useDeleteCategory();
  const { updateStatusCategory, isLoading: isLoadingUpdate } =
    useUpdateStatusCategory();

  const handleStatusFilterChange = (value: string) => {
    const next = new URLSearchParams(searchParams.toString());
    if (value === "") {
      next.delete("status");
    } else {
      next.set("status", value);
    }
    next.set("page", "1");
    setSearchParams(next);
  };

  const handleDelete = async (id: string, displayName: string) => {
    if (!id) return;
    try {
      const confirmed = await deleteCategory(id, displayName);
      if (confirmed) {
        await mutate();
      }
    } catch (err) {
      toast.error(getApiErrorMessage(err, "Không thể xóa danh mục."));
      await mutate();
    }
  };

  const handleUpdateStatus = async (
    id: string,
    targetStatus: number,
    displayName: string
  ) => {
    if (!id) return;
    try {
      const confirmed = await updateStatusCategory(
        id,
        targetStatus,
        displayName
      );
      if (confirmed) {
        await mutate();
      }
    } catch (err) {
      toast.error(
        getApiErrorMessage(err, "Không thể cập nhật trạng thái danh mục.")
      );
      await mutate();
    }
  };

  return (
    <>
      <div className="py-[1.3rem] px-[1.2rem] bg-[#f1f4f9]">
        <div className="flex justify-between items-center flex-wrap gap-[16px]">
          <div>
            <h2 className="text-xl font-bold text-[#4a4d55]">
              Quản lý danh mục ({totalItems})
            </h2>
            <p className="text-xs text-gray-500 mt-0.5">
              Quản lý nhóm sản phẩm văn phòng phẩm Góc Bút. Ẩn danh mục sẽ đồng
              thời ẩn các sản phẩm đang bán thuộc danh mục đó.
            </p>
          </div>

          <Link
            to="/admin/add-category"
            className="bg-[#C62028] hover:bg-[#a81a21] rounded-sm cursor-pointer text-[0.9rem] font-medium !flex px-4 py-2.5 items-center justify-center gap-1.5 text-white"
          >
            <IoMdAddCircle size={20} /> Thêm danh mục
          </Link>
        </div>
      </div>

      <div className="bg-white w-full border-t border-gray-200">
        <div className="p-[1.2rem] flex flex-wrap items-center gap-3 justify-between border-b border-gray-100">
          <InputSearch placeholder="Tìm theo tên danh mục..." />

          <div className="flex flex-wrap items-center gap-2">
            <label
              htmlFor="category-status-filter"
              className="text-sm text-gray-600 font-medium"
            >
              Trạng thái:
            </label>
            <select
              id="category-status-filter"
              value={statusFilter}
              onChange={(e) => handleStatusFilterChange(e.target.value)}
              className="border border-gray-300 rounded-sm px-3 py-1.5 text-sm outline-none focus:border-gray-500 bg-white"
            >
              <option value="">Tất cả trạng thái</option>
              <option value="1">Hiển thị</option>
              <option value="0">Đang ẩn</option>
            </select>
          </div>
        </div>

        {error && (
          <div
            role="alert"
            className="mx-[1.2rem] mt-4 p-3 rounded-sm border border-red-200 bg-red-50 text-red-700 text-sm flex flex-wrap items-center justify-between gap-2"
          >
            <span>
              {getApiErrorMessage(
                error,
                "Không thể tải danh sách danh mục. Vui lòng thử lại."
              )}
            </span>
            <button
              type="button"
              onClick={() => mutate()}
              className="px-3 py-1 text-xs font-medium bg-white border border-red-300 rounded-sm hover:bg-red-100 cursor-pointer"
            >
              Thử lại
            </button>
          </div>
        )}

        <div className="w-full overflow-x-auto">
          <table className="min-w-[680px] w-full border-collapse text-[0.9rem]">
            <thead>
              <tr className="bg-[#E9EDF2] text-left text-gray-700">
                <th className="p-[1rem]">Tên danh mục</th>
                <th className="p-[1rem]">Đường dẫn (Slug)</th>
                <th className="p-[1rem]">Trạng thái</th>
                <th className="p-[1rem] text-center">Hành động</th>
              </tr>
            </thead>
            <tbody>
              {isLoading ? (
                <tr>
                  <td colSpan={4} className="w-full py-12">
                    <Loading
                      height={60}
                      size={42}
                      color="#C62028"
                      thickness={3}
                    />
                  </td>
                </tr>
              ) : categories.length > 0 ? (
                categories.map((category) => {
                  const isVisible = category.status === 1;
                  return (
                    <tr
                      key={category.id}
                      className="border-b border-gray-100 hover:bg-[#f7f8fb]"
                    >
                      <td className="p-[1rem] font-semibold text-gray-800">
                        {category.name}
                      </td>
                      <td className="p-[1rem] text-gray-600 font-mono text-[0.85rem]">
                        {category.slug}
                      </td>
                      <td className="p-[1rem]">
                        <span
                          className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold border ${
                            isVisible
                              ? "bg-emerald-50 text-emerald-700 border-emerald-200"
                              : "bg-red-50 text-red-700 border-red-200"
                          }`}
                        >
                          {isVisible ? "Hiển thị" : "Đang ẩn"}
                        </span>
                      </td>
                      <td className="p-[1rem]">
                        <div className="flex items-center justify-center gap-4">
                          <button
                            type="button"
                            disabled={isLoadingUpdate}
                            title={
                              isVisible ? "Ẩn danh mục" : "Hiển thị danh mục"
                            }
                            aria-label={
                              isVisible
                                ? `Ẩn danh mục ${category.name}`
                                : `Hiển thị danh mục ${category.name}`
                            }
                            className="cursor-pointer disabled:opacity-50"
                            onClick={() =>
                              handleUpdateStatus(
                                category.id || "",
                                isVisible ? 0 : 1,
                                category.name
                              )
                            }
                          >
                            {isVisible ? (
                              <MdOutlineVisibilityOff
                                size={21}
                                className="text-amber-600 hover:text-amber-700"
                              />
                            ) : (
                              <MdOutlineVisibility
                                size={21}
                                className="text-emerald-600 hover:text-emerald-700"
                              />
                            )}
                          </button>

                          <Link
                            to={`/admin/edit-category/${category.id}`}
                            title="Chỉnh sửa danh mục"
                            aria-label={`Chỉnh sửa ${category.name}`}
                          >
                            <LiaEdit
                              size={22}
                              className="text-[#076ffe] hover:text-blue-800"
                            />
                          </Link>

                          <button
                            type="button"
                            disabled={isLoadingDelete}
                            title="Xóa danh mục"
                            aria-label={`Xóa ${category.name}`}
                            className="cursor-pointer disabled:opacity-50"
                            onClick={() =>
                              handleDelete(category.id || "", category.name)
                            }
                          >
                            <VscTrash
                              size={21}
                              className="text-[#d9534f] hover:text-red-700"
                            />
                          </button>
                        </div>
                      </td>
                    </tr>
                  );
                })
              ) : (
                <tr>
                  <td colSpan={4} className="w-full py-16 text-center">
                    <div className="flex flex-col justify-center items-center gap-3 text-gray-500">
                      <Image
                        source="/assets/notfound1.png"
                        alt="Không tìm thấy danh mục"
                        className="w-[120px]"
                        loading="lazy"
                      />
                      <p className="text-sm font-medium">
                        Không có danh mục nào phù hợp với điều kiện lọc.
                      </p>
                    </div>
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      <Pagination
        totalPages={totalPages}
        currentPage={currentPage}
        limit={limit}
        totalItems={totalItems}
      />
    </>
  );
}

export default Category;
