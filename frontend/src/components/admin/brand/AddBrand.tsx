import { useState } from "react";
import toast from "react-hot-toast";
import { Link, useNavigate } from "react-router-dom";
import { getApiErrorMessage } from "../../../api/httpClient";
import useAddBrand from "../../../hooks/admin/useAddBrand";

interface FormErrors {
  name?: string;
}

const MAX_BRAND_NAME_LENGTH = 50;

function AddBrand() {
  const navigate = useNavigate();
  const [name, setName] = useState("");
  const [errors, setErrors] = useState<FormErrors>({});
  const { addBrand, isLoading } = useAddBrand();

  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    setName(e.target.value);
    setErrors({});
  };

  const validateForm = (): boolean => {
    const nextErrors: FormErrors = {};
    const normalizedName = name.trim().replace(/\s+/g, " ");

    if (!normalizedName) {
      nextErrors.name = "Vui lòng nhập tên thương hiệu.";
    } else if (normalizedName.length > MAX_BRAND_NAME_LENGTH) {
      nextErrors.name = `Tên thương hiệu không được vượt quá ${MAX_BRAND_NAME_LENGTH} ký tự.`;
    } else if (!/[\p{L}\p{N}]/u.test(normalizedName)) {
      nextErrors.name =
        "Tên thương hiệu phải chứa ít nhất một chữ cái hoặc chữ số.";
    }

    setErrors(nextErrors);
    return Object.keys(nextErrors).length === 0;
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (isLoading || !validateForm()) return;

    const normalizedName = name.trim().replace(/\s+/g, " ");
    try {
      await addBrand({ name: normalizedName });
      navigate("/admin/brands");
    } catch (err) {
      const msg = getApiErrorMessage(err, "Không thể thêm thương hiệu.");
      if (
        msg.toLowerCase().includes("tên") ||
        msg.toLowerCase().includes("thương hiệu")
      ) {
        setErrors({ name: msg });
      }
      toast.error(msg);
    }
  };

  const normalizedLength = name.trim().replace(/\s+/g, " ").length;

  return (
    <div className="py-[25px] sm:px-[25px] px-[15px] bg-[#F1F4F9] min-h-[calc(100vh-65px)]">
      <form
        className="flex flex-col gap-6 w-full max-w-3xl"
        onSubmit={handleSubmit}
        noValidate
      >
        <div>
          <h2 className="text-xl font-bold text-[#4a4d55]">Thêm thương hiệu</h2>
          <p className="text-xs text-gray-500 mt-1">
            Tạo thương hiệu văn phòng phẩm mới cho hệ thống Góc Bút. Đường dẫn
            (slug) được sinh tự động từ tên thương hiệu.
          </p>
        </div>

        <div className="md:p-[25px] p-[16px] bg-white rounded-md border border-gray-200 flex flex-col gap-[18px] w-full">
          <h5 className="font-bold text-[#4a4d55] border-b border-gray-100 pb-2">
            Thông tin thương hiệu
          </h5>

          <div className="flex flex-col gap-1">
            <div className="flex items-center justify-between">
              <label
                htmlFor="add-brand-name"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Tên thương hiệu <span className="text-red-500">*</span>
              </label>
              <span
                className={`text-xs ${
                  normalizedLength > MAX_BRAND_NAME_LENGTH
                    ? "text-red-600 font-semibold"
                    : "text-gray-400"
                }`}
              >
                {normalizedLength}/{MAX_BRAND_NAME_LENGTH}
              </span>
            </div>
            <input
              id="add-brand-name"
              type="text"
              name="name"
              value={name}
              onChange={handleChange}
              placeholder="Ví dụ: Thiên Long"
              className={`border p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm ${
                errors.name
                  ? "border-red-500"
                  : "border-gray-300 focus:border-gray-500"
              }`}
            />
            {errors.name && (
              <p className="text-xs text-red-600">{errors.name}</p>
            )}
          </div>
        </div>

        <div className="flex justify-start gap-4">
          <button
            disabled={isLoading}
            type="submit"
            className="px-5 py-2 bg-[#C62028] hover:bg-[#a81a21] text-white text-[0.9rem] font-medium rounded-sm cursor-pointer disabled:opacity-60"
          >
            {isLoading ? "Đang thêm..." : "Thêm thương hiệu"}
          </button>

          <Link
            to="/admin/brands"
            className="px-5 py-2 bg-gray-500 hover:bg-gray-600 text-white text-[0.9rem] font-medium rounded-sm"
          >
            Quay lại
          </Link>
        </div>
      </form>
    </div>
  );
}

export default AddBrand;
