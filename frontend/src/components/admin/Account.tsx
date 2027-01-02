import useGetCurrentUser from "../../hooks/useGetCurrentUser";
import { getRoleLabel } from "../../utils/auth";

function Account() {
  const { user } = useGetCurrentUser("admin");

  return (
    <div className="py-[30px] sm:px-[25px] px-[15px] bg-[#F1F4F9] min-h-[calc(100vh-65px)]">
      <div className="flex flex-col gap-6 w-full max-w-3xl">
        <div>
          <h2 className="text-[#74767d]">Thông tin cá nhân</h2>
          <p className="text-xs text-gray-500 mt-1">
            Chức năng cập nhật hồ sơ và đổi mật khẩu sẽ được hoàn thiện trong bước T05.2.
          </p>
        </div>

        <div className="sm:p-[25px] p-[15px] bg-white rounded-md border border-gray-200 flex flex-col gap-[20px] w-full">
          <h5 className="font-bold text-[#74767d]">Tài khoản hiện hành</h5>

          <div className="flex flex-col gap-1 w-full">
            <label className="text-[0.9rem] font-medium text-gray-700">
              Họ tên
            </label>
            <input
              type="text"
              name="fullname"
              value={user?.fullname || ""}
              readOnly
              className="border border-gray-300 bg-gray-50 p-[8px_10px] text-[0.9rem] w-full outline-none rounded-sm"
            />
          </div>

          <div className="flex flex-col gap-1 w-full">
            <label className="text-[0.9rem] font-medium text-gray-700">
              Email
            </label>
            <input
              type="text"
              name="email"
              value={user?.email || ""}
              readOnly
              className="border border-gray-300 bg-gray-50 p-[8px_10px] text-[0.9rem] w-full outline-none rounded-sm"
            />
          </div>

          <div className="flex flex-col gap-1 w-full">
            <label className="text-[0.9rem] font-medium text-gray-700">
              Vai trò
            </label>
            <input
              type="text"
              name="role"
              value={getRoleLabel(user?.role)}
              readOnly
              className="border border-gray-300 bg-gray-50 p-[8px_10px] text-[0.9rem] w-full outline-none rounded-sm"
            />
          </div>
        </div>
      </div>
    </div>
  );
}

export default Account;
