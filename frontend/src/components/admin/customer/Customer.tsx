import { IoMdAddCircle } from "react-icons/io";
import { LiaEdit } from "react-icons/lia";
import { TbLock, TbLockOpen } from "react-icons/tb";
import { VscTrash } from "react-icons/vsc";
import toast from "react-hot-toast";
import { Link, useSearchParams } from "react-router-dom";
import { getApiErrorMessage } from "../../../api/httpClient";
import useDeleteUser from "../../../hooks/admin/useDeleteUser";
import useGetCustomers from "../../../hooks/admin/useGetCustomers";
import useUpdateStatusUser from "../../../hooks/admin/useUpdateStatusUser";
import { getStatusLabel } from "../../../utils/auth";
import Image from "../../Image";
import Loading from "../../Loading";
import InputSearch from "../InputSearch";
import Pagination from "../Pagination";

function Customer() {
  const [searchParams, setSearchParams] = useSearchParams();
  const statusFilter = searchParams.get("status") ?? "";

  const {
    customers,
    mutate,
    isLoading,
    totalPages,
    totalItems,
    currentPage,
    limit,
  } = useGetCustomers();
  const { deleteUser, isLoading: isLoadingDelete } = useDeleteUser();
  const { updateStatusUser, isLoading: isLoadingUpdate } =
    useUpdateStatusUser();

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
      const confirmed = await deleteUser(id, displayName);
      if (confirmed) {
        await mutate();
      }
    } catch (err) {
      toast.error(getApiErrorMessage(err, "Không thể xóa khách hàng."));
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
      const confirmed = await updateStatusUser(id, targetStatus, displayName);
      if (confirmed) {
        await mutate();
      }
    } catch (err) {
      toast.error(
        getApiErrorMessage(err, "Không thể cập nhật trạng thái khách hàng.")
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
              Quản lý khách hàng ({totalItems})
            </h2>
            <p className="text-xs text-gray-500 mt-0.5">
              Tìm kiếm, lọc trạng thái, thêm mới, khóa/mở khóa hoặc xóa tài
              khoản khách hàng chưa phát sinh đơn hàng.
            </p>
          </div>

          <Link
            to="/admin/add-customer"
            className="bg-[#C62028] hover:bg-[#a81a21] rounded-sm cursor-pointer text-[0.9rem] font-medium !flex px-4 py-2.5 items-center justify-center gap-1.5 text-white"
          >
            <IoMdAddCircle size={20} /> Thêm khách hàng
          </Link>
        </div>
      </div>

      <div className="bg-white w-full border-t border-gray-200">
        <div className="p-[1.2rem] flex flex-wrap items-center gap-3 justify-between border-b border-gray-100">
          <InputSearch placeholder="Tìm theo họ tên hoặc email..." />

          <div className="flex flex-wrap items-center gap-2">
            <label
              htmlFor="customer-status-filter"
              className="text-sm text-gray-600 font-medium"
            >
              Trạng thái:
            </label>
            <select
              id="customer-status-filter"
              value={statusFilter}
              onChange={(e) => handleStatusFilterChange(e.target.value)}
              className="border border-gray-300 rounded-sm px-3 py-1.5 text-sm outline-none focus:border-gray-500 bg-white"
            >
              <option value="">Tất cả trạng thái</option>
              <option value="1">Hoạt động</option>
              <option value="0">Bị khóa</option>
            </select>
          </div>
        </div>

        <div className="w-full overflow-x-auto">
          <table className="min-w-[680px] w-full border-collapse text-[0.9rem]">
            <thead>
              <tr className="bg-[#E9EDF2] text-left text-gray-700">
                <th className="p-[1rem]">Họ tên</th>
                <th className="p-[1rem]">Email</th>
                <th className="p-[1rem]">Trạng thái</th>
                <th className="p-[1rem] text-center">Hành động</th>
              </tr>
            </thead>
            <tbody>
              {isLoading ? (
                <tr>
                  <td colSpan={4} className="w-full py-12">
                    <Loading height={60} size={42} color="#C62028" thickness={3} />
                  </td>
                </tr>
              ) : customers.length > 0 ? (
                customers.map((customer) => {
                  const isActive = customer.status === 1;
                  return (
                    <tr
                      key={customer.id}
                      className="border-b border-gray-100 hover:bg-[#f7f8fb]"
                    >
                      <td className="p-[1rem] font-semibold text-gray-800">
                        {customer.fullname}
                      </td>
                      <td className="p-[1rem] text-gray-600">{customer.email}</td>
                      <td className="p-[1rem]">
                        <span
                          className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold border ${
                            isActive
                              ? "bg-emerald-50 text-emerald-700 border-emerald-200"
                              : "bg-red-50 text-red-700 border-red-200"
                          }`}
                        >
                          {getStatusLabel(customer.status)}
                        </span>
                      </td>
                      <td className="p-[1rem]">
                        <div className="flex items-center justify-center gap-4">
                          <button
                            type="button"
                            disabled={isLoadingUpdate}
                            title={isActive ? "Khóa tài khoản" : "Mở khóa tài khoản"}
                            aria-label={
                              isActive
                                ? `Khóa ${customer.fullname}`
                                : `Mở khóa ${customer.fullname}`
                            }
                            className="cursor-pointer disabled:opacity-50"
                            onClick={() =>
                              handleUpdateStatus(
                                customer.id || "",
                                isActive ? 0 : 1,
                                customer.fullname
                              )
                            }
                          >
                            {isActive ? (
                              <TbLock size={21} className="text-amber-600 hover:text-amber-700" />
                            ) : (
                              <TbLockOpen
                                size={21}
                                className="text-emerald-600 hover:text-emerald-700"
                              />
                            )}
                          </button>

                          <Link
                            to={`/admin/edit-customer/${customer.id}`}
                            title="Chỉnh sửa thông tin"
                            aria-label={`Chỉnh sửa ${customer.fullname}`}
                          >
                            <LiaEdit size={22} className="text-[#076ffe] hover:text-blue-800" />
                          </Link>

                          <button
                            type="button"
                            disabled={isLoadingDelete}
                            title="Xóa tài khoản"
                            aria-label={`Xóa ${customer.fullname}`}
                            className="cursor-pointer disabled:opacity-50"
                            onClick={() =>
                              handleDelete(customer.id || "", customer.fullname)
                            }
                          >
                            <VscTrash size={21} className="text-[#d9534f] hover:text-red-700" />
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
                        alt="Không tìm thấy khách hàng"
                        className="w-[120px]"
                        loading="lazy"
                      />
                      <p className="text-sm font-medium">
                        Không có khách hàng nào phù hợp với điều kiện lọc.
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

export default Customer;
