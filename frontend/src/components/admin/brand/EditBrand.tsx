import { useEffect, useState } from "react";
import toast from "react-hot-toast";
import { Link, useNavigate, useParams } from "react-router-dom";
import { getApiErrorMessage } from "../../../api/httpClient";
import useGetBrand from "../../../hooks/admin/useGetBrand";
import useUpdateBrand from "../../../hooks/admin/useUpdateBrand";
import Loading from "../../Loading";

interface FormErrors {
  name?: string;
}

const MAX_BRAND_NAME_LENGTH = 50;

function EditBrand() {
  const { id } = useParams();
  const navigate = useNavigate();

  const { brand, isLoading: isLoadingBrand, error } = useGetBrand(id);
  const { updateBrand, isLoading } = useUpdateBrand(id ?? "");

  const [name, setName] = useState("");
  const [errors, setErrors] = useState<FormErrors>({});

  useEffect(() => {
    if (brand) {
      setName(brand.name ?? "");
    }
  }, [brand]);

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
      await updateBrand({ name: normalizedName });
      navigate("/admin/brands");
    } catch (err) {
      const msg = getApiErrorMessage(err, "Không thể cập nhật thương hiệu.");
      if (
        msg.toLowerCase().includes("tên") ||
        msg.toLowerCase().includes("thương hiệu")
      ) {
        setErrors({ name: msg });
      }
      toast.error(msg);
    }
  };

  if (isLoadingBrand) {
    return (
      <div className="py-16 bg-[#F1F4F9] min-h-[calc(100vh-65px)]">
        <Loading height={60} size={42} color="#C62028" thickness={3} />
      </div>
    );
  }

  if (error || !brand) {
    return (
      <div className="py-[25px] sm:px-[25px] px-[15px] bg-[#F1F4F9] min-h-[calc(100vh-65px)]">
        <div className="max-w-xl bg-white p-6 rounded-md border border-gray-200 flex flex-col gap-3">
          <h3 className="text-lg font-bold text-[#4a4d55]">
            Không tìm thấy thương hiệu
          </h3>
          <p className="text-sm text-gray-600">
            {getApiErrorMessage(
              error,
              "Thương hiệu không tồn tại hoặc đã bị xóa khỏi hệ thống."
            )}
          </p>
          <div>
            <Link
              to="/admin/brands"
              className="inline-block px-4 py-2 bg-[#C62028] hover:bg-[#a81a21] text-white text-sm font-medium rounded-sm"
            >
              Quay lại danh sách thương hiệu
            </Link>
          </div>
        </div>
      </div>
    );
  }

  const normalizedLength = name.trim().replace(/\s+/g, " ").length;

  return (
    <div className="py-[25px] sm:px-[25px] px-[15px] bg-[#F1F4F9] min-h-[calc(100vh-65px)]">
      <form
        className="flex flex-col gap-6 w-full max-w-3xl"
        onSubmit={handleSubmit}
        noValidate
      >
        <div>
          <h2 className="text-xl font-bold text-[#4a4d55]">
            Chỉnh sửa thương hiệu
          </h2>
          <p className="text-xs text-gray-500 mt-1">
            Cập nhật tên thương hiệu văn phòng phẩm. Đường dẫn (slug) sẽ được
            cập nhật tương ứng.
          </p>
        </div>

        <div className="md:p-[25px] p-[16px] bg-white rounded-md border border-gray-200 flex flex-col gap-[18px] w-full">
          <h5 className="font-bold text-[#4a4d55] border-b border-gray-100 pb-2">
            Thông tin thương hiệu
          </h5>

          <div className="flex flex-col gap-1">
            <div className="flex items-center justify-between">
              <label
                htmlFor="edit-brand-name"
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
              id="edit-brand-name"
              type="text"
              name="name"
              value={name}
              onChange={handleChange}
              placeholder="Nhập tên thương hiệu"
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
              value={brand.slug ?? ""}
              readOnly
              className="border border-gray-200 bg-gray-50 text-gray-600 font-mono p-[8px_12px] text-[0.85rem] w-full outline-none rounded-sm cursor-not-allowed"
            />
          </div>
        </div>

        <div className="flex justify-start gap-4">
          <button
            disabled={isLoading}
            type="submit"
            className="px-5 py-2 bg-[#C62028] hover:bg-[#a81a21] text-white text-[0.9rem] font-medium rounded-sm cursor-pointer disabled:opacity-60"
          >
            {isLoading ? "Đang lưu..." : "Lưu thay đổi"}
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

export default EditBrand;
