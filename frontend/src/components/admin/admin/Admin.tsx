import { IoMdAddCircle } from "react-icons/io";
import { LiaEdit } from "react-icons/lia";
import { TbLock, TbLockOpen } from "react-icons/tb";
import { VscTrash } from "react-icons/vsc";
import toast from "react-hot-toast";
import { Link, useSearchParams } from "react-router-dom";
import { getApiErrorMessage } from "../../../api/httpClient";
import useDeleteUser from "../../../hooks/admin/useDeleteUser";
import useGetAdmins from "../../../hooks/admin/useGetAdmins";
import useUpdateStatusUser from "../../../hooks/admin/useUpdateStatusUser";
import useGetCurrentUser from "../../../hooks/useGetCurrentUser";
import {
  getRoleLabel,
  getStatusLabel,
  STAFF_ROLE_OPTIONS,
  USER_ROLE,
} from "../../../utils/auth";
import Image from "../../Image";
import Loading from "../../Loading";
import InputSearch from "../InputSearch";
import Pagination from "../Pagination";

function getRoleBadgeClass(role?: number): string {
  switch (role) {
    case USER_ROLE.ADMIN:
      return "bg-purple-50 text-purple-700 border-purple-200";
    case USER_ROLE.SALES_STAFF:
      return "bg-blue-50 text-blue-700 border-blue-200";
    case USER_ROLE.WAREHOUSE_STAFF:
      return "bg-amber-50 text-amber-800 border-amber-200";
    default:
      return "bg-gray-50 text-gray-700 border-gray-200";
  }
}

