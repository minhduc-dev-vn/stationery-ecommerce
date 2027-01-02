import { useEffect, useRef, useState } from "react";
import toast from "react-hot-toast";
import { FiRefreshCw, FiTrash2, FiUploadCloud, FiX } from "react-icons/fi";
import { Link, useNavigate, useParams } from "react-router-dom";
import { getApiErrorMessage } from "../../../api/httpClient";
import useDeleteProductImage from "../../../hooks/admin/useDeleteProductImage";
import useGetBrandsAll from "../../../hooks/admin/useGetBrandsAll";
import useGetCategories1 from "../../../hooks/admin/useGetCategories1";
import useGetProduct from "../../../hooks/admin/useGetProduct";
import useReplaceProductImage from "../../../hooks/admin/useReplaceProductImage";
import useUpdateProduct from "../../../hooks/admin/useUpdateProduct";
import {
  ALLOWED_SALE_UNITS,
  confirmProductStatusChange,
  FALLBACK_PRODUCT_IMAGE,
  formatVnd,
  MAX_PRODUCT_IMAGES,
  MAX_PRODUCT_NAME_LENGTH,
  MAX_PRODUCT_PRICE,
  MAX_PRODUCT_SPEC_LENGTH,
  MAX_PRODUCT_STOCK,
  resolveProductImageUrl,
  validateImageFileClient,
} from "../../../utils/productUtils";
import Loading from "../../Loading";
import type { Product } from "../../../types/type";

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

const mapProductToFormData = (p: Product) => ({
  name: p.name ?? "",
  categoryId: p.category?.id ?? "",
  brandId: p.brand?.id ?? "",
  saleUnit: p.saleUnit ?? "cây",
  specification: p.specification ?? "",
  price: String(p.price ?? 0),
  discount: String(p.discount ?? 0),
  stock: String(p.stock ?? 0),
  description: p.description ?? "",
  status: String(p.status ?? 1),
});

