import { IoMdAddCircle } from "react-icons/io";
import { LiaEdit } from "react-icons/lia";
import { VscTrash } from "react-icons/vsc";
import toast from "react-hot-toast";
import { Link } from "react-router-dom";
import { getApiErrorMessage } from "../../../api/httpClient";
import useDeleteBrand from "../../../hooks/admin/useDeleteBrand";
import useGetBrands from "../../../hooks/admin/useGetBrands";
import Image from "../../Image";
import Loading from "../../Loading";
import InputSearch from "../InputSearch";
import Pagination from "../Pagination";

function Brand() {
  const {
    brands,
    mutate,
    isLoading,
    error,
    totalPages,
    totalItems,
    currentPage,
    limit,
  } = useGetBrands();
  const { deleteBrand, isLoading: isLoadingDelete } = useDeleteBrand();

  const handleDelete = async (id: string, displayName: string) => {
    if (!id) return;
    try {
      const confirmed = await deleteBrand(id, displayName);
      if (confirmed) {
        await mutate();
      }
    } catch (err) {
      toast.error(getApiErrorMessage(err, "Không thể xóa thương hiệu."));
      await mutate();
    }
  };

  return (
    <>
      <div className="py-[1.3rem] px-[1.2rem] bg-[#f1f4f9]">
        <div className="flex justify-between items-center flex-wrap gap-[16px]">
          <div>
            <h2 className="text-xl font-bold text-[#4a4d55]">
              Quản lý thương hiệu ({totalItems})
            </h2>
            <p className="text-xs text-gray-500 mt-0.5">
              Quản lý danh sách thương hiệu văn phòng phẩm Góc Bút. Không thể
              xóa thương hiệu đang có sản phẩm liên kết.
            </p>
          </div>

          <Link
            to="/admin/add-brand"
            className="bg-[#C62028] hover:bg-[#a81a21] rounded-sm cursor-pointer text-[0.9rem] font-medium !flex px-4 py-2.5 items-center justify-center gap-1.5 text-white"
          >
            <IoMdAddCircle size={20} /> Thêm thương hiệu
          </Link>
        </div>
      </div>

      <div className="bg-white w-full border-t border-gray-200">
        <div className="p-[1.2rem] flex flex-wrap items-center gap-3 justify-between border-b border-gray-100">
          <InputSearch placeholder="Tìm theo tên thương hiệu..." />
        </div>

        {error && (
          <div
            role="alert"
            className="mx-[1.2rem] mt-4 p-3 rounded-sm border border-red-200 bg-red-50 text-red-700 text-sm flex flex-wrap items-center justify-between gap-2"
          >
            <span>
              {getApiErrorMessage(
                error,
                "Không thể tải danh sách thương hiệu. Vui lòng thử lại."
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
          <table className="min-w-[640px] w-full border-collapse text-[0.9rem]">
            <thead>
              <tr className="bg-[#E9EDF2] text-left text-gray-700">
                <th className="p-[1rem]">Tên thương hiệu</th>
                <th className="p-[1rem]">Đường dẫn (Slug)</th>
                <th className="p-[1rem] text-center">Hành động</th>
              </tr>
            </thead>
            <tbody>
              {isLoading ? (
                <tr>
                  <td colSpan={3} className="w-full py-12">
                    <Loading
                      height={60}
                      size={42}
                      color="#C62028"
                      thickness={3}
                    />
                  </td>
                </tr>
              ) : brands.length > 0 ? (
                brands.map((brand) => (
                  <tr
                    key={brand.id}
                    className="border-b border-gray-100 hover:bg-[#f7f8fb]"
                  >
                    <td className="p-[1rem] font-semibold text-gray-800">
                      {brand.name}
                    </td>
                    <td className="p-[1rem] text-gray-600 font-mono text-[0.85rem]">
                      {brand.slug}
                    </td>
                    <td className="p-[1rem]">
                      <div className="flex items-center justify-center gap-4">
                        <Link
                          to={`/admin/edit-brand/${brand.id}`}
                          title="Chỉnh sửa thương hiệu"
                          aria-label={`Chỉnh sửa ${brand.name}`}
                        >
                          <LiaEdit
                            size={22}
                            className="text-[#076ffe] hover:text-blue-800"
                          />
                        </Link>

                        <button
                          type="button"
                          disabled={isLoadingDelete}
                          title="Xóa thương hiệu"
                          aria-label={`Xóa ${brand.name}`}
                          className="cursor-pointer disabled:opacity-50"
                          onClick={() =>
                            handleDelete(brand.id || "", brand.name)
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
                ))
              ) : (
                <tr>
                  <td colSpan={3} className="w-full py-16 text-center">
                    <div className="flex flex-col justify-center items-center gap-3 text-gray-500">
                      <Image
                        source="/assets/notfound1.png"
                        alt="Không tìm thấy thương hiệu"
                        className="w-[120px]"
                        loading="lazy"
                      />
                      <p className="text-sm font-medium">
                        Không có thương hiệu nào phù hợp với từ khóa tìm kiếm.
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

export default Brand;