function Admin() {
  const [searchParams, setSearchParams] = useSearchParams();
  const statusFilter = searchParams.get("status") ?? "";
  const roleFilter = searchParams.get("role") ?? "";

  const { user: currentAdmin } = useGetCurrentUser("admin");
  const {
    admins,
    mutate,
    isLoading,
    totalPages,
    totalItems,
    currentPage,
    limit,
  } = useGetAdmins();
  const { deleteUser, isLoading: isLoadingDelete } = useDeleteUser();
  const { updateStatusUser, isLoading: isLoadingUpdate } =
    useUpdateStatusUser();

  const updateFilterParam = (key: "status" | "role", value: string) => {
    const next = new URLSearchParams(searchParams.toString());
    if (value === "") {
      next.delete(key);
    } else {
      next.set(key, value);
    }
    next.set("page", "1");
    setSearchParams(next);
  };

  const handleDelete = async (id: string, displayName: string) => {
    if (!id) return;

    if (id === currentAdmin?.id) {
      toast.error("Bạn không thể tự xóa tài khoản của chính mình.");
      return;
    }

    try {
      const confirmed = await deleteUser(id, displayName);
      if (confirmed) {
        await mutate();
      }
    } catch (err) {
      toast.error(getApiErrorMessage(err, "Không thể xóa tài khoản nhân viên."));
      await mutate();
    }
  };

  const handleUpdateStatus = async (
    id: string,
    targetStatus: number,
    displayName: string
  ) => {
    if (!id) return;

    if (id === currentAdmin?.id && targetStatus === 0) {
      toast.error("Bạn không thể tự khóa tài khoản của chính mình.");
      return;
    }

    try {
      const confirmed = await updateStatusUser(id, targetStatus, displayName);
      if (confirmed) {
        await mutate();
      }
    } catch (err) {
      toast.error(
        getApiErrorMessage(err, "Không thể cập nhật trạng thái tài khoản.")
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
              Nhân viên & Quản trị viên ({totalItems})
            </h2>
            <p className="text-xs text-gray-500 mt-0.5">
              Quản lý tài khoản Quản trị viên, Nhân viên bán hàng và Nhân viên
              kho của hệ thống Góc Bút.
            </p>
          </div>

          <Link
            to="/admin/add-admin"
            className="bg-[#C62028] hover:bg-[#a81a21] rounded-sm cursor-pointer text-[0.9rem] font-medium !flex px-4 py-2.5 items-center justify-center gap-1.5 text-white"
          >
            <IoMdAddCircle size={20} /> Thêm nhân viên
          </Link>
        </div>
      </div>

      <div className="bg-white w-full border-t border-gray-200">
        <div className="p-[1.2rem] flex flex-wrap items-center gap-3 justify-between border-b border-gray-100">
          <InputSearch placeholder="Tìm theo họ tên hoặc email..." />

          <div className="flex flex-wrap items-center gap-3">
            <div className="flex items-center gap-2">
              <label
                htmlFor="staff-role-filter"
                className="text-sm text-gray-600 font-medium"
              >
                Vai trò:
              </label>
              <select
                id="staff-role-filter"
                value={roleFilter}
                onChange={(e) => updateFilterParam("role", e.target.value)}
                className="border border-gray-300 rounded-sm px-3 py-1.5 text-sm outline-none focus:border-gray-500 bg-white"
              >
                <option value="">Tất cả vai trò</option>
                {STAFF_ROLE_OPTIONS.map((opt) => (
                  <option key={opt.code} value={opt.code}>
                    {opt.label}
                  </option>
                ))}
              </select>
            </div>

            <div className="flex items-center gap-2">
              <label
                htmlFor="staff-status-filter"
                className="text-sm text-gray-600 font-medium"
              >
                Trạng thái:
              </label>
              <select
                id="staff-status-filter"
                value={statusFilter}
                onChange={(e) => updateFilterParam("status", e.target.value)}
                className="border border-gray-300 rounded-sm px-3 py-1.5 text-sm outline-none focus:border-gray-500 bg-white"
              >
                <option value="">Tất cả trạng thái</option>
                <option value="1">Hoạt động</option>
                <option value="0">Bị khóa</option>
              </select>
            </div>
          </div>
        </div>

        <div className="w-full overflow-x-auto">
          <table className="min-w-[760px] w-full border-collapse text-[0.9rem]">
            <thead>
              <tr className="bg-[#E9EDF2] text-left text-gray-700">
                <th className="p-[1rem]">Họ tên</th>
                <th className="p-[1rem]">Email</th>
                <th className="p-[1rem]">Vai trò</th>
                <th className="p-[1rem]">Trạng thái</th>
                <th className="p-[1rem] text-center">Hành động</th>
              </tr>
            </thead>
            <tbody>
              {isLoading ? (
                <tr>
                  <td colSpan={5} className="w-full py-12">
                    <Loading height={60} size={42} color="#C62028" thickness={3} />
                  </td>
                </tr>
              ) : admins.length > 0 ? (
                admins.map((staff) => {
                  const isSelf = staff.id === currentAdmin?.id;
                  const isActive = staff.status === 1;
                  return (
                    <tr
                      key={staff.id}
                      className="border-b border-gray-100 hover:bg-[#f7f8fb]"
                    >
                      <td className="p-[1rem] font-semibold text-gray-800">
                        <div className="flex items-center gap-2">
                          <span>{staff.fullname}</span>
                          {isSelf && (
                            <span className="text-[0.7rem] font-semibold px-2 py-0.5 rounded-full bg-gray-100 text-gray-600 border border-gray-200">
                              Bạn
                            </span>
                          )}
                        </div>
                      </td>
                      <td className="p-[1rem] text-gray-600">{staff.email}</td>
                      <td className="p-[1rem]">
                        <span
                          className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold border ${getRoleBadgeClass(
                            staff.role
                          )}`}
                        >
                          {getRoleLabel(staff.role)}
                        </span>
                      </td>
                      <td className="p-[1rem]">
                        <span
                          className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold border ${
                            isActive
                              ? "bg-emerald-50 text-emerald-700 border-emerald-200"
                              : "bg-red-50 text-red-700 border-red-200"
                          }`}
                        >
                          {getStatusLabel(staff.status)}
                        </span>
                      </td>
                      <td className="p-[1rem]">
                        <div className="flex items-center justify-center gap-4">
                          <button
                            type="button"
                            disabled={isLoadingUpdate || isSelf}
                            title={
                              isSelf
                                ? "Không thể tự khóa tài khoản của chính mình"
                                : isActive
                                  ? "Khóa tài khoản"
                                  : "Mở khóa tài khoản"
                            }
                            aria-label={
                              isActive
                                ? `Khóa ${staff.fullname}`
                                : `Mở khóa ${staff.fullname}`
                            }
                            className="cursor-pointer disabled:opacity-35 disabled:cursor-not-allowed"
                            onClick={() =>
                              handleUpdateStatus(
                                staff.id || "",
                                isActive ? 0 : 1,
                                staff.fullname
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
                            to={`/admin/edit-admin/${staff.id}`}
                            title="Chỉnh sửa thông tin & vai trò"
                            aria-label={`Chỉnh sửa ${staff.fullname}`}
                          >
                            <LiaEdit size={22} className="text-[#076ffe] hover:text-blue-800" />
                          </Link>

                          <button
                            type="button"
                            disabled={isLoadingDelete || isSelf}
                            title={
                              isSelf
                                ? "Không thể tự xóa tài khoản của chính mình"
                                : "Xóa tài khoản"
                            }
                            aria-label={`Xóa ${staff.fullname}`}
                            className="cursor-pointer disabled:opacity-35 disabled:cursor-not-allowed"
                            onClick={() =>
                              handleDelete(staff.id || "", staff.fullname)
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
                  <td colSpan={5} className="w-full py-16 text-center">
                    <div className="flex flex-col justify-center items-center gap-3 text-gray-500">
                      <Image
                        source="/assets/notfound1.png"
                        alt="Không tìm thấy nhân viên"
                        className="w-[120px]"
                        loading="lazy"
                      />
                      <p className="text-sm font-medium">
                        Không có tài khoản nhân viên nào phù hợp với điều kiện
                        lọc.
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

export default Admin;
