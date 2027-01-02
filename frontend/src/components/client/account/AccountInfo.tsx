import useGetCurrentUser from "../../../hooks/useGetCurrentUser";
import { getRoleLabel } from "../../../utils/auth";

function AccountInfo() {
  const { user } = useGetCurrentUser("client");

  return (
    <div className="w-full flex-1 px-[15px] py-4 bg-white rounded-sm border border-gray-100">
      <div className="space-y-[20px]">
        <div>
          <h2 className="text-lg font-bold text-gray-900">
            Thông tin tài khoản
          </h2>
          <p className="text-xs text-gray-500 mt-1">
            Tính năng chỉnh sửa hồ sơ và đổi mật khẩu cá nhân sẽ được hoàn thiện
            tại bước T05.2.
          </p>
        </div>

        <div className="flex flex-col gap-[15px]">
          <div className="space-y-[5px]">
            <label className="block text-left text-[0.9rem] font-medium text-gray-700">
              Họ tên:
            </label>
            <input
              type="text"
              name="fullname"
              className="w-full rounded-sm p-[8px_10px] text-[0.9rem] border border-gray-300 bg-gray-50 focus:outline-0"
              value={user?.fullname || ""}
              readOnly
            />
          </div>

          <div className="space-y-[5px]">
            <label className="block text-left text-[0.9rem] font-medium text-gray-700">
              Email:
            </label>
            <input
              type="text"
              name="email"
              className="w-full rounded-sm p-[8px_10px] text-[0.9rem] border border-gray-300 bg-gray-50 focus:outline-0"
              value={user?.email || ""}
              readOnly
            />
          </div>

          <div className="space-y-[5px]">
            <label className="block text-left text-[0.9rem] font-medium text-gray-700">
              Vai trò:
            </label>
            <input
              type="text"
              name="role"
              className="w-full rounded-sm p-[8px_10px] text-[0.9rem] border border-gray-300 bg-gray-50 focus:outline-0"
              value={getRoleLabel(user?.role)}
              readOnly
            />
          </div>
        </div>
      </div>
    </div>
  );
}

export default AccountInfo;
