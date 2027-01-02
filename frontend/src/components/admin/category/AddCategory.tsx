import { useState } from "react";
import toast from "react-hot-toast";
import { Link, useNavigate } from "react-router-dom";
import { getApiErrorMessage } from "../../../api/httpClient";
import useAddCategory from "../../../hooks/admin/useAddCategory";

interface FormErrors {
  name?: string;
  status?: string;
}

const MAX_CATEGORY_NAME_LENGTH = 50;

function AddCategory() {
  const navigate = useNavigate();
  const [data, setData] = useState({
    name: "",
    status: "1",
  });
  const [errors, setErrors] = useState<FormErrors>({});
  const { addCategory, isLoading } = useAddCategory();

  const handleChange = (
    e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement>
  ) => {
    const { name, value } = e.target;
    setData((prev) => ({
      ...prev,
      [name]: value,
    }));
    setErrors((prev) => ({ ...prev, [name]: undefined }));
  };

  const validateForm = (): boolean => {
    const nextErrors: FormErrors = {};
    const normalizedName = data.name.trim().replace(/\s+/g, " ");

    if (!normalizedName) {
      nextErrors.name = "Vui lòng nhập tên danh mục.";
    } else if (normalizedName.length > MAX_CATEGORY_NAME_LENGTH) {
      nextErrors.name = `Tên danh mục không được vượt quá ${MAX_CATEGORY_NAME_LENGTH} ký tự.`;
    } else if (!/[\p{L}\p{N}]/u.test(normalizedName)) {
      nextErrors.name =
        "Tên danh mục phải chứa ít nhất một chữ cái hoặc chữ số.";
    }

    if (data.status !== "0" && data.status !== "1") {
      nextErrors.status = "Vui lòng chọn trạng thái hợp lệ.";
    }

    setErrors(nextErrors);
    return Object.keys(nextErrors).length === 0;
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (isLoading || !validateForm()) return;

    const normalizedName = data.name.trim().replace(/\s+/g, " ");
    try {
      await addCategory({
        name: normalizedName,
        status: Number(data.status),
      });
      navigate("/admin/categories");
    } catch (err) {
      const msg = getApiErrorMessage(err, "Không thể thêm danh mục.");
      if (msg.toLowerCase().includes("tên") || msg.toLowerCase().includes("danh mục")) {
        setErrors((prev) => ({ ...prev, name: msg }));
      }
      toast.error(msg);
    }
  };

  const normalizedLength = data.name.trim().replace(/\s+/g, " ").length;

  return (
    <div className="py-[25px] sm:px-[25px] px-[15px] bg-[#F1F4F9] min-h-[calc(100vh-65px)]">
      <form
        className="flex flex-col gap-6 w-full max-w-3xl"
        onSubmit={handleSubmit}
        noValidate
      >
        <div>
          <h2 className="text-xl font-bold text-[#4a4d55]">Thêm danh mục</h2>
          <p className="text-xs text-gray-500 mt-1">
            Tạo danh mục văn phòng phẩm mới cho hệ thống Góc Bút. Đường dẫn
            (slug) được sinh tự động từ tên danh mục.
          </p>
        </div>

        <div className="md:p-[25px] p-[16px] bg-white rounded-md border border-gray-200 flex flex-col gap-[18px] w-full">
          <h5 className="font-bold text-[#4a4d55] border-b border-gray-100 pb-2">
            Thông tin danh mục
          </h5>

          <div className="flex flex-col gap-1">
            <div className="flex items-center justify-between">
              <label
                htmlFor="add-category-name"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Tên danh mục <span className="text-red-500">*</span>
              </label>
              <span
                className={`text-xs ${
                  normalizedLength > MAX_CATEGORY_NAME_LENGTH
                    ? "text-red-600 font-semibold"
                    : "text-gray-400"
                }`}
              >
                {normalizedLength}/{MAX_CATEGORY_NAME_LENGTH}
              </span>
            </div>
            <input
              id="add-category-name"
              type="text"
              name="name"
              value={data.name}
              onChange={handleChange}
              placeholder="Ví dụ: Bìa hồ sơ và kẹp tài liệu"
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

          <div className="flex flex-col gap-1">
            <label
              htmlFor="add-category-status"
              className="text-[0.9rem] font-medium text-gray-700"
            >
              Trạng thái <span className="text-red-500">*</span>
            </label>
            <select
              id="add-category-status"
              name="status"
              value={data.status}
              onChange={handleChange}
              className={`border p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm bg-white ${
                errors.status
                  ? "border-red-500"
                  : "border-gray-300 focus:border-gray-500"
              }`}
            >
              <option value="1">Hiển thị</option>
              <option value="0">Đang ẩn</option>
            </select>
            {errors.status && (
              <p className="text-xs text-red-600">{errors.status}</p>
            )}
          </div>
        </div>

        <div className="flex justify-start gap-4">
          <button
            disabled={isLoading}
            type="submit"
            className="px-5 py-2 bg-[#C62028] hover:bg-[#a81a21] text-white text-[0.9rem] font-medium rounded-sm cursor-pointer disabled:opacity-60"
          >
            {isLoading ? "Đang thêm..." : "Thêm danh mục"}
          </button>

          <Link
            to="/admin/categories"
            className="px-5 py-2 bg-gray-500 hover:bg-gray-600 text-white text-[0.9rem] font-medium rounded-sm"
          >
            Quay lại
          </Link>
        </div>
      </form>
    </div>
  );
}

export default AddCategory;
