import ProfileSettingsPanel from "../../ProfileSettingsPanel";

function AccountInfo() {
  return (
    <div className="w-full flex-1 px-[15px] py-4 bg-white rounded-sm border border-gray-100">
      <div className="space-y-4">
        <div>
          <h2 className="text-lg font-bold text-gray-900">Hồ sơ cá nhân</h2>
          <p className="text-xs text-gray-500 mt-1">
            Quản lý thông tin tài khoản và bảo mật mật khẩu Góc Bút của bạn.
          </p>
        </div>

        <ProfileSettingsPanel scope="client" />
      </div>
    </div>
  );
}

export default AccountInfo;
