import React, { useState } from "react";
import { Link } from "react-router-dom";
import { HiOutlineEyeOff, HiOutlineEye } from "react-icons/hi";
import Overplay from "./Overplay";
import Loading from "../Loading";
import useLogin from "../../hooks/useLogin";
import { validateEmail } from "../../utils/validateEmail";

interface LoginErrors {
  email?: string;
  password?: string;
}

function LoginForm() {
  const { handleLogin, isLoading } = useLogin("client");

  const [data, setData] = useState({ email: "", password: "" });
  const [errors, setErrors] = useState<LoginErrors>({});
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

    const nextErrors: LoginErrors = {};
    if (!data.email.trim()) {
      nextErrors.email = "Vui lòng nhập địa chỉ email.";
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
      <section className="my-10 sm:my-14 px-4">
        <div className="mx-auto w-full max-w-[1200px]">
          <div className="flex items-center justify-center">
            <div className="max-w-md w-full bg-white border border-gray-200 rounded-md shadow-xs p-6 sm:p-8">
              <div className="text-center mb-6 space-y-1">
                <p className="text-xs font-semibold uppercase tracking-widest text-[#C62028]">
                  Góc Bút — Văn phòng phẩm
                </p>
                <h2 className="text-xl font-bold uppercase text-gray-900">
                  Đăng nhập khách hàng
                </h2>
                <p className="text-xs text-gray-500">
                  Đăng nhập để quản lý giỏ hàng, sổ địa chỉ và đơn hàng của bạn
                </p>
              </div>

              <form className="space-y-4" onSubmit={handleSubmit} noValidate>
                <div className="space-y-1">
                  <label
                    htmlFor="client-login-email"
                    className="block text-[0.9rem] font-medium text-gray-700"
                  >
                    Email <span className="text-red-500">*</span>
                  </label>
                  <input
                    id="client-login-email"
                    type="email"
                    name="email"
                    value={data.email}
                    onChange={handleChange}
                    autoComplete="email"
                    className={`text-[0.9rem] block w-full px-3 py-2 border rounded-sm outline-none ${
                      errors.email
                        ? "border-red-500 focus:border-red-600"
                        : "border-gray-300 focus:border-gray-500"
                    }`}
                    placeholder="Nhập email"
                    disabled={isLoading}
                    required
                  />
                  {errors.email && (
                    <p className="text-xs text-red-600">{errors.email}</p>
                  )}
                </div>

                <div className="space-y-1">
                  <label
                    htmlFor="client-login-password"
                    className="block text-[0.9rem] font-medium text-gray-700"
                  >
                    Mật khẩu <span className="text-red-500">*</span>
                  </label>

                  <div className="relative">
                    <input
                      id="client-login-password"
                      type={showPassword ? "text" : "password"}
                      name="password"
                      value={data.password}
                      onChange={handleChange}
                      autoComplete="current-password"
                      placeholder="Nhập mật khẩu"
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

                <button
                  disabled={isLoading}
                  type="submit"
                  className="w-full bg-[#C62028] hover:bg-[#a91a21] disabled:opacity-60 text-white focus:outline-none font-semibold rounded-sm text-[0.9rem] px-5 py-2.5 text-center transition-colors cursor-pointer"
                >
                  {isLoading ? "Đang đăng nhập..." : "Đăng nhập"}
                </button>

                <div className="space-y-2 pt-2 text-center text-sm">
                  <p className="flex text-gray-700 gap-1.5 justify-center font-medium">
                    Bạn chưa có tài khoản?
                    <Link
                      to="/register"
                      className="text-[#C62028] hover:underline font-semibold"
                    >
                      Đăng ký ngay
                    </Link>
                  </p>
                  <p className="text-xs text-gray-500">
                    Bạn là nhân viên hoặc quản trị viên?{" "}
                    <Link
                      to="/admin/login"
                      className="text-gray-700 underline hover:text-[#C62028]"
                    >
                      Đăng nhập quản trị
                    </Link>
                  </p>
                </div>
              </form>
            </div>
          </div>
        </div>
      </section>

      {isLoading && (
        <Overplay IndexForZ={50}>
          <Loading height={0} size={50} color="white" thickness={6} />
          <h4 className="text-white mt-2">Đang đăng nhập...</h4>
        </Overplay>
      )}
    </>
  );
}

export default LoginForm;
