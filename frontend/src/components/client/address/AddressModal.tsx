import { HiMiniXMark } from "react-icons/hi2";
import Overplay from "../Overplay";
import { memo, useEffect, useMemo, useState } from "react";
import toast from "react-hot-toast";
import { getApiErrorMessage } from "../../../api/httpClient";
import useGetAddress from "../../../hooks/client/useGetAddress";
import useGetProvinces from "../../../hooks/useGetProvincesVN";
import useAddAddress from "../../../hooks/client/useAddAddress";
import useUpdateAddress from "../../../hooks/client/useUpdateAddress";
import { validatePhone } from "../../../utils/validatePhone";

type Props = {
  isOpen: boolean;
  onToggleModal: () => void;
  mutateAddresses: () => void;
  addressId: string;
  addressesLength: number;
  userId: string;
};

function AddressModal({
  isOpen,
  onToggleModal,
  mutateAddresses,
  addressesLength,
  addressId,
  userId,
}: Props) {
  const { provinces } = useGetProvinces();
  const { address, mutate, isLoading } = useGetAddress(addressId, userId);
  const { addAddress, isLoading: isLoadingAddAddress } = useAddAddress();
  const { updateAddress, isLoading: isLoadingUpdateAddress } =
    useUpdateAddress(addressId);

  const [data, setData] = useState({
    fullname: "",
    phone: "",
    speaddress: "",
    city: "",
    ward: "",
  });

  const hasProvinces = Array.isArray(provinces) && provinces.length > 0;

  const selectedProvince = useMemo(
    () => provinces?.find((p) => p.province === data.city),
    [provinces, data.city]
  );

  const provinceWards = selectedProvince?.wards ?? [];
  const hasWardOptions = hasProvinces && provinceWards.length > 0;
  const hasCustomCity =
    Boolean(data.city.trim()) && hasProvinces && !selectedProvince;
  const hasCustomWard =
    Boolean(data.ward.trim()) &&
    hasWardOptions &&
    !provinceWards.some((w) => w.name === data.ward);

  useEffect(() => {
    if (!addressId) {
      setData({
        fullname: "",
        phone: "",
        speaddress: "",
        city: "",
        ward: "",
      });
    } else if (address && !isLoading) {
      setData({
        fullname: address.fullname || "",
        phone: address.phone || "",
        speaddress: address.speaddress || "",
        city: address.city || "",
        ward: address.ward || "",
      });
    }
  }, [address, isLoading, addressId]);

  useEffect(() => {
    document.body.style.overflow = isOpen ? "hidden" : "";
    return () => {
      document.body.style.overflow = "";
    };
  }, [isOpen]);

  const handleChange = (
    e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement>
  ) => {
    const { name, value } = e.target;
    setData((prev) => ({ ...prev, [name]: value }));
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (isLoadingAddAddress || isLoadingUpdateAddress) return;

    if (!data.fullname.trim() || !data.speaddress.trim() || !data.city.trim() || !data.ward.trim()) {
      toast.error("Vui lòng nhập đầy đủ thông tin địa chỉ");
      return;
    }

    if (!validatePhone(data.phone.trim())) {
      toast.error("Số điện thoại không hợp lệ");
      return;
    }

    if (addressesLength >= 5 && !addressId) {
      toast.error("Bạn chỉ có thể lưu tối đa 5 địa chỉ cho tài khoản");
      return;
    }

    try {
      const payload = {
        fullname: data.fullname.trim(),
        phone: data.phone.trim(),
        speaddress: data.speaddress.trim(),
        city: data.city.trim(),
        ward: data.ward.trim(),
        userId,
      };

      if (addressId) {
        await updateAddress(payload);
      } else {
        await addAddress(payload);
      }

      mutateAddresses();
      if (addressId) mutate();
      onToggleModal();
    } catch (err) {
      toast.error(getApiErrorMessage(err, "Không thể lưu địa chỉ."));
    }
  };

  return (
    <div className="fixed top-0 right-0 left-0 z-20 h-full overflow-y-auto overflow-x-hidden">
      <div className="py-[40px] px-[10px] sm:px-[15px] flex justify-center items-center">
        <div className="relative w-full max-w-lg max-h-full">
          <div className="relative sm:p-[25px_20px] p-[25px_15px] bg-white z-20 space-y-[15px] rounded-lg">
            <div className="flex items-center justify-between">
              <h4 className="uppercase font-bold text-gray-800">
                {addressId ? "Chỉnh sửa địa chỉ" : "Thêm địa chỉ giao hàng"}
              </h4>

              <button
                type="button"
                className="bg-transparent ms-auto cursor-pointer"
                onClick={onToggleModal}
              >
                <HiMiniXMark size={28} />
              </button>
            </div>

            <hr className="border-gray-200" />

            <form onSubmit={handleSubmit} className="space-y-[22px]">
              <div className="grid gap-[14px] grid-cols-2">
                <div className="col-span-2 w-full space-y-[5px]">
                  <label htmlFor="fullname" className="block text-[0.9rem] font-medium">
                    Họ tên người nhận
                  </label>
                  <input
                    id="fullname"
                    type="text"
                    name="fullname"
                    required
                    onChange={handleChange}
                    value={data.fullname}
                    className="bg-gray-50 border border-gray-300 text-[0.9rem] rounded-sm block w-full p-2 outline-0"
                    placeholder="Nguyễn Văn A"
                  />
                </div>

                <div className="col-span-2 w-full space-y-[5px]">
                  <label htmlFor="phone" className="block text-[0.9rem] font-medium">
                    Số điện thoại
                  </label>
                  <input
                    id="phone"
                    type="tel"
                    inputMode="numeric"
                    required
                    name="phone"
                    onChange={handleChange}
                    value={data.phone}
                    className="bg-gray-50 border border-gray-300 text-[0.9rem] rounded-sm block w-full p-2 outline-0"
                    placeholder="0901234567"
                  />
                </div>

                <div className="col-span-2 w-full space-y-[5px]">
                  <label htmlFor="speaddress" className="block text-[0.9rem] font-medium">
                    Địa chỉ cụ thể
                  </label>
                  <input
                    id="speaddress"
                    type="text"
                    name="speaddress"
                    required
                    onChange={handleChange}
                    value={data.speaddress}
                    className="bg-gray-50 border border-gray-300 text-[0.9rem] rounded-sm block w-full p-2 outline-0"
                    placeholder="Số nhà, tên đường..."
                  />
                </div>

                <div className="col-span-2 w-full space-y-[5px]">
                  <label htmlFor="city" className="block text-[0.9rem] font-medium">
                    Tỉnh/Thành phố
                  </label>
                  {hasProvinces ? (
                    <select
                      id="city"
                      name="city"
                      required
                      value={data.city}
                      onChange={(e) =>
                        setData((prev) => ({
                          ...prev,
                          city: e.target.value,
                          ward: "",
                        }))
                      }
                      className="bg-gray-50 border border-gray-300 text-[0.9rem] rounded-sm block w-full p-2 outline-0"
                    >
                      <option value="">Chọn Tỉnh/Thành phố</option>
                      {hasCustomCity && (
                        <option value={data.city}>{data.city} (đã lưu)</option>
                      )}
                      {provinces.map((province) => (
                        <option key={province.id} value={province.province}>
                          {province.province}
                        </option>
                      ))}
                    </select>
                  ) : (
                    <input
                      id="city"
                      type="text"
                      name="city"
                      required
                      value={data.city}
                      onChange={handleChange}
                      placeholder="Nhập Tỉnh/Thành phố"
                      className="bg-gray-50 border border-gray-300 text-[0.9rem] rounded-sm block w-full p-2 outline-0"
                    />
                  )}
                </div>

                <div className="col-span-2 w-full space-y-[5px]">
                  <label htmlFor="ward" className="block text-[0.9rem] font-medium">
                    Phường/Xã
                  </label>
                  {hasWardOptions ? (
                    <select
                      id="ward"
                      name="ward"
                      required
                      value={data.ward}
                      onChange={handleChange}
                      className="bg-gray-50 border border-gray-300 text-[0.9rem] rounded-sm block w-full p-2 outline-0"
                    >
                      <option value="">Chọn Phường/Xã</option>
                      {hasCustomWard && (
                        <option value={data.ward}>{data.ward} (đã lưu)</option>
                      )}
                      {provinceWards.map((ward, idx) => (
                        <option key={idx} value={ward.name}>
                          {ward.name}
                        </option>
                      ))}
                    </select>
                  ) : (
                    <input
                      id="ward"
                      type="text"
                      name="ward"
                      required
                      value={data.ward}
                      onChange={handleChange}
                      placeholder="Nhập Phường/Xã"
                      className="bg-gray-50 border border-gray-300 text-[0.9rem] rounded-sm block w-full p-2 outline-0"
                    />
                  )}
                </div>
              </div>

              <div className="flex justify-end gap-2.5">
                <button
                  type="button"
                  onClick={onToggleModal}
                  className="px-4 py-2 bg-gray-100 hover:bg-gray-200 text-gray-700 text-sm font-medium rounded-sm cursor-pointer"
                >
                  Hủy
                </button>
                <button
                  type="submit"
                  disabled={isLoadingAddAddress || isLoadingUpdateAddress}
                  className="px-5 py-2 bg-[#C62028] hover:bg-[#a91a21] text-white text-sm font-medium rounded-sm cursor-pointer disabled:opacity-60"
                >
                  {isLoadingAddAddress || isLoadingUpdateAddress
                    ? "Đang lưu..."
                    : "Lưu địa chỉ"}
                </button>
              </div>
            </form>
          </div>
        </div>

        {isOpen && <Overplay onClose={onToggleModal} IndexForZ={15} />}
      </div>
    </div>
  );
}

export default memo(AddressModal);
