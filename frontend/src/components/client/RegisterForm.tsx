import { useState } from "react";
import { HiOutlineEye, HiOutlineEyeOff } from "react-icons/hi";
import { Link, useNavigate } from "react-router-dom";
import toast from "react-hot-toast";
import { getApiErrorMessage } from "../../api/httpClient";
import { validateEmail } from "../../utils/validateEmail";
import useRegister from "../../hooks/client/useRegister";
import Overplay from "./Overplay";
import Loading from "../Loading";

interface RegisterErrors {
  fullname?: string;
  email?: string;
  password?: string;
  confirmPassword?: string;
  general?: string;
}

function RegisterForm() {
  const navigate = useNavigate();
  const { handleRegister, isLoading } = useRegister();

  const [data, setData] = useState({
    fullname: "",
    email: "",
    password: "",
    confirmPassword: "",
  });
  const [errors, setErrors] = useState<RegisterErrors>({});
  const [showPassword, setShowPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);

  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const { name, value } = e.target;
    setData((prev) => ({
      ...prev,
      [name]: name === "email" ? value.toLowerCase() : value,
    }));
    setErrors((prev) => ({ ...prev, [name]: undefined, general: undefined }));
  };

  const validateForm = (): RegisterErrors => {
    const nextErrors: RegisterErrors = {};
    const fullname = data.fullname.trim();
    const email = data.email.trim().toLowerCase();

    if (!fullname) {
      nextErrors.fullname = "Vui lòng nhập họ và tên.";
    } else if (fullname.length > 50) {
      nextErrors.fullname = "Họ và tên không được vượt quá 50 ký tự.";
    }

    if (!email) {
      nextErrors.email = "Vui lòng nhập địa chỉ email.";
    } else if (!validateEmail(email) || email.length > 100) {
      nextErrors.email = "Email không đúng định dạng.";
    }

    if (!data.password) {
      nextErrors.password = "Vui lòng nhập mật khẩu.";
    } else if (data.password.length < 6) {
      nextErrors.password = "Mật khẩu phải có ít nhất 6 ký tự.";
    }

    if (!data.confirmPassword) {
      nextErrors.confirmPassword = "Vui lòng xác nhận lại mật khẩu.";
    } else if (data.confirmPassword !== data.password) {
      nextErrors.confirmPassword = "Mật khẩu xác nhận không khớp.";
    }

    return nextErrors;
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (isLoading) return;

    const validationErrors = validateForm();
    if (Object.keys(validationErrors).length > 0) {
      setErrors(validationErrors);
      return;
    }

    try {
      await handleRegister({
        fullname: data.fullname.trim(),
        email: data.email.trim().toLowerCase(),
        password: data.password,
      });

      setData({
        fullname: "",
        email: "",
        password: "",
        confirmPassword: "",
      });
      setErrors({});
      navigate("/login", { replace: true });
    } catch (err: unknown) {
      const msg = getApiErrorMessage(err, "Đăng ký tài khoản thất bại.");
      if (msg.toLowerCase().includes("email")) {
        setErrors({ email: msg });
      } else {
        setErrors({ general: msg });
      }
      toast.error(msg);
    }
  };

  return (
    <>
      <section className="my-10 sm:my-14 px-4">
        <div className="mx-auto w-full max-w-[1200px]">
          <div className="flex items-center justify-center">
            <div className="max-w-md w-full bg-white border border-gray-200 rounded-md shadow-xs p-6 sm:p-8">
              <div className="text-center mb-6 space-y-1">
                <p className="text-xs font-semibold uppercase tracking-widest text-[#C62028]">
                  Góc Bút — Văn phòng phẩm
                </p>
                <h2 className="text-xl font-bold uppercase text-gray-900">
                  Đăng ký tài khoản
                </h2>
                <p className="text-xs text-gray-500">
                  Tạo tài khoản khách hàng để mua sắm và theo dõi đơn hàng
                </p>
              </div>

              {errors.general && (
                <div
                  role="alert"
                  className="mb-4 rounded-sm border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700"
                >
                  {errors.general}
                </div>
              )}

              <form className="space-y-4" onSubmit={handleSubmit} noValidate>
                <div className="space-y-1">
                  <label
                    htmlFor="register-fullname"
                    className="block text-[0.9rem] font-medium text-gray-700"
                  >
                    Họ và tên <span className="text-red-500">*</span>
                  </label>
                  <input
                    id="register-fullname"
                    type="text"
                    name="fullname"
                    value={data.fullname}
                    onChange={handleChange}
                    maxLength={50}
                    autoComplete="name"
                    className={`text-[0.9rem] block w-full px-3 py-2 border rounded-sm outline-none ${
                      errors.fullname
                        ? "border-red-500 focus:border-red-600"
                        : "border-gray-300 focus:border-gray-500"
                    }`}
                    placeholder="Ví dụ: Nguyễn Minh An"
                    disabled={isLoading}
                    required
                  />
                  {errors.fullname && (
                    <p className="text-xs text-red-600">{errors.fullname}</p>
                  )}
                </div>

                <div className="space-y-1">
                  <label
                    htmlFor="register-email"
                    className="block text-[0.9rem] font-medium text-gray-700"
                  >
                    Email <span className="text-red-500">*</span>
                  </label>
                  <input
                    id="register-email"
                    type="email"
                    name="email"
                    value={data.email}
                    onChange={handleChange}
                    maxLength={100}
                    autoComplete="email"
                    className={`text-[0.9rem] block w-full px-3 py-2 border rounded-sm outline-none ${
                      errors.email
                        ? "border-red-500 focus:border-red-600"
                        : "border-gray-300 focus:border-gray-500"
                    }`}
                    placeholder="Nhập địa chỉ email"
                    disabled={isLoading}
                    required
                  />
                  {errors.email && (
                    <p className="text-xs text-red-600">{errors.email}</p>
                  )}
                </div>

                <div className="space-y-1">
                  <label
                    htmlFor="register-password"
                    className="block text-[0.9rem] font-medium text-gray-700"
                  >
                    Mật khẩu <span className="text-red-500">*</span>
                  </label>
                  <div className="relative">
                    <input
                      id="register-password"
                      type={showPassword ? "text" : "password"}
                      name="password"
                      value={data.password}
                      onChange={handleChange}
                      autoComplete="new-password"
                      placeholder="Tối thiểu 6 ký tự"
                      className={`text-[0.9rem] block w-full px-3 pr-11 py-2 border rounded-sm outline-none ${
                        errors.password
                          ? "border-red-500 focus:border-red-600"
                          : "border-gray-300 focus:border-gray-500"
                      }`}
                      disabled={isLoading}
                      required
                    />
                    <button
                      type="button"
                      aria-label={showPassword ? "Ẩn mật khẩu" : "Hiện mật khẩu"}
                      className="absolute right-3 top-1/2 -translate-y-1/2 text-gray-500"
                      onClick={() => setShowPassword((prev) => !prev)}
                    >
                      {showPassword ? (
                        <HiOutlineEyeOff size={20} />
                      ) : (
                        <HiOutlineEye size={20} />
                      )}
                    </button>
                  </div>
                  {errors.password && (
                    <p className="text-xs text-red-600">{errors.password}</p>
                  )}
                </div>

                <div className="space-y-1">
                  <label
                    htmlFor="register-confirm-password"
                    className="block text-[0.9rem] font-medium text-gray-700"
                  >
                    Xác nhận mật khẩu <span className="text-red-500">*</span>
                  </label>
                  <div className="relative">
                    <input
                      id="register-confirm-password"
                      type={showConfirmPassword ? "text" : "password"}
                      name="confirmPassword"
                      value={data.confirmPassword}
                      onChange={handleChange}
                      autoComplete="new-password"
                      placeholder="Nhập lại mật khẩu"
                      className={`text-[0.9rem] block w-full px-3 pr-11 py-2 border rounded-sm outline-none ${
                        errors.confirmPassword
                          ? "border-red-500 focus:border-red-600"
                          : "border-gray-300 focus:border-gray-500"
                      }`}
                      disabled={isLoading}
                      required
                    />
                    <button
                      type="button"
                      aria-label={
                        showConfirmPassword
                          ? "Ẩn mật khẩu xác nhận"
                          : "Hiện mật khẩu xác nhận"
                      }
                      className="absolute right-3 top-1/2 -translate-y-1/2 text-gray-500"
                      onClick={() => setShowConfirmPassword((prev) => !prev)}
                    >
                      {showConfirmPassword ? (
                        <HiOutlineEyeOff size={20} />
                      ) : (
                        <HiOutlineEye size={20} />
                      )}
                    </button>
                  </div>
                  {errors.confirmPassword && (
                    <p className="text-xs text-red-600">
                      {errors.confirmPassword}
                    </p>
                  )}
                </div>

                <button
                  disabled={isLoading}
                  type="submit"
                  className="w-full bg-[#C62028] hover:bg-[#a91a21] disabled:opacity-60 text-white focus:outline-none font-semibold rounded-sm text-[0.9rem] px-5 py-2.5 text-center transition-colors cursor-pointer"
                >
                  {isLoading ? "Đang đăng ký..." : "Đăng ký"}
                </button>

                <p className="flex text-sm text-gray-700 gap-1.5 justify-center font-medium pt-1">
                  Bạn đã có tài khoản?
                  <Link
                    to="/login"
                    className="text-[#C62028] hover:underline font-semibold"
                  >
                    Đăng nhập
                  </Link>
                </p>
              </form>
            </div>
          </div>
        </div>
      </section>

      {isLoading && (
        <Overplay IndexForZ={50}>
          <Loading height={0} size={50} color="white" thickness={6} />
          <h4 className="text-white mt-2">Đang tạo tài khoản...</h4>
        </Overplay>
      )}
    </>
  );
}

export default RegisterForm;