function EditProduct() {
  const { id } = useParams();
  const navigate = useNavigate();

  const {
    product,
    isLoading: isLoadingProduct,
    error,
  } = useGetProduct(id);
  const { categories } = useGetCategories1();
  const { brands } = useGetBrandsAll();
  const { updateProduct, isLoading } = useUpdateProduct(id ?? "");
  const { replaceProductImage, isLoading: isReplacingImage } =
    useReplaceProductImage();
  const { deleteProductImage, isLoading: isDeletingImage } =
    useDeleteProductImage();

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
  const [newPreviews, setNewPreviews] = useState<PreviewItem[]>([]);
  const [errors, setErrors] = useState<FormErrors>({});
  const [isConfirming, setIsConfirming] = useState(false);
  const previewsRef = useRef<PreviewItem[]>([]);
  const initializedProductIdRef = useRef<string | null>(null);
  const isBusy =
    isLoading || isConfirming || isReplacingImage || isDeletingImage;

  useEffect(() => {
    previewsRef.current = newPreviews;
  }, [newPreviews]);

  useEffect(() => {
    return () => {
      previewsRef.current.forEach((item) => URL.revokeObjectURL(item.url));
    };
  }, []);

  // Khi chuyển sang productId khác: dọn ảnh chọn tạm và lỗi cũ để chuẩn bị khởi tạo lại form
  useEffect(() => {
    if (id !== initializedProductIdRef.current) {
      previewsRef.current.forEach((item) => URL.revokeObjectURL(item.url));
      setNewPreviews([]);
      setErrors({});
    }
  }, [id]);

  // Chỉ khởi tạo form một lần cho mỗi product.id; không ghi đè dữ liệu chưa lưu khi SWR cập nhật lại danh sách ảnh
  useEffect(() => {
    if (
      product &&
      product.id === id &&
      initializedProductIdRef.current !== product.id
    ) {
      setData(mapProductToFormData(product));
      initializedProductIdRef.current = product.id;
    }
  }, [product, id]);

  const handleChange = (
    e: React.ChangeEvent<
      HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement
    >
  ) => {
    const { name, value } = e.target;
    setData((prev) => ({ ...prev, [name]: value }));
    setErrors((prev) => ({ ...prev, [name]: undefined }));
  };

  const existingImagesCount = product?.images?.length ?? 0;

  const handleSelectNewImages = (e: React.ChangeEvent<HTMLInputElement>) => {
    const incoming = e.target.files ? Array.from(e.target.files) : [];
    e.target.value = "";
    if (isBusy || incoming.length === 0) return;

    if (
      existingImagesCount + newPreviews.length + incoming.length >
      MAX_PRODUCT_IMAGES
    ) {
      const msg = `Tổng số hình ảnh của sản phẩm không được vượt quá ${MAX_PRODUCT_IMAGES}.`;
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

    setNewPreviews((prev) => [...prev, ...validItems]);
    setErrors((prev) => ({ ...prev, images: undefined }));
  };

  const handleRemoveNewPreview = (index: number) => {
    if (isBusy) return;
    setNewPreviews((prev) => {
      const target = prev[index];
      if (target) {
        URL.revokeObjectURL(target.url);
      }
      return prev.filter((_, idx) => idx !== index);
    });
  };

  const handleReplaceExistingImage = async (
    imageId: string,
    e: React.ChangeEvent<HTMLInputElement>
  ) => {
    const file = e.target.files?.[0];
    e.target.value = "";
    if (isBusy || !file || !id) return;

    const errMsg = validateImageFileClient(file);
    if (errMsg) {
      toast.error(errMsg);
      return;
    }

    try {
      // useReplaceProductImage đã tự động revalidate cache SWR (/api/product*) đúng 1 lần
      await replaceProductImage(id, imageId, file);
    } catch (err) {
      toast.error(getApiErrorMessage(err, "Không thể thay thế hình ảnh."));
    }
  };

  const handleDeleteExistingImage = async (imageId: string) => {
    if (isBusy || !id) return;
    try {
      // useDeleteProductImage đã tự động revalidate cache SWR (/api/product*) đúng 1 lần
      await deleteProductImage(imageId, id);
    } catch (err) {
      toast.error(getApiErrorMessage(err, "Không thể xóa hình ảnh."));
    }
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
      nextErrors.stock = "Tồn kho phải là số nguyên không âm.";
    } else if (parsedStock > MAX_PRODUCT_STOCK) {
      nextErrors.stock = `Tồn kho không được vượt quá ${MAX_PRODUCT_STOCK.toLocaleString("vi-VN")}.`;
    }

    if (!normalizedDesc) {
      nextErrors.description = "Vui lòng nhập mô tả sản phẩm.";
    }

    if (data.status !== "0" && data.status !== "1") {
      nextErrors.status = "Trạng thái không hợp lệ.";
    }

    if (data.status === "1" && existingImagesCount + newPreviews.length === 0) {
      nextErrors.images = "Sản phẩm đang bán phải có ít nhất một hình ảnh.";
    }

    setErrors(nextErrors);
    return Object.keys(nextErrors).length === 0;
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (isBusy || !validateForm()) return;

    const normalizedName = data.name.trim().replace(/\s+/g, " ");
    const nextStatus = Number(data.status);
    const previousStatus = product?.status ?? 1;

    if (previousStatus !== nextStatus) {
      setIsConfirming(true);
      try {
        const confirmed = await confirmProductStatusChange(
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

    const formData = new FormData();
    const payload = {
      name: normalizedName,
      category: { id: data.categoryId },
      brand: { id: data.brandId },
      saleUnit: data.saleUnit,
      specification: data.specification.trim().replace(/\s+/g, " "),
      description: data.description.trim(),
      price: Number(data.price.trim()),
      discount: data.discount.trim() === "" ? 0 : Number(data.discount.trim()),
      stock: Number(data.stock.trim()),
      status: nextStatus,
    };

    formData.append(
      "product",
      new Blob([JSON.stringify(payload)], { type: "application/json" })
    );
    newPreviews.forEach((item) => formData.append("files", item.file));

    try {
      const updated = await updateProduct(formData);
      if (updated) {
        setData(mapProductToFormData(updated));
        initializedProductIdRef.current = updated.id;
      }
      previewsRef.current.forEach((item) => URL.revokeObjectURL(item.url));
      setNewPreviews([]);
      navigate("/admin/products");
    } catch (err) {
      const msg = getApiErrorMessage(err, "Không thể cập nhật sản phẩm.");
      const lower = msg.toLowerCase();
      if (lower.includes("tên sản phẩm")) {
        setErrors((prev) => ({ ...prev, name: msg }));
      } else if (lower.includes("đơn vị bán")) {
        setErrors((prev) => ({ ...prev, saleUnit: msg }));
      } else if (lower.includes("quy cách")) {
        setErrors((prev) => ({ ...prev, specification: msg }));
      } else if (lower.includes("danh mục")) {
        setErrors((prev) => ({ ...prev, status: msg }));
      } else if (lower.includes("hình") || lower.includes("file") || lower.includes("dung lượng")) {
        setErrors((prev) => ({ ...prev, images: msg }));
      }
      toast.error(msg);
    }
  };

  if (isLoadingProduct) {
    return (
      <div className="py-16 bg-[#F1F4F9] min-h-[calc(100vh-65px)]">
        <Loading height={60} size={42} color="#C62028" thickness={3} />
      </div>
    );
  }

  if (error || !product) {
    return (
      <div className="py-[25px] sm:px-[25px] px-[15px] bg-[#F1F4F9] min-h-[calc(100vh-65px)]">
        <div className="max-w-xl bg-white p-6 rounded-md border border-gray-200 flex flex-col gap-3">
          <h3 className="text-lg font-bold text-[#4a4d55]">
            Không tìm thấy sản phẩm
          </h3>
          <p className="text-sm text-gray-600">
            {getApiErrorMessage(
              error,
              "Sản phẩm không tồn tại hoặc đã bị xóa khỏi hệ thống."
            )}
          </p>
          <div>
            <Link
              to="/admin/products"
              className="inline-block px-4 py-2 bg-[#C62028] hover:bg-[#a81a21] text-white text-sm font-medium rounded-sm"
            >
              Quay lại danh sách sản phẩm
            </Link>
          </div>
        </div>
      </div>
    );
  }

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
            Chỉnh sửa sản phẩm
          </h2>
          <p className="text-xs text-gray-500 mt-1">
            Cập nhật thông tin sản phẩm, giá bán, trạng thái và hình ảnh. Các đơn
            hàng cũ vẫn giữ nguyên snapshot tại thời điểm đặt mua.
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
                htmlFor="edit-product-name"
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
              id="edit-product-name"
              type="text"
              name="name"
              value={data.name}
              onChange={handleChange}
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
              value={product.slug ?? ""}
              readOnly
              className="border border-gray-200 bg-gray-50 text-gray-600 font-mono p-[8px_12px] text-[0.85rem] w-full outline-none rounded-sm cursor-not-allowed"
            />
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
                htmlFor="edit-product-category"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Danh mục <span className="text-red-500">*</span>
              </label>
              <select
                id="edit-product-category"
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
                htmlFor="edit-product-brand"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Thương hiệu <span className="text-red-500">*</span>
              </label>
              <select
                id="edit-product-brand"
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

          <div className="p-3 rounded-sm bg-amber-50 border border-amber-200 text-xs text-amber-900 leading-relaxed">
            <strong>Lưu ý bảo toàn quy cách:</strong> Không thể đổi đơn vị bán
            khi sản phẩm còn tồn kho &gt; 0 hoặc đã phát sinh trong giỏ hàng/đơn
            hàng. Với sản phẩm đã có giao dịch, bạn chỉ được chỉnh sửa câu chữ
            mô tả quy cách (giữ nguyên thông số đóng gói); nếu cần đổi bản chất
            quy cách sang mặt hàng khác, hãy{" "}
            <Link
              to="/admin/add-product"
              className="underline font-semibold text-[#C62028]"
            >
              tạo mã sản phẩm mới
            </Link>
            .
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            <div className="flex flex-col gap-1">
              <label
                htmlFor="edit-product-sale-unit"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Đơn vị bán <span className="text-red-500">*</span>
              </label>
              <select
                id="edit-product-sale-unit"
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
                htmlFor="edit-product-spec"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Quy cách đóng gói <span className="text-red-500">*</span>
              </label>
              <input
                id="edit-product-spec"
                type="text"
                name="specification"
                value={data.specification}
                onChange={handleChange}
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
                htmlFor="edit-product-price"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Giá bán gốc (VNĐ) <span className="text-red-500">*</span>
              </label>
              <input
                id="edit-product-price"
                type="number"
                min={1}
                step={1}
                name="price"
                value={data.price}
                onChange={handleChange}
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
                htmlFor="edit-product-discount"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Số tiền giảm (VNĐ)
              </label>
              <input
                id="edit-product-discount"
                type="number"
                min={0}
                step={1}
                name="discount"
                value={data.discount}
                onChange={handleChange}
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
                htmlFor="edit-product-stock"
                className="text-[0.9rem] font-medium text-gray-700"
              >
                Số lượng tồn kho <span className="text-red-500">*</span>
              </label>
              <input
                id="edit-product-stock"
                type="number"
                min={0}
                step={1}
                name="stock"
                value={data.stock}
                onChange={handleChange}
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
              data-testid="edit-effective-price-preview"
              className="text-base font-bold text-[#C62028]"
            >
              {formatVnd(effectivePrice)} / {data.saleUnit}
            </span>
          </div>
        </div>

        {/* 5. Quản lý hình ảnh */}
        <div className="md:p-[22px] p-[16px] bg-white rounded-md border border-gray-200 flex flex-col gap-4">
          <div className="flex items-center justify-between border-b border-gray-100 pb-2">
            <h5 className="font-bold text-[#4a4d55]">5. Hình ảnh sản phẩm</h5>
            <span className="text-xs text-gray-500">
              Hiện có {existingImagesCount} ảnh • Sẽ thêm {newPreviews.length}{" "}
              ảnh (tối đa {MAX_PRODUCT_IMAGES})
            </span>
          </div>

          {/* Ảnh hiện có */}
          {product.images && product.images.length > 0 ? (
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
              {product.images.map((img, idx) => (
                <div
                  key={img.id}
                  data-image-id={img.id}
                  className="border border-gray-200 rounded-sm overflow-hidden bg-gray-50 flex flex-col"
                >
                  <img
                    src={resolveProductImageUrl(img.image)}
                    alt={`${product.name} - ảnh ${idx + 1}`}
                    onError={(e) => {
                      const el = e.currentTarget;
                      if (!el.src.endsWith(FALLBACK_PRODUCT_IMAGE)) {
                        el.src = FALLBACK_PRODUCT_IMAGE;
                      }
                    }}
                    className="w-full h-32 object-cover bg-white"
                  />
                  <div className="p-2 flex items-center justify-between gap-1 bg-white border-t border-gray-100">
                    <label
                      htmlFor={`replace-img-${img.id}`}
                      className={`inline-flex items-center gap-1 text-xs font-medium text-blue-700 hover:text-blue-900 cursor-pointer ${
                        isBusy ? "opacity-50 pointer-events-none" : ""
                      }`}
                    >
                      <FiRefreshCw size={13} /> Thay ảnh
                      <input
                        id={`replace-img-${img.id}`}
                        type="file"
                        accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp"
                        disabled={isBusy}
                        onChange={(e) => handleReplaceExistingImage(img.id, e)}
                        className="hidden"
                      />
                    </label>

                    <button
                      type="button"
                      disabled={isBusy}
                      aria-label={`Xóa ảnh ${idx + 1}`}
                      onClick={() => handleDeleteExistingImage(img.id)}
                      className="inline-flex items-center gap-1 text-xs font-medium text-red-600 hover:text-red-800 cursor-pointer disabled:opacity-50"
                    >
                      <FiTrash2 size={13} /> Xóa
                    </button>
                  </div>
                </div>
              ))}
            </div>
          ) : (
            <p className="text-sm text-amber-700 bg-amber-50 border border-amber-200 rounded-sm p-3">
              Sản phẩm hiện chưa có hình ảnh nào. Hãy tải thêm hình ảnh trước khi
              hiển thị bán.
            </p>
          )}

          {/* Thêm ảnh mới khi lưu */}
          <label
            htmlFor="edit-product-add-images"
            className={`flex flex-col items-center justify-center gap-2 border-2 border-dashed rounded-md p-5 cursor-pointer transition-colors ${
              errors.images
                ? "border-red-400 bg-red-50/40"
                : "border-gray-300 hover:border-[#C62028] bg-gray-50/60"
            }`}
          >
            <FiUploadCloud size={24} className="text-gray-500" />
            <span className="text-sm font-medium text-gray-700">
              Thêm hình ảnh mới (không làm mất ảnh cũ)
            </span>
            <span className="text-xs text-gray-500">
              JPG, PNG, WEBP • Tối đa 5MB mỗi file • Ảnh mới sẽ được lưu khi bấm
              &quot;Lưu thay đổi&quot;
            </span>
            <input
              id="edit-product-add-images"
              type="file"
              accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp"
              multiple
              disabled={isBusy}
              onChange={handleSelectNewImages}
              className="hidden"
            />
          </label>

          {errors.images && (
            <p className="text-xs text-red-600">{errors.images}</p>
          )}

          {newPreviews.length > 0 && (
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
              {newPreviews.map((item, idx) => (
                <div
                  key={item.url}
                  className="relative border border-emerald-300 rounded-sm overflow-hidden bg-emerald-50/30"
                >
                  <img
                    src={item.url}
                    alt={`Ảnh mới ${idx + 1}`}
                    className="w-full h-32 object-cover"
                  />
                  <button
                    type="button"
                    disabled={isBusy}
                    aria-label={`Bỏ ảnh mới ${idx + 1}`}
                    onClick={() => handleRemoveNewPreview(idx)}
                    className="absolute top-1.5 right-1.5 bg-black/70 hover:bg-[#C62028] text-white rounded-full p-1 cursor-pointer disabled:opacity-50"
                  >
                    <FiX size={14} />
                  </button>
                  <p className="px-2 py-1 text-[11px] text-emerald-800 truncate bg-white border-t border-emerald-100">
                    Mới: {item.file.name}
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
              htmlFor="edit-product-description"
              className="text-[0.9rem] font-medium text-gray-700"
            >
              Mô tả chi tiết <span className="text-red-500">*</span>
            </label>
            <textarea
              id="edit-product-description"
              name="description"
              rows={4}
              value={data.description}
              onChange={handleChange}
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
              htmlFor="edit-product-status"
              className="text-[0.9rem] font-medium text-gray-700"
            >
              Trạng thái hiển thị <span className="text-red-500">*</span>
            </label>
            <select
              id="edit-product-status"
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
            disabled={isBusy}
            type="submit"
            className="px-5 py-2.5 bg-[#C62028] hover:bg-[#a81a21] text-white text-[0.9rem] font-medium rounded-sm cursor-pointer disabled:opacity-60"
          >
            {isLoading ? "Đang lưu..." : "Lưu thay đổi"}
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

export default EditProduct;
