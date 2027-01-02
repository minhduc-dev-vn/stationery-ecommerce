import { useEffect, useState } from "react";
import toast from "react-hot-toast";
import { Link, useNavigate, useParams } from "react-router-dom";
import { getApiErrorMessage } from "../../../api/httpClient";
import useGetUser from "../../../hooks/admin/useGetUser";
import useUpdateUser from "../../../hooks/admin/useUpdateUser";
import useGetCurrentUser from "../../../hooks/useGetCurrentUser";
import { STAFF_ROLE_OPTIONS, USER_ROLE } from "../../../utils/auth";
import { validateEmail } from "../../../utils/validateEmail";
import Loading from "../../Loading";

interface FormErrors {
  fullname?: string;
  email?: string;
  role?: string;
  status?: string;
  password?: string;
}

function EditAdmin() {
  const navigate = useNavigate();
  const { id } = useParams();

  const { user: currentAdmin, mutate: mutateCurrentAdmin } =
    useGetCurrentUser("admin");
  const { user, isLoading, mutate } = useGetUser(id);
  const { updateUser, isLoading: isLoadingUpdate } = useUpdateUser(id || "");

  const [data, setData] = useState({
    fullname: "",
    email: "",
    password: "",
    role: "",
    status: "1",
  });
  const [errors, setErrors] = useState<FormErrors>({});

  const isSelf = Boolean(user?.id && currentAdmin?.id && user.id === currentAdmin.id);

  useEffect(() => {
    if (isLoading) return;

    if (!user || user.role === USER_ROLE.CUSTOMER) {
      toast.error("Không tìm thấy tài khoản nhân viên hoặc quản trị viên.");
      navigate("/admin/admins", { replace: true });
      return;
    }

    setData({
      fullname: user.fullname || "",
      email: user.email || "",
      password: "",
      role: user.role !== undefined ? user.role.toString() : "",
      status: user.status !== undefined ? user.status.toString() : "1",
    });
  }, [isLoading, user, navigate]);

  const handleChange = (
    e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement>
  ) => {
    const { name, value } = e.target;
    setData((prev) => ({
      ...prev,
      [name]: name === "email" ? value.toLowerCase() : value,
    }));
    setErrors((prev) => ({ ...prev, [name]: undefined }));
  };

  const validateForm = (): boolean => {
    const nextErrors: FormErrors = {};
    const fullname = data.fullname.trim().replace(/\s+/g, " ");
    const email = data.email.trim().toLowerCase();

    if (!fullname) {
      nextErrors.fullname = "Vui lòng nhập họ tên nhân viên.";
    } else if (fullname.length > 50) {
      nextErrors.fullname = "Họ tên không được vượt quá 50 ký tự.";
    }

    if (!email) {
      nextErrors.email = "Vui lòng nhập email.";
    } else if (!validateEmail(email) || email.length > 100) {
      nextErrors.email = "Email không đúng định dạng.";
    }

    const parsedRole = Number(data.role);
    const validRoleCodes = STAFF_ROLE_OPTIONS.map((o) => o.code as number);
    if (data.role === "" || !validRoleCodes.includes(parsedRole)) {
      nextErrors.role = "Vui lòng chọn vai trò hợp lệ.";
    } else if (isSelf && parsedRole !== USER_ROLE.ADMIN) {
      nextErrors.role =
        "Bạn không thể tự hạ quyền tài khoản quản trị viên của chính mình.";
    }

    if (data.status !== "0" && data.status !== "1") {
      nextErrors.status = "Vui lòng chọn trạng thái hợp lệ.";
    } else if (isSelf && data.status === "0") {
      nextErrors.status = "Bạn không thể tự khóa tài khoản của chính mình.";
    }

    if (!isSelf && data.password && data.password.length < 6) {
      nextErrors.password = "Mật khẩu đặt lại phải có ít nhất 6 ký tự.";
    }

    setErrors(nextErrors);
    return Object.keys(nextErrors).length === 0;
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (isLoadingUpdate || !validateForm()) return;

    try {
      const payload = {
        fullname: data.fullname.trim().replace(/\s+/g, " "),
        email: data.email.trim().toLowerCase(),
        role: Number(data.role),
        status: Number(data.status),
        ...(!isSelf && data.password ? { password: data.password } : {}),
      };
      const updated = await updateUser(payload);

      setData((prev) => ({ ...prev, password: "" }));
      await mutate();
      if (isSelf && updated) {
        await mutateCurrentAdmin(updated, { revalidate: false });
      }
      navigate("/admin/admins");
    } catch (err) {
      const msg = getApiErrorMessage(err, "Không thể cập nhật tài khoản.");
      if (msg.toLowerCase().includes("email")) {
        setErrors((prev) => ({ ...prev, email: msg }));
      }
      toast.error(msg);
      await mutate();
    }
  };

  if (isLoading && !user) {
    return (
      <div className="py-[40px] flex justify-center bg-[#F1F4F9] min-h-[calc(100vh-65px)]">
        <Loading height={0} size={42} color="#C62028" thickness={4} />
      </div>
    );
  }

  return (
    <div className="py-[25px] sm:px-[25px] px-[15px] bg-[#F1F4F9] min-h-[calc(100vh-65px)]">
      <form
        className="flex flex-col gap-6 w-full max-w-3xl"
        onSubmit={handleSubmit}
        noValidate
      >
        <div>
          <h2 className="text-xl font-bold text-[#4a4d55]">
            Chỉnh sửa nhân viên / quản trị viên
          </h2>
          <p className="text-xs text-gray-500 mt-1">
            Cập nhật thông tin, thay đổi vai trò nhân sự hoặc trạng thái hoạt
            động của tài khoản.
          </p>
        </div>

        <div className="md:p-[25px] p-[16px] bg-white rounded-md border border-gray-200 flex flex-col gap-[18px] w-full">
          <h5 className="font-bold text-[#4a4d55] border-b border-gray-100 pb-2">
            Thông tin tài khoản
          </h5>

          {isSelf && (
            <div className="rounded-sm border border-amber-200 bg-amber-50 px-3.5 py-2.5 text-xs text-amber-800">
              Bạn đang xem tài khoản quản trị viên của chính mình. Để bảo toàn
              quyền quản trị, hệ thống không cho phép tự hạ quyền hoặc tự khóa
              tài khoản này.
            </div>
          )}

          <div className="flex flex-col gap-1">
            <label
              htmlFor="edit-admin-fullname"
              className="text-[0.9rem] font-medium text-gray-700"
            >
              Họ và tên <span className="text-red-500">*</span>
            </label>
            <input
              id="edit-admin-fullname"
              type="text"
              name="fullname"
              maxLength={50}
              value={data.fullname}
              onChange={handleChange}
              className={`border p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm ${
                errors.fullname
                  ? "border-red-500"
                  : "border-gray-300 focus:border-gray-500"
              }`}
            />
            {errors.fullname && (
              <p className="text-xs text-red-600">{errors.fullname}</p>
            )}
          </div>

          <div className="flex flex-col gap-1">
            <label
              htmlFor="edit-admin-email"
              className="text-[0.9rem] font-medium text-gray-700"
            >
              Email <span className="text-red-500">*</span>
            </label>
            <input
              id="edit-admin-email"
              type="email"
              name="email"
              maxLength={100}
              value={data.email}
              onChange={handleChange}
              className={`border p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm ${
                errors.email
                  ? "border-red-500"
                  : "border-gray-300 focus:border-gray-500"
              }`}
            />
            {errors.email && (
              <p className="text-xs text-red-600">{errors.email}</p>
            )}
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div className="flex flex-col gap-1">
              <label
                htmlFor="edit-admin-role"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Vai trò <span className="text-red-500">*</span>
              </label>
              <select
                id="edit-admin-role"
                name="role"
                value={data.role}
                disabled={isSelf}
                onChange={handleChange}
                className={`border p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm ${
                  isSelf
                    ? "bg-gray-50 text-gray-500 border-gray-200 cursor-not-allowed"
                    : errors.role
                      ? "border-red-500 bg-white"
                      : "border-gray-300 focus:border-gray-500 bg-white"
                }`}
              >
                <option value="">Chọn vai trò</option>
                {STAFF_ROLE_OPTIONS.map((opt) => (
                  <option key={opt.code} value={opt.code}>
                    {opt.label}
                  </option>
                ))}
              </select>
              {errors.role && (
                <p className="text-xs text-red-600">{errors.role}</p>
              )}
            </div>

            <div className="flex flex-col gap-1">
              <label
                htmlFor="edit-admin-status"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Trạng thái <span className="text-red-500">*</span>
              </label>
              <select
                id="edit-admin-status"
                name="status"
                value={data.status}
                disabled={isSelf}
                onChange={handleChange}
                className={`border p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm ${
                  isSelf
                    ? "bg-gray-50 text-gray-500 border-gray-200 cursor-not-allowed"
                    : errors.status
                      ? "border-red-500 bg-white"
                      : "border-gray-300 focus:border-gray-500 bg-white"
                }`}
              >
                <option value="1">Hoạt động</option>
                <option value="0">Bị khóa</option>
              </select>
              {errors.status && (
                <p className="text-xs text-red-600">{errors.status}</p>
              )}
            </div>
          </div>

          {isSelf ? (
            <div className="rounded-sm border border-blue-200 bg-blue-50 px-3.5 py-2.5 text-xs text-blue-800">
              Để bảo mật, bạn không thể tự đặt lại mật khẩu tại trang quản trị.
              Vui lòng sử dụng mục <strong>Đổi mật khẩu</strong> trong{" "}
              <Link
                to="/admin/account"
                className="underline font-semibold hover:text-blue-950"
              >
                Trang thông tin cá nhân
              </Link>
              .
            </div>
          ) : (
            <div className="flex flex-col gap-1">
              <label
                htmlFor="edit-admin-password"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Đặt lại mật khẩu mới (tùy chọn)
              </label>
              <input
                id="edit-admin-password"
                type="password"
                name="password"
                autoComplete="new-password"
                value={data.password}
                onChange={handleChange}
                placeholder="Để trống nếu giữ nguyên mật khẩu hiện tại"
                className={`border p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm ${
                  errors.password
                    ? "border-red-500"
                    : "border-gray-300 focus:border-gray-500"
                }`}
              />
              {errors.password && (
                <p className="text-xs text-red-600">{errors.password}</p>
              )}
            </div>
          )}
        </div>

        <div className="flex justify-start gap-4">
          <button
            type="submit"
            disabled={isLoadingUpdate}
            className="px-5 py-2 bg-[#C62028] hover:bg-[#a81a21] text-white text-[0.9rem] font-medium rounded-sm cursor-pointer disabled:opacity-60"
          >
            {isLoadingUpdate ? "Đang cập nhật..." : "Lưu thay đổi"}
          </button>
          <Link
            to="/admin/admins"
            className="px-5 py-2 bg-gray-500 hover:bg-gray-600 text-white text-[0.9rem] font-medium rounded-sm"
          >
            Quay lại
          </Link>
        </div>
      </form>
    </div>
  );
}

export default EditAdmin;
