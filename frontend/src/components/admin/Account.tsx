import ProfileSettingsPanel from "../ProfileSettingsPanel";

function Account() {
  return (
    <div className="py-[25px] sm:px-[25px] px-[15px] bg-[#F1F4F9] min-h-[calc(100vh-65px)]">
      <div className="flex flex-col gap-5 w-full max-w-3xl">
        <div>
          <h2 className="text-xl font-bold text-[#4a4d55]">Hồ sơ cá nhân</h2>
          <p className="text-xs text-gray-500 mt-1">
            Cập nhật thông tin cá nhân và đổi mật khẩu tài khoản quản trị / nhân
            viên Góc Bút.
          </p>
        </div>

        <ProfileSettingsPanel scope="admin" />
      </div>
    </div>
  );
}

export default Account;
