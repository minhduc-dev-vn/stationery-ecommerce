import { useState } from "react";
import toast from "react-hot-toast";
import { Link, useNavigate } from "react-router-dom";
import { getApiErrorMessage } from "../../../api/httpClient";
import useAddUser from "../../../hooks/admin/useAddUser";
import { STAFF_ROLE_OPTIONS } from "../../../utils/auth";
import { validateEmail } from "../../../utils/validateEmail";

interface FormErrors {
  fullname?: string;
  email?: string;
  role?: string;
  password?: string;
  confirmPassword?: string;
}

function AddAdmin() {
  const navigate = useNavigate();
  const { addUser, isLoading } = useAddUser();

  const [data, setData] = useState({
    fullname: "",
    email: "",
    role: "",
    password: "",
    confirmPassword: "",
  });
  const [errors, setErrors] = useState<FormErrors>({});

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
      nextErrors.role = "Vui lòng chọn vai trò nhân viên hợp lệ.";
    }

    if (!data.password) {
      nextErrors.password = "Vui lòng nhập mật khẩu.";
    } else if (data.password.length < 6) {
      nextErrors.password = "Mật khẩu phải có ít nhất 6 ký tự.";
    }

    if (!data.confirmPassword) {
      nextErrors.confirmPassword = "Vui lòng xác nhận mật khẩu.";
    } else if (data.confirmPassword !== data.password) {
      nextErrors.confirmPassword = "Xác nhận mật khẩu không khớp.";
    }

    setErrors(nextErrors);
    return Object.keys(nextErrors).length === 0;
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (isLoading || !validateForm()) return;

    try {
      await addUser({
        fullname: data.fullname.trim().replace(/\s+/g, " "),
        email: data.email.trim().toLowerCase(),
        password: data.password,
        role: Number(data.role),
        status: 1,
      });
      navigate("/admin/admins");
    } catch (err) {
      const msg = getApiErrorMessage(err, "Không thể thêm tài khoản nhân viên.");
      if (msg.toLowerCase().includes("email")) {
        setErrors((prev) => ({ ...prev, email: msg }));
      }
      toast.error(msg);
    }
  };

  return (
    <div className="py-[25px] sm:px-[25px] px-[15px] bg-[#F1F4F9] min-h-[calc(100vh-65px)]">
      <form
        className="flex flex-col gap-6 w-full max-w-3xl"
        onSubmit={handleSubmit}
        noValidate
      >
        <div>
          <h2 className="text-xl font-bold text-[#4a4d55]">
            Thêm nhân viên / quản trị viên
          </h2>
          <p className="text-xs text-gray-500 mt-1">
            Tạo tài khoản mới cho Quản trị viên, Nhân viên bán hàng hoặc Nhân
            viên kho.
          </p>
        </div>

        <div className="md:p-[25px] p-[16px] bg-white rounded-md border border-gray-200 flex flex-col gap-[18px] w-full">
          <h5 className="font-bold text-[#4a4d55] border-b border-gray-100 pb-2">
            Thông tin tài khoản nhân sự
          </h5>

          <div className="flex flex-col gap-1">
            <label
              htmlFor="add-admin-fullname"
              className="text-[0.9rem] font-medium text-gray-700"
            >
              Họ và tên <span className="text-red-500">*</span>
            </label>
            <input
              id="add-admin-fullname"
              type="text"
              name="fullname"
              maxLength={50}
              value={data.fullname}
              onChange={handleChange}
              placeholder="Ví dụ: Trần Minh Quân"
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

          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div className="flex flex-col gap-1">
              <label
                htmlFor="add-admin-email"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Email <span className="text-red-500">*</span>
              </label>
              <input
                id="add-admin-email"
                type="email"
                name="email"
                maxLength={100}
                value={data.email}
                onChange={handleChange}
                placeholder="nhanvien@gocbut.vn"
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

            <div className="flex flex-col gap-1">
              <label
                htmlFor="add-admin-role"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Vai trò <span className="text-red-500">*</span>
              </label>
              <select
                id="add-admin-role"
                name="role"
                value={data.role}
                onChange={handleChange}
                className={`border p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm bg-white ${
                  errors.role
                    ? "border-red-500"
                    : "border-gray-300 focus:border-gray-500"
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
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div className="flex flex-col gap-1">
              <label
                htmlFor="add-admin-password"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Mật khẩu <span className="text-red-500">*</span>
              </label>
              <input
                id="add-admin-password"
                type="password"
                name="password"
                autoComplete="new-password"
                value={data.password}
                onChange={handleChange}
                placeholder="Tối thiểu 6 ký tự"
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

            <div className="flex flex-col gap-1">
              <label
                htmlFor="add-admin-confirm-password"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Xác nhận mật khẩu <span className="text-red-500">*</span>
              </label>
              <input
                id="add-admin-confirm-password"
                type="password"
                name="confirmPassword"
                autoComplete="new-password"
                value={data.confirmPassword}
                onChange={handleChange}
                placeholder="Nhập lại mật khẩu"
                className={`border p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm ${
                  errors.confirmPassword
                    ? "border-red-500"
                    : "border-gray-300 focus:border-gray-500"
                }`}
              />
              {errors.confirmPassword && (
                <p className="text-xs text-red-600">{errors.confirmPassword}</p>
              )}
            </div>
          </div>
        </div>

        <div className="flex justify-start gap-4">
          <button
            type="submit"
            disabled={isLoading}
            className="px-5 py-2 bg-[#C62028] hover:bg-[#a81a21] text-white text-[0.9rem] font-medium rounded-sm cursor-pointer disabled:opacity-60"
          >
            {isLoading ? "Đang thêm..." : "Thêm nhân viên"}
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

export default AddAdmin;
