import { useState } from "react";
import { Link } from "react-router-dom";
import { HiOutlineEyeOff, HiOutlineEye } from "react-icons/hi";
import Image from "../Image";
import useLogin from "../../hooks/useLogin";
import Overplay from "./Overplay";
import Loading from "../Loading";
import { validateEmail } from "../../utils/validateEmail";

interface AdminLoginErrors {
  email?: string;
  password?: string;
}

function LoginForm() {
  const { handleLogin, isLoading } = useLogin("admin");
  const [data, setData] = useState({ email: "", password: "" });
  const [errors, setErrors] = useState<AdminLoginErrors>({});
  const [showPassword, setShowPassword] = useState(false);

  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const { name, value } = e.target;
    setData((prev) => ({
      ...prev,
      [name]: name === "email" ? value.toLowerCase() : value,
    }));
    setErrors((prev) => ({ ...prev, [name]: undefined }));
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (isLoading) return;

    const nextErrors: AdminLoginErrors = {};
    if (!data.email.trim()) {
      nextErrors.email = "Vui lòng nhập email nhân viên.";
    } else if (!validateEmail(data.email.trim())) {
      nextErrors.email = "Email không đúng định dạng.";
    }
    if (!data.password) {
      nextErrors.password = "Vui lòng nhập mật khẩu.";
    }

    if (Object.keys(nextErrors).length > 0) {
      setErrors(nextErrors);
      return;
    }

    const ok = await handleLogin(data.email, data.password);
    if (ok) {
      setData({ email: "", password: "" });
    }
  };

  return (
    <>
      <section className="bg-[#F1F4F9] w-full min-h-screen flex items-center justify-center px-3 py-8">
        <div className="relative bg-white rounded-lg shadow-md border border-gray-200 max-w-[850px] w-full overflow-hidden">
          <div className="grid grid-cols-1 sm:grid-cols-2 items-center">
            <div className="w-full px-6 py-8 sm:px-8 sm:py-10 bg-white">
              <div className="text-center mb-6 space-y-1">
                <p className="text-xs font-semibold uppercase tracking-widest text-[#C62028]">
                  Góc Bút — Hệ thống quản trị
                </p>
                <h1 className="text-2xl font-bold uppercase text-gray-900">
                  Đăng nhập quản trị
                </h1>
                <p className="text-xs text-gray-500">
                  Dành cho Quản trị viên, Nhân viên bán hàng và Nhân viên kho
                </p>
              </div>

              <form className="space-y-4" onSubmit={handleSubmit} noValidate>
                <div className="space-y-1">
                  <label
                    htmlFor="admin-login-email"
                    className="block text-[0.9rem] font-medium text-gray-700"
                  >
                    Email <span className="text-red-500">*</span>
                  </label>
                  <input
                    id="admin-login-email"
                    type="email"
                    name="email"
                    value={data.email}
                    onChange={handleChange}
                    autoComplete="email"
                    className={`text-[0.9rem] block w-full px-3 py-2 outline-none border rounded-sm ${
                      errors.email
                        ? "border-red-500 focus:border-red-600"
                        : "border-gray-300 focus:border-gray-500"
                    }`}
                    placeholder="Nhập email nội bộ"
                    disabled={isLoading}
                    required
                  />
                  {errors.email && (
                    <p className="text-xs text-red-600">{errors.email}</p>
                  )}
                </div>

                <div className="space-y-1">
                  <label
                    htmlFor="admin-login-password"
                    className="block text-[0.9rem] font-medium text-gray-700"
                  >
                    Mật khẩu <span className="text-red-500">*</span>
                  </label>

                  <div className="relative">
                    <input
                      id="admin-login-password"
                      type={showPassword ? "text" : "password"}
                      name="password"
                      value={data.password}
                      onChange={handleChange}
                      autoComplete="current-password"
                      placeholder="Nhập mật khẩu"
                      className={`text-[0.9rem] block w-full px-3 pr-11 py-2 outline-none border rounded-sm ${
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

                <button
                  disabled={isLoading}
                  type="submit"
                  className="w-full bg-[#C62028] hover:bg-[#a91a21] disabled:opacity-60 text-[0.9rem] text-white focus:outline-none font-semibold rounded-sm px-5 py-2.5 text-center mt-2 transition-colors cursor-pointer"
                >
                  {isLoading ? "Đang đăng nhập..." : "Đăng nhập"}
                </button>

                <p className="text-center text-xs text-gray-500 pt-2">
                  <Link
                    to="/"
                    className="text-gray-700 underline hover:text-[#C62028]"
                  >
                    ← Quay về cửa hàng Góc Bút
                  </Link>
                </p>
              </form>
            </div>

            <div className="hidden sm:flex flex-col items-center justify-center border-l border-gray-200 bg-gray-50 h-full p-6 text-center gap-4">
              <Image
                source="/assets/urban.webp"
                alt="Góc Bút Quản trị"
                className="w-full max-w-[280px] object-contain"
                loading="eager"
              />
              <div className="space-y-1">
                <p className="text-sm font-semibold text-gray-800">
                  Cửa hàng văn phòng phẩm Góc Bút
                </p>
                <p className="text-xs text-gray-500">
                  Phân quyền tách biệt theo Quản trị, Bán hàng và Kho vận
                </p>
              </div>
            </div>
          </div>
        </div>
      </section>

      {isLoading && (
        <Overplay>
          <Loading height={0} size={50} color="white" thickness={6} />
          <h4 className="text-white mt-2">Đang xác thực tài khoản...</h4>
        </Overplay>
      )}
    </>
  );
}

export default LoginForm;
