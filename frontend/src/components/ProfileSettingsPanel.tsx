import { useEffect, useState } from "react";
import toast from "react-hot-toast";
import { useNavigate } from "react-router-dom";
import { useSWRConfig } from "swr";
import { adminApi, clientApi, getApiErrorMessage } from "../api/httpClient";
import useProfile from "../hooks/useProfile";
import {
  type AuthScope,
  clearAuthToken,
  getLoginPathByScope,
  getRoleLabel,
  getStatusLabel,
  isScopedCacheKey,
} from "../utils/auth";
import { validateEmail } from "../utils/validateEmail";
import Loading from "./Loading";

interface Props {
  scope: AuthScope;
}

interface ProfileErrors {
  fullname?: string;
  email?: string;
}

interface PasswordErrors {
  currentPassword?: string;
  newPassword?: string;
  confirmPassword?: string;
}

function ProfileSettingsPanel({ scope }: Props) {
  const navigate = useNavigate();
  const { mutate: mutateCache } = useSWRConfig();
  const {
    profile,
    isLoading,
    isUpdatingProfile,
    isChangingPassword,
    updateProfile,
    changePassword,
  } = useProfile(scope);

  const [profileForm, setProfileForm] = useState({
    fullname: "",
    email: "",
  });
  const [profileErrors, setProfileErrors] = useState<ProfileErrors>({});

  const [passwordForm, setPasswordForm] = useState({
    currentPassword: "",
    newPassword: "",
    confirmPassword: "",
  });
  const [passwordErrors, setPasswordErrors] = useState<PasswordErrors>({});

  useEffect(() => {
    if (!profile) return;
    setProfileForm({
      fullname: profile.fullname || "",
      email: profile.email || "",
    });
  }, [profile]);

  const validateProfileForm = (): boolean => {
    const errors: ProfileErrors = {};
    const normalizedName = profileForm.fullname.trim().replace(/\s+/g, " ");
    const normalizedEmail = profileForm.email.trim().toLowerCase();

    if (!normalizedName) {
      errors.fullname = "Vui lòng nhập họ tên.";
    } else if (normalizedName.length > 50) {
      errors.fullname = "Họ tên không được vượt quá 50 ký tự.";
    }

    if (!normalizedEmail) {
      errors.email = "Vui lòng nhập địa chỉ email.";
    } else if (!validateEmail(normalizedEmail) || normalizedEmail.length > 100) {
      errors.email = "Email không đúng định dạng.";
    }

    setProfileErrors(errors);
    return Object.keys(errors).length === 0;
  };

  const handleProfileSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (isUpdatingProfile || !validateProfileForm()) return;

    const normalizedName = profileForm.fullname.trim().replace(/\s+/g, " ");
    const normalizedEmail = profileForm.email.trim().toLowerCase();

    try {
      const updated = await updateProfile({
        fullname: normalizedName,
        email: normalizedEmail,
      });
      setProfileForm({
        fullname: updated.fullname || normalizedName,
        email: updated.email || normalizedEmail,
      });
      toast.success("Cập nhật hồ sơ cá nhân thành công");
    } catch (error) {
      const msg = getApiErrorMessage(
        error,
        "Không thể cập nhật thông tin cá nhân."
      );
      if (msg.toLowerCase().includes("email")) {
        setProfileErrors((prev) => ({ ...prev, email: msg }));
      }
      toast.error(msg);
    }
  };

  const validatePasswordForm = (): boolean => {
    const errors: PasswordErrors = {};

    if (!passwordForm.currentPassword) {
      errors.currentPassword = "Vui lòng nhập mật khẩu hiện tại.";
    }

    if (!passwordForm.newPassword) {
      errors.newPassword = "Vui lòng nhập mật khẩu mới.";
    } else if (passwordForm.newPassword.length < 6) {
      errors.newPassword = "Mật khẩu mới phải có ít nhất 6 ký tự.";
    } else if (passwordForm.newPassword === passwordForm.currentPassword) {
      errors.newPassword = "Mật khẩu mới không được trùng mật khẩu hiện tại.";
    }

    if (!passwordForm.confirmPassword) {
      errors.confirmPassword = "Vui lòng xác nhận mật khẩu mới.";
    } else if (passwordForm.confirmPassword !== passwordForm.newPassword) {
      errors.confirmPassword = "Xác nhận mật khẩu mới không khớp.";
    }

    setPasswordErrors(errors);
    return Object.keys(errors).length === 0;
  };

  const handlePasswordSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (isChangingPassword || !validatePasswordForm()) return;

    try {
      const successMsg = await changePassword({
        currentPassword: passwordForm.currentPassword,
        newPassword: passwordForm.newPassword,
      });

      setPasswordForm({
        currentPassword: "",
        newPassword: "",
        confirmPassword: "",
      });
      setPasswordErrors({});

      // Đăng xuất phiên hiện tại của đúng scope và yêu cầu đăng nhập lại bằng mật khẩu mới
      const api = scope === "admin" ? adminApi : clientApi;
      try {
        await api.post("/api/auth/logout");
      } catch {
        // Bỏ qua lỗi best-effort logout
      }
      clearAuthToken(scope);
      await mutateCache((key) => isScopedCacheKey(key, scope), undefined, {
        revalidate: false,
      });

      toast.success(successMsg);
      navigate(getLoginPathByScope(scope), { replace: true });
    } catch (error) {
      const msg = getApiErrorMessage(error, "Không thể đổi mật khẩu.");
      if (msg.toLowerCase().includes("hiện tại")) {
        setPasswordErrors((prev) => ({ ...prev, currentPassword: msg }));
      } else if (msg.toLowerCase().includes("mật khẩu mới")) {
        setPasswordErrors((prev) => ({ ...prev, newPassword: msg }));
      }
      toast.error(msg);
    }
  };

  if (isLoading && !profile) {
    return (
      <div className="bg-white rounded-md border border-gray-200 p-8 flex justify-center">
        <Loading height={0} size={36} color="#C62028" thickness={4} />
      </div>
    );
  }

  const isActive = profile?.status !== 0;
  const idPrefix = scope === "admin" ? "admin-profile" : "client-profile";

  return (
    <div className="flex flex-col gap-6 w-full">
      {/* Thẻ 1: Thông tin cá nhân */}
      <form
        onSubmit={handleProfileSubmit}
        noValidate
        className="sm:p-[25px] p-[16px] bg-white rounded-md border border-gray-200 flex flex-col gap-5 w-full"
      >
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-gray-100 pb-3">
          <div>
            <h3 className="text-base font-bold text-gray-800">
              Thông tin tài khoản
            </h3>
            <p className="text-xs text-gray-500 mt-0.5">
              Cập nhật họ tên và email liên hệ của tài khoản Góc Bút.
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <span className="inline-flex items-center px-2.5 py-1 rounded-full text-xs font-semibold bg-blue-50 text-blue-700 border border-blue-200">
              {getRoleLabel(profile?.role)}
            </span>
            <span
              className={`inline-flex items-center px-2.5 py-1 rounded-full text-xs font-semibold border ${
                isActive
                  ? "bg-emerald-50 text-emerald-700 border-emerald-200"
                  : "bg-red-50 text-red-700 border-red-200"
              }`}
            >
              {getStatusLabel(profile?.status)}
            </span>
          </div>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div className="flex flex-col gap-1">
            <label
              htmlFor={`${idPrefix}-fullname`}
              className="text-[0.9rem] font-medium text-gray-700"
            >
              Họ và tên <span className="text-red-500">*</span>
            </label>
            <input
              id={`${idPrefix}-fullname`}
              type="text"
              name="fullname"
              maxLength={50}
              value={profileForm.fullname}
              onChange={(e) => {
                setProfileForm((prev) => ({ ...prev, fullname: e.target.value }));
                setProfileErrors((prev) => ({ ...prev, fullname: undefined }));
              }}
              placeholder="Nhập họ và tên"
              className={`border p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm ${
                profileErrors.fullname
                  ? "border-red-500"
                  : "border-gray-300 focus:border-gray-500"
              }`}
            />
            {profileErrors.fullname && (
              <p className="text-xs text-red-600">{profileErrors.fullname}</p>
            )}
          </div>

          <div className="flex flex-col gap-1">
            <label
              htmlFor={`${idPrefix}-email`}
              className="text-[0.9rem] font-medium text-gray-700"
            >
              Email <span className="text-red-500">*</span>
            </label>
            <input
              id={`${idPrefix}-email`}
              type="email"
              name="email"
              maxLength={100}
              value={profileForm.email}
              onChange={(e) => {
                setProfileForm((prev) => ({
                  ...prev,
                  email: e.target.value.toLowerCase(),
                }));
                setProfileErrors((prev) => ({ ...prev, email: undefined }));
              }}
              placeholder="ten@example.com"
              className={`border p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm ${
                profileErrors.email
                  ? "border-red-500"
                  : "border-gray-300 focus:border-gray-500"
              }`}
            />
            {profileErrors.email && (
              <p className="text-xs text-red-600">{profileErrors.email}</p>
            )}
          </div>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div className="flex flex-col gap-1">
            <label className="text-[0.9rem] font-medium text-gray-700">
              Vai trò
            </label>
            <input
              type="text"
              name="role"
              value={getRoleLabel(profile?.role)}
              readOnly
              className="border border-gray-200 bg-gray-50 text-gray-600 p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm cursor-not-allowed"
            />
          </div>

          <div className="flex flex-col gap-1">
            <label className="text-[0.9rem] font-medium text-gray-700">
              Trạng thái tài khoản
            </label>
            <input
              type="text"
              name="status"
              value={getStatusLabel(profile?.status)}
              readOnly
              className="border border-gray-200 bg-gray-50 text-gray-600 p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm cursor-not-allowed"
            />
          </div>
        </div>

        <div className="flex justify-end pt-1">
          <button
            type="submit"
            disabled={isUpdatingProfile}
            className="px-5 py-2 bg-[#C62028] hover:bg-[#a81a21] text-white text-[0.9rem] font-medium rounded-sm cursor-pointer disabled:opacity-60"
          >
            {isUpdatingProfile ? "Đang lưu thay đổi..." : "Lưu thông tin"}
          </button>
        </div>
      </form>

      {/* Thẻ 2: Đổi mật khẩu cá nhân */}
      <form
        onSubmit={handlePasswordSubmit}
        noValidate
        className="sm:p-[25px] p-[16px] bg-white rounded-md border border-gray-200 flex flex-col gap-4 w-full"
      >
        <div className="border-b border-gray-100 pb-3">
          <h3 className="text-base font-bold text-gray-800">Đổi mật khẩu</h3>
          <p className="text-xs text-gray-500 mt-0.5">
            Sau khi đổi mật khẩu thành công, phiên đăng nhập hiện tại sẽ tự động
            đăng xuất để bạn đăng nhập lại bằng mật khẩu mới.
          </p>
        </div>

        <div className="flex flex-col gap-1">
          <label
            htmlFor={`${idPrefix}-current-password`}
            className="text-[0.9rem] font-medium text-gray-700"
          >
            Mật khẩu hiện tại <span className="text-red-500">*</span>
          </label>
          <input
            id={`${idPrefix}-current-password`}
            type="password"
            name="currentPassword"
            autoComplete="current-password"
            value={passwordForm.currentPassword}
            onChange={(e) => {
              setPasswordForm((prev) => ({
                ...prev,
                currentPassword: e.target.value,
              }));
              setPasswordErrors((prev) => ({
                ...prev,
                currentPassword: undefined,
              }));
            }}
            placeholder="Nhập mật khẩu hiện tại"
            className={`border p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm ${
              passwordErrors.currentPassword
                ? "border-red-500"
                : "border-gray-300 focus:border-gray-500"
            }`}
          />
          {passwordErrors.currentPassword && (
            <p className="text-xs text-red-600">
              {passwordErrors.currentPassword}
            </p>
          )}
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div className="flex flex-col gap-1">
            <label
              htmlFor={`${idPrefix}-new-password`}
              className="text-[0.9rem] font-medium text-gray-700"
            >
              Mật khẩu mới <span className="text-red-500">*</span>
            </label>
            <input
              id={`${idPrefix}-new-password`}
              type="password"
              name="newPassword"
              autoComplete="new-password"
              value={passwordForm.newPassword}
              onChange={(e) => {
                setPasswordForm((prev) => ({
                  ...prev,
                  newPassword: e.target.value,
                }));
                setPasswordErrors((prev) => ({
                  ...prev,
                  newPassword: undefined,
                }));
              }}
              placeholder="Tối thiểu 6 ký tự"
              className={`border p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm ${
                passwordErrors.newPassword
                  ? "border-red-500"
                  : "border-gray-300 focus:border-gray-500"
              }`}
            />
            {passwordErrors.newPassword && (
              <p className="text-xs text-red-600">
                {passwordErrors.newPassword}
              </p>
            )}
          </div>

          <div className="flex flex-col gap-1">
            <label
              htmlFor={`${idPrefix}-confirm-password`}
              className="text-[0.9rem] font-medium text-gray-700"
            >
              Xác nhận mật khẩu mới <span className="text-red-500">*</span>
            </label>
            <input
              id={`${idPrefix}-confirm-password`}
              type="password"
              name="confirmPassword"
              autoComplete="new-password"
              value={passwordForm.confirmPassword}
              onChange={(e) => {
                setPasswordForm((prev) => ({
                  ...prev,
                  confirmPassword: e.target.value,
                }));
                setPasswordErrors((prev) => ({
                  ...prev,
                  confirmPassword: undefined,
                }));
              }}
              placeholder="Nhập lại mật khẩu mới"
              className={`border p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm ${
                passwordErrors.confirmPassword
                  ? "border-red-500"
                  : "border-gray-300 focus:border-gray-500"
              }`}
            />
            {passwordErrors.confirmPassword && (
              <p className="text-xs text-red-600">
                {passwordErrors.confirmPassword}
              </p>
            )}
          </div>
        </div>

        <div className="flex justify-end pt-1">
          <button
            type="submit"
            disabled={isChangingPassword}
            className="px-5 py-2 bg-gray-800 hover:bg-gray-900 text-white text-[0.9rem] font-medium rounded-sm cursor-pointer disabled:opacity-60"
          >
            {isChangingPassword ? "Đang cập nhật..." : "Đổi mật khẩu"}
          </button>
        </div>
      </form>
    </div>
  );
}

export default ProfileSettingsPanel;
