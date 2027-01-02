import { useState } from "react";
import toast from "react-hot-toast";
import { Link, useNavigate } from "react-router-dom";
import { getApiErrorMessage } from "../../../api/httpClient";
import useAddUser from "../../../hooks/admin/useAddUser";
import { USER_ROLE } from "../../../utils/auth";
import { validateEmail } from "../../../utils/validateEmail";

interface FormErrors {
  fullname?: string;
  email?: string;
  password?: string;
  confirmPassword?: string;
}

function AddCustomer() {
  const navigate = useNavigate();
  const [data, setData] = useState({
    fullname: "",
    email: "",
    password: "",
    confirmPassword: "",
  });
  const [errors, setErrors] = useState<FormErrors>({});

  const { addUser, isLoading } = useAddUser();

  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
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
      nextErrors.fullname = "Vui lòng nhập họ tên khách hàng.";
    } else if (fullname.length > 50) {
      nextErrors.fullname = "Họ tên không được vượt quá 50 ký tự.";
    }

    if (!email) {
      nextErrors.email = "Vui lòng nhập email.";
    } else if (!validateEmail(email) || email.length > 100) {
      nextErrors.email = "Email không đúng định dạng.";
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
        role: USER_ROLE.CUSTOMER,
        status: 1,
      });
      navigate("/admin/customers");
    } catch (err) {
      const msg = getApiErrorMessage(err, "Không thể thêm khách hàng.");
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
          <h2 className="text-xl font-bold text-[#4a4d55]">Thêm khách hàng</h2>
          <p className="text-xs text-gray-500 mt-1">
            Tài khoản tạo tại đây luôn có vai trò mặc định là Khách hàng.
          </p>
        </div>

        <div className="md:p-[25px] p-[16px] bg-white rounded-md border border-gray-200 flex flex-col gap-[18px] w-full">
          <h5 className="font-bold text-[#4a4d55] border-b border-gray-100 pb-2">
            Thông tin tài khoản khách hàng
          </h5>

          <div className="flex flex-col gap-1">
            <label
              htmlFor="add-customer-fullname"
              className="text-[0.9rem] font-medium text-gray-700"
            >
              Họ và tên <span className="text-red-500">*</span>
            </label>
            <input
              id="add-customer-fullname"
              type="text"
              name="fullname"
              maxLength={50}
              value={data.fullname}
              onChange={handleChange}
              placeholder="Ví dụ: Nguyễn Văn An"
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
              htmlFor="add-customer-email"
              className="text-[0.9rem] font-medium text-gray-700"
            >
              Email <span className="text-red-500">*</span>
            </label>
            <input
              id="add-customer-email"
              type="email"
              name="email"
              maxLength={100}
              value={data.email}
              onChange={handleChange}
              placeholder="khachhang@example.com"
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
                htmlFor="add-customer-password"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Mật khẩu <span className="text-red-500">*</span>
              </label>
              <input
                id="add-customer-password"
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
                htmlFor="add-customer-confirm-password"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Xác nhận mật khẩu <span className="text-red-500">*</span>
              </label>
              <input
                id="add-customer-confirm-password"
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

          <div className="flex flex-col gap-1">
            <label className="text-[0.9rem] font-medium text-gray-700">
              Vai trò
            </label>
            <input
              type="text"
              value="Khách hàng"
              readOnly
              className="border border-gray-200 bg-gray-50 text-gray-600 p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm cursor-not-allowed"
            />
          </div>
        </div>

        <div className="flex justify-start gap-4">
          <button
            disabled={isLoading}
            type="submit"
            className="px-5 py-2 bg-[#C62028] hover:bg-[#a81a21] text-white text-[0.9rem] font-medium rounded-sm cursor-pointer disabled:opacity-60"
          >
            {isLoading ? "Đang thêm..." : "Thêm khách hàng"}
          </button>

          <Link
            to="/admin/customers"
            className="px-5 py-2 bg-gray-500 hover:bg-gray-600 text-white text-[0.9rem] font-medium rounded-sm"
          >
            Quay lại
          </Link>
        </div>
      </form>
    </div>
  );
}

export default AddCustomer;
