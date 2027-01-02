import { useEffect, useState } from "react";
import toast from "react-hot-toast";
import { Link, useNavigate, useParams } from "react-router-dom";
import { getApiErrorMessage } from "../../../api/httpClient";
import useGetCategory from "../../../hooks/admin/useGetCategory";
import useUpdateCategory from "../../../hooks/admin/useUpdateCategory";
import { confirmCategoryStatusChange } from "../../../utils/categoryStatusConfirm";
import Loading from "../../Loading";

interface FormErrors {
  name?: string;
  status?: string;
}

const MAX_CATEGORY_NAME_LENGTH = 50;

function EditCategory() {
  const { id } = useParams();
  const navigate = useNavigate();

  const {
    category,
    isLoading: isLoadingCategory,
    error,
  } = useGetCategory(id);
  const { updateCategory, isLoading } = useUpdateCategory(id ?? "");

  const [data, setData] = useState({
    name: "",
    status: "1",
  });
  const [errors, setErrors] = useState<FormErrors>({});
  const [isConfirming, setIsConfirming] = useState(false);

  useEffect(() => {
    if (category) {
      setData({
        name: category.name ?? "",
        status: String(category.status ?? 1),
      });
    }
  }, [category]);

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
    if (isLoading || isConfirming || !validateForm()) return;

    const normalizedName = data.name.trim().replace(/\s+/g, " ");
    const nextStatus = Number(data.status);
    const previousStatus = category?.status ?? 1;

    if (previousStatus !== nextStatus) {
      setIsConfirming(true);
      try {
        const confirmed = await confirmCategoryStatusChange(
          nextStatus,
          normalizedName
        );
        if (!confirmed) {
          return;
        }
      } finally {
        setIsConfirming(false);
      }
    }

    try {
      await updateCategory({
        name: normalizedName,
        status: nextStatus,
      });
      navigate("/admin/categories");
    } catch (err) {
      const msg = getApiErrorMessage(err, "Không thể cập nhật danh mục.");
      if (msg.toLowerCase().includes("tên") || msg.toLowerCase().includes("danh mục")) {
        setErrors((prev) => ({ ...prev, name: msg }));
      }
      toast.error(msg);
    }
  };

  if (isLoadingCategory) {
    return (
      <div className="py-16 bg-[#F1F4F9] min-h-[calc(100vh-65px)]">
        <Loading height={60} size={42} color="#C62028" thickness={3} />
      </div>
    );
  }

  if (error || !category) {
    return (
      <div className="py-[25px] sm:px-[25px] px-[15px] bg-[#F1F4F9] min-h-[calc(100vh-65px)]">
        <div className="max-w-xl bg-white p-6 rounded-md border border-gray-200 flex flex-col gap-3">
          <h3 className="text-lg font-bold text-[#4a4d55]">
            Không tìm thấy danh mục
          </h3>
          <p className="text-sm text-gray-600">
            {getApiErrorMessage(
              error,
              "Danh mục không tồn tại hoặc đã bị xóa khỏi hệ thống."
            )}
          </p>
          <div>
            <Link
              to="/admin/categories"
              className="inline-block px-4 py-2 bg-[#C62028] hover:bg-[#a81a21] text-white text-sm font-medium rounded-sm"
            >
              Quay lại danh sách danh mục
            </Link>
          </div>
        </div>
      </div>
    );
  }

  const normalizedLength = data.name.trim().replace(/\s+/g, " ").length;

  return (
    <div className="py-[25px] sm:px-[25px] px-[15px] bg-[#F1F4F9] min-h-[calc(100vh-65px)]">
      <form
        className="flex flex-col gap-6 w-full max-w-3xl"
        onSubmit={handleSubmit}
        noValidate
      >
        <div>
          <h2 className="text-xl font-bold text-[#4a4d55]">
            Chỉnh sửa danh mục
          </h2>
          <p className="text-xs text-gray-500 mt-1">
            Cập nhật tên hoặc trạng thái hiển thị của danh mục văn phòng phẩm.
          </p>
        </div>

        <div className="md:p-[25px] p-[16px] bg-white rounded-md border border-gray-200 flex flex-col gap-[18px] w-full">
          <h5 className="font-bold text-[#4a4d55] border-b border-gray-100 pb-2">
            Thông tin danh mục
          </h5>

          <div className="flex flex-col gap-1">
            <div className="flex items-center justify-between">
              <label
                htmlFor="edit-category-name"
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
              id="edit-category-name"
              type="text"
              name="name"
              value={data.name}
              onChange={handleChange}
              placeholder="Nhập tên danh mục"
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
            <label className="text-[0.9rem] font-medium text-gray-700">
              Đường dẫn hiện tại (Slug)
            </label>
            <input
              type="text"
              value={category.slug ?? ""}
              readOnly
              className="border border-gray-200 bg-gray-50 text-gray-600 font-mono p-[8px_12px] text-[0.85rem] w-full outline-none rounded-sm cursor-not-allowed"
            />
          </div>

          <div className="flex flex-col gap-1">
            <label
              htmlFor="edit-category-status"
              className="text-[0.9rem] font-medium text-gray-700"
            >
              Trạng thái <span className="text-red-500">*</span>
            </label>
            <select
              id="edit-category-status"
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
            <p className="text-xs text-gray-500">
              Lưu ý: Chuyển sang &quot;Đang ẩn&quot; sẽ ẩn tất cả sản phẩm đang
              bán thuộc danh mục này. Khi bật lại &quot;Hiển thị&quot;, các sản
              phẩm đã ẩn trước đó sẽ giữ nguyên trạng thái ẩn.
            </p>
            {errors.status && (
              <p className="text-xs text-red-600">{errors.status}</p>
            )}
          </div>
        </div>

        <div className="flex justify-start gap-4">
          <button
            disabled={isLoading || isConfirming}
            type="submit"
            className="px-5 py-2 bg-[#C62028] hover:bg-[#a81a21] text-white text-[0.9rem] font-medium rounded-sm cursor-pointer disabled:opacity-60"
          >
            {isLoading ? "Đang lưu..." : "Lưu thay đổi"}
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

export default EditCategory;
