import { useEffect, useRef, useState } from "react";
import toast from "react-hot-toast";
import { FiUploadCloud, FiX } from "react-icons/fi";
import { Link, useNavigate } from "react-router-dom";
import { getApiErrorMessage } from "../../../api/httpClient";
import useAddProduct from "../../../hooks/admin/useAddProduct";
import useGetBrandsAll from "../../../hooks/admin/useGetBrandsAll";
import useGetCategories1 from "../../../hooks/admin/useGetCategories1";
import {
  ALLOWED_SALE_UNITS,
  formatVnd,
  MAX_PRODUCT_IMAGES,
  MAX_PRODUCT_NAME_LENGTH,
  MAX_PRODUCT_PRICE,
  MAX_PRODUCT_SPEC_LENGTH,
  MAX_PRODUCT_STOCK,
  validateImageFileClient,
} from "../../../utils/productUtils";

interface FormErrors {
  name?: string;
  categoryId?: string;
  brandId?: string;
  saleUnit?: string;
  specification?: string;
  price?: string;
  discount?: string;
  stock?: string;
  description?: string;
  status?: string;
  images?: string;
}

interface PreviewItem {
  file: File;
  url: string;
}

function AddProduct() {
  const navigate = useNavigate();
  const { addProduct, isLoading } = useAddProduct();
  const { categories } = useGetCategories1();
  const { brands } = useGetBrandsAll();

  const [data, setData] = useState({
    name: "",
    categoryId: "",
    brandId: "",
    saleUnit: "cây",
    specification: "",
    price: "",
    discount: "0",
    stock: "0",
    description: "",
    status: "1",
  });
  const [previews, setPreviews] = useState<PreviewItem[]>([]);
  const [errors, setErrors] = useState<FormErrors>({});
  const previewsRef = useRef<PreviewItem[]>([]);

  useEffect(() => {
    previewsRef.current = previews;
  }, [previews]);

  useEffect(() => {
    return () => {
      previewsRef.current.forEach((item) => URL.revokeObjectURL(item.url));
    };
  }, []);

  const handleChange = (
    e: React.ChangeEvent<
      HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement
    >
  ) => {
    const { name, value } = e.target;
    setData((prev) => ({ ...prev, [name]: value }));
    setErrors((prev) => ({ ...prev, [name]: undefined }));
  };

  const handleSelectImages = (e: React.ChangeEvent<HTMLInputElement>) => {
    const incoming = e.target.files ? Array.from(e.target.files) : [];
    e.target.value = "";
    if (incoming.length === 0) return;

    if (previews.length + incoming.length > MAX_PRODUCT_IMAGES) {
      const msg = `Tối đa ${MAX_PRODUCT_IMAGES} hình ảnh cho mỗi sản phẩm.`;
      setErrors((prev) => ({ ...prev, images: msg }));
      toast.error(msg);
      return;
    }

    const validItems: PreviewItem[] = [];
    for (const file of incoming) {
      const errMsg = validateImageFileClient(file);
      if (errMsg) {
        setErrors((prev) => ({ ...prev, images: errMsg }));
        toast.error(errMsg);
        return;
      }
      validItems.push({ file, url: URL.createObjectURL(file) });
    }

    setPreviews((prev) => [...prev, ...validItems]);
    setErrors((prev) => ({ ...prev, images: undefined }));
  };

  const handleRemovePreview = (index: number) => {
    setPreviews((prev) => {
      const target = prev[index];
      if (target) {
        URL.revokeObjectURL(target.url);
      }
      return prev.filter((_, idx) => idx !== index);
    });
  };

  const parseStrictInteger = (raw: string): number | null => {
    const cleaned = raw.trim();
    if (!/^\d+$/.test(cleaned)) return null;
    const num = Number(cleaned);
    if (!Number.isSafeInteger(num)) return null;
    return num;
  };

  const validateForm = (): boolean => {
    const nextErrors: FormErrors = {};
    const normalizedName = data.name.trim().replace(/\s+/g, " ");
    const normalizedSpec = data.specification.trim().replace(/\s+/g, " ");
    const normalizedDesc = data.description.trim();

    if (!normalizedName) {
      nextErrors.name = "Vui lòng nhập tên sản phẩm.";
    } else if (normalizedName.length > MAX_PRODUCT_NAME_LENGTH) {
      nextErrors.name = `Tên sản phẩm không được vượt quá ${MAX_PRODUCT_NAME_LENGTH} ký tự.`;
    } else if (!/[\p{L}\p{N}]/u.test(normalizedName)) {
      nextErrors.name =
        "Tên sản phẩm phải chứa ít nhất một chữ cái hoặc chữ số.";
    }

    if (!data.categoryId) {
      nextErrors.categoryId = "Vui lòng chọn danh mục.";
    }
    if (!data.brandId) {
      nextErrors.brandId = "Vui lòng chọn thương hiệu.";
    }

    const selectedCategory = categories.find((c) => c.id === data.categoryId);
    if (
      selectedCategory &&
      selectedCategory.status === 0 &&
      data.status === "1"
    ) {
      nextErrors.status =
        "Không thể đặt trạng thái Đang bán khi danh mục đã chọn đang bị ẩn.";
    }

    if (
      !ALLOWED_SALE_UNITS.includes(
        data.saleUnit as (typeof ALLOWED_SALE_UNITS)[number]
      )
    ) {
      nextErrors.saleUnit = "Đơn vị bán không hợp lệ.";
    }

    if (!normalizedSpec) {
      nextErrors.specification = "Vui lòng nhập quy cách sản phẩm.";
    } else if (normalizedSpec.length > MAX_PRODUCT_SPEC_LENGTH) {
      nextErrors.specification = `Quy cách không được vượt quá ${MAX_PRODUCT_SPEC_LENGTH} ký tự.`;
    }

    const parsedPrice = parseStrictInteger(data.price);
    if (parsedPrice === null || parsedPrice <= 0) {
      nextErrors.price = "Giá bán gốc phải là số nguyên dương (VNĐ).";
    } else if (parsedPrice > MAX_PRODUCT_PRICE) {
      nextErrors.price = `Giá bán gốc không được vượt quá ${formatVnd(MAX_PRODUCT_PRICE)}.`;
    }

    const parsedDiscount =
      data.discount.trim() === "" ? 0 : parseStrictInteger(data.discount);
    if (parsedDiscount === null || parsedDiscount < 0) {
      nextErrors.discount = "Số tiền giảm phải là số nguyên không âm (VNĐ).";
    } else if (parsedPrice !== null && parsedDiscount > parsedPrice) {
      nextErrors.discount = "Số tiền giảm không được lớn hơn giá bán gốc.";
    }

    const parsedStock = parseStrictInteger(data.stock);
    if (parsedStock === null || parsedStock < 0) {
      nextErrors.stock = "Tồn kho ban đầu phải là số nguyên không âm.";
    } else if (parsedStock > MAX_PRODUCT_STOCK) {
      nextErrors.stock = `Tồn kho không được vượt quá ${MAX_PRODUCT_STOCK.toLocaleString("vi-VN")}.`;
    }

    if (!normalizedDesc) {
      nextErrors.description = "Vui lòng nhập mô tả sản phẩm.";
    }

    if (data.status !== "0" && data.status !== "1") {
      nextErrors.status = "Trạng thái không hợp lệ.";
    }

    if (previews.length === 0) {
      nextErrors.images = "Vui lòng tải lên ít nhất một hình ảnh hợp lệ.";
    }

    setErrors(nextErrors);
    return Object.keys(nextErrors).length === 0;
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (isLoading || !validateForm()) return;

    const formData = new FormData();
    const payload = {
      name: data.name.trim().replace(/\s+/g, " "),
      category: { id: data.categoryId },
      brand: { id: data.brandId },
      saleUnit: data.saleUnit,
      specification: data.specification.trim().replace(/\s+/g, " "),
      description: data.description.trim(),
      price: Number(data.price.trim()),
      discount: data.discount.trim() === "" ? 0 : Number(data.discount.trim()),
      stock: Number(data.stock.trim()),
      status: Number(data.status),
    };

    formData.append(
      "product",
      new Blob([JSON.stringify(payload)], { type: "application/json" })
    );
    previews.forEach((item) => formData.append("files", item.file));

    try {
      await addProduct(formData);
      navigate("/admin/products");
    } catch (err) {
      const msg = getApiErrorMessage(err, "Không thể thêm sản phẩm.");
      const lower = msg.toLowerCase();
      if (lower.includes("tên sản phẩm")) {
        setErrors((prev) => ({ ...prev, name: msg }));
      } else if (lower.includes("hình") || lower.includes("file") || lower.includes("dung lượng")) {
        setErrors((prev) => ({ ...prev, images: msg }));
      } else if (lower.includes("danh mục")) {
        setErrors((prev) => ({ ...prev, categoryId: msg }));
      } else if (lower.includes("thương hiệu")) {
        setErrors((prev) => ({ ...prev, brandId: msg }));
      } else if (lower.includes("đơn vị")) {
        setErrors((prev) => ({ ...prev, saleUnit: msg }));
      } else if (lower.includes("quy cách")) {
        setErrors((prev) => ({ ...prev, specification: msg }));
      } else if (lower.includes("giảm")) {
        setErrors((prev) => ({ ...prev, discount: msg }));
      } else if (lower.includes("giá")) {
        setErrors((prev) => ({ ...prev, price: msg }));
      }
      toast.error(msg);
    }
  };

  const priceNum = parseStrictInteger(data.price) ?? 0;
  const discountNum =
    data.discount.trim() === "" ? 0 : (parseStrictInteger(data.discount) ?? 0);
  const effectivePrice = Math.max(0, priceNum - discountNum);
  const normalizedNameLength = data.name.trim().replace(/\s+/g, " ").length;

  return (
    <div className="py-[25px] sm:px-[25px] px-[15px] bg-[#F1F4F9] min-h-[calc(100vh-65px)]">
      <form
        className="flex flex-col gap-5 w-full max-w-4xl"
        onSubmit={handleSubmit}
        noValidate
      >
        <div>
          <h2 className="text-xl font-bold text-[#4a4d55]">
            Thêm sản phẩm văn phòng phẩm
          </h2>
          <p className="text-xs text-gray-500 mt-1">
            Mỗi mã sản phẩm đại diện cho đúng một đơn vị bán và một quy cách đóng
            gói.
          </p>
        </div>

        {/* 1. Thông tin cơ bản */}
        <div className="md:p-[22px] p-[16px] bg-white rounded-md border border-gray-200 flex flex-col gap-4">
          <h5 className="font-bold text-[#4a4d55] border-b border-gray-100 pb-2">
            1. Thông tin cơ bản
          </h5>
          <div className="flex flex-col gap-1">
            <div className="flex items-center justify-between">
              <label
                htmlFor="add-product-name"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Tên sản phẩm <span className="text-red-500">*</span>
              </label>
              <span
                className={`text-xs ${
                  normalizedNameLength > MAX_PRODUCT_NAME_LENGTH
                    ? "text-red-600 font-semibold"
                    : "text-gray-400"
                }`}
              >
                {normalizedNameLength}/{MAX_PRODUCT_NAME_LENGTH}
              </span>
            </div>
            <input
              id="add-product-name"
              type="text"
              name="name"
              value={data.name}
              onChange={handleChange}
              placeholder="Ví dụ: Bút gel đen 0,5 mm"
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

        {/* 2. Danh mục và thương hiệu */}
        <div className="md:p-[22px] p-[16px] bg-white rounded-md border border-gray-200 flex flex-col gap-4">
          <h5 className="font-bold text-[#4a4d55] border-b border-gray-100 pb-2">
            2. Danh mục và thương hiệu
          </h5>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div className="flex flex-col gap-1">
              <label
                htmlFor="add-product-category"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Danh mục <span className="text-red-500">*</span>
              </label>
              <select
                id="add-product-category"
                name="categoryId"
                value={data.categoryId}
                onChange={handleChange}
                className={`border p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm bg-white ${
                  errors.categoryId
                    ? "border-red-500"
                    : "border-gray-300 focus:border-gray-500"
                }`}
              >
                <option value="">-- Chọn danh mục --</option>
                {categories.map((cat) => (
                  <option key={cat.id} value={cat.id}>
                    {cat.name}
                    {cat.status === 0 ? " (Đang ẩn)" : ""}
                  </option>
                ))}
              </select>
              {errors.categoryId && (
                <p className="text-xs text-red-600">{errors.categoryId}</p>
              )}
            </div>

            <div className="flex flex-col gap-1">
              <label
                htmlFor="add-product-brand"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Thương hiệu <span className="text-red-500">*</span>
              </label>
              <select
                id="add-product-brand"
                name="brandId"
                value={data.brandId}
                onChange={handleChange}
                className={`border p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm bg-white ${
                  errors.brandId
                    ? "border-red-500"
                    : "border-gray-300 focus:border-gray-500"
                }`}
              >
                <option value="">-- Chọn thương hiệu --</option>
                {brands.map((br) => (
                  <option key={br.id} value={br.id}>
                    {br.name}
                  </option>
                ))}
              </select>
              {errors.brandId && (
                <p className="text-xs text-red-600">{errors.brandId}</p>
              )}
            </div>
          </div>
        </div>

        {/* 3. Đơn vị bán và quy cách */}
        <div className="md:p-[22px] p-[16px] bg-white rounded-md border border-gray-200 flex flex-col gap-4">
          <h5 className="font-bold text-[#4a4d55] border-b border-gray-100 pb-2">
            3. Đơn vị bán và quy cách
          </h5>
          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            <div className="flex flex-col gap-1">
              <label
                htmlFor="add-product-sale-unit"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Đơn vị bán <span className="text-red-500">*</span>
              </label>
              <select
                id="add-product-sale-unit"
                name="saleUnit"
                value={data.saleUnit}
                onChange={handleChange}
                className={`border p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm bg-white ${
                  errors.saleUnit
                    ? "border-red-500"
                    : "border-gray-300 focus:border-gray-500"
                }`}
              >
                {ALLOWED_SALE_UNITS.map((unit) => (
                  <option key={unit} value={unit}>
                    {unit}
                  </option>
                ))}
              </select>
              {errors.saleUnit && (
                <p className="text-xs text-red-600">{errors.saleUnit}</p>
              )}
            </div>

            <div className="flex flex-col gap-1 md:col-span-2">
              <label
                htmlFor="add-product-spec"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Quy cách đóng gói <span className="text-red-500">*</span>
              </label>
              <input
                id="add-product-spec"
                type="text"
                name="specification"
                value={data.specification}
                onChange={handleChange}
                placeholder="Ví dụ: 1 bút bấm, mực đen, ngòi 0,5 mm"
                className={`border p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm ${
                  errors.specification
                    ? "border-red-500"
                    : "border-gray-300 focus:border-gray-500"
                }`}
              />
              {errors.specification && (
                <p className="text-xs text-red-600">{errors.specification}</p>
              )}
            </div>
          </div>
        </div>

        {/* 4. Giá bán và tồn kho */}
        <div className="md:p-[22px] p-[16px] bg-white rounded-md border border-gray-200 flex flex-col gap-4">
          <h5 className="font-bold text-[#4a4d55] border-b border-gray-100 pb-2">
            4. Giá bán và tồn kho
          </h5>
          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            <div className="flex flex-col gap-1">
              <label
                htmlFor="add-product-price"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Giá bán gốc (VNĐ) <span className="text-red-500">*</span>
              </label>
              <input
                id="add-product-price"
                type="number"
                min={1}
                step={1}
                name="price"
                value={data.price}
                onChange={handleChange}
                placeholder="Ví dụ: 15000"
                className={`border p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm ${
                  errors.price
                    ? "border-red-500"
                    : "border-gray-300 focus:border-gray-500"
                }`}
              />
              {errors.price && (
                <p className="text-xs text-red-600">{errors.price}</p>
              )}
            </div>

            <div className="flex flex-col gap-1">
              <label
                htmlFor="add-product-discount"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Số tiền giảm (VNĐ)
              </label>
              <input
                id="add-product-discount"
                type="number"
                min={0}
                step={1}
                name="discount"
                value={data.discount}
                onChange={handleChange}
                placeholder="0"
                className={`border p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm ${
                  errors.discount
                    ? "border-red-500"
                    : "border-gray-300 focus:border-gray-500"
                }`}
              />
              {errors.discount && (
                <p className="text-xs text-red-600">{errors.discount}</p>
              )}
            </div>

            <div className="flex flex-col gap-1">
              <label
                htmlFor="add-product-stock"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Tồn kho ban đầu <span className="text-red-500">*</span>
              </label>
              <input
                id="add-product-stock"
                type="number"
                min={0}
                step={1}
                name="stock"
                value={data.stock}
                onChange={handleChange}
                placeholder="0"
                className={`border p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm ${
                  errors.stock
                    ? "border-red-500"
                    : "border-gray-300 focus:border-gray-500"
                }`}
              />
              {errors.stock && (
                <p className="text-xs text-red-600">{errors.stock}</p>
              )}
            </div>
          </div>

          <div className="p-3 rounded-sm bg-slate-50 border border-slate-200 flex flex-wrap items-center justify-between gap-2 text-sm">
            <span className="text-gray-600">
              Giá bán thực tế sau giảm (<code>price - discount</code>):
            </span>
            <span
              data-testid="effective-price-preview"
              className="text-base font-bold text-[#C62028]"
            >
              {formatVnd(effectivePrice)} / {data.saleUnit}
            </span>
          </div>
        </div>

        {/* 5. Hình ảnh */}
        <div className="md:p-[22px] p-[16px] bg-white rounded-md border border-gray-200 flex flex-col gap-4">
          <div className="flex items-center justify-between border-b border-gray-100 pb-2">
            <h5 className="font-bold text-[#4a4d55]">5. Hình ảnh sản phẩm</h5>
            <span className="text-xs text-gray-500">
              {previews.length}/{MAX_PRODUCT_IMAGES} ảnh • JPG, PNG, WEBP (tối đa
              5MB/ảnh)
            </span>
          </div>

          <label
            htmlFor="add-product-images"
            className={`flex flex-col items-center justify-center gap-2 border-2 border-dashed rounded-md p-6 cursor-pointer transition-colors ${
              errors.images
                ? "border-red-400 bg-red-50/40"
                : "border-gray-300 hover:border-[#C62028] bg-gray-50/60"
            }`}
          >
            <FiUploadCloud size={28} className="text-gray-500" />
            <span className="text-sm font-medium text-gray-700">
              Chọn một hoặc nhiều hình ảnh sản phẩm
            </span>
            <span className="text-xs text-gray-500">
              Hỗ trợ định dạng JPG, PNG, WEBP • Dung lượng tối đa 5MB mỗi file
            </span>
            <input
              id="add-product-images"
              type="file"
              accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp"
              multiple
              onChange={handleSelectImages}
              className="hidden"
            />
          </label>

          {errors.images && (
            <p className="text-xs text-red-600">{errors.images}</p>
          )}

          {previews.length > 0 && (
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
              {previews.map((item, idx) => (
                <div
                  key={item.url}
                  className="relative group border border-gray-200 rounded-sm overflow-hidden bg-gray-50"
                >
                  <img
                    src={item.url}
                    alt={`Xem trước ${idx + 1}`}
                    className="w-full h-32 object-cover"
                  />
                  <button
                    type="button"
                    aria-label={`Bỏ ảnh xem trước ${idx + 1}`}
                    onClick={() => handleRemovePreview(idx)}
                    className="absolute top-1.5 right-1.5 bg-black/70 hover:bg-[#C62028] text-white rounded-full p-1 cursor-pointer"
                  >
                    <FiX size={14} />
                  </button>
                  <p className="px-2 py-1 text-[11px] text-gray-600 truncate bg-white border-t border-gray-100">
                    {item.file.name}
                  </p>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* 6. Mô tả và trạng thái */}
        <div className="md:p-[22px] p-[16px] bg-white rounded-md border border-gray-200 flex flex-col gap-4">
          <h5 className="font-bold text-[#4a4d55] border-b border-gray-100 pb-2">
            6. Mô tả và trạng thái
          </h5>

          <div className="flex flex-col gap-1">
            <label
              htmlFor="add-product-description"
              className="text-[0.9rem] font-medium text-gray-700"
            >
              Mô tả chi tiết <span className="text-red-500">*</span>
            </label>
            <textarea
              id="add-product-description"
              name="description"
              rows={4}
              value={data.description}
              onChange={handleChange}
              placeholder="Mô tả công dụng, chất liệu, cảm giác sử dụng của sản phẩm văn phòng phẩm..."
              className={`border p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm resize-y ${
                errors.description
                  ? "border-red-500"
                  : "border-gray-300 focus:border-gray-500"
              }`}
            />
            {errors.description && (
              <p className="text-xs text-red-600">{errors.description}</p>
            )}
          </div>

          <div className="flex flex-col gap-1">
            <label
              htmlFor="add-product-status"
              className="text-[0.9rem] font-medium text-gray-700"
            >
              Trạng thái hiển thị <span className="text-red-500">*</span>
            </label>
            <select
              id="add-product-status"
              name="status"
              value={data.status}
              onChange={handleChange}
              className={`border p-[8px_12px] text-[0.9rem] w-full outline-none rounded-sm bg-white ${
                errors.status
                  ? "border-red-500"
                  : "border-gray-300 focus:border-gray-500"
              }`}
            >
              <option value="1">Đang bán</option>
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
            className="px-5 py-2.5 bg-[#C62028] hover:bg-[#a81a21] text-white text-[0.9rem] font-medium rounded-sm cursor-pointer disabled:opacity-60"
          >
            {isLoading ? "Đang thêm..." : "Thêm sản phẩm"}
          </button>

          <Link
            to="/admin/products"
            className="px-5 py-2.5 bg-gray-500 hover:bg-gray-600 text-white text-[0.9rem] font-medium rounded-sm"
          >
            Quay lại
          </Link>
        </div>
      </form>
    </div>
  );
}

export default AddProduct;
