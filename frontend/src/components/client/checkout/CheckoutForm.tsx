import { useEffect, useMemo, useState } from "react";
import toast from "react-hot-toast";
import { Link, useNavigate } from "react-router-dom";
import { getApiErrorMessage } from "../../../api/httpClient";
import useAddOrder from "../../../hooks/client/useAddOrder";
import useGetAddresses from "../../../hooks/client/useGetAddresses";
import useGetCart from "../../../hooks/client/useGetCart";
import usePaymentMomo from "../../../hooks/client/usePaymentMomo";
import useGetCurrentUser from "../../../hooks/useGetCurrentUser";
import useGetProvinces from "../../../hooks/useGetProvincesVN";
import {
  FALLBACK_PRODUCT_IMAGE,
  formatVnd,
  resolveProductImageUrl,
} from "../../../utils/productUtils";
import { validatePhone } from "../../../utils/validatePhone";
import Loading from "../../Loading";
import BreadCrumb from "../BreadCrumb";

function CheckoutForm() {
  const navigate = useNavigate();
  const { user } = useGetCurrentUser("client");
  const { cart, isLoading: cartLoading } = useGetCart(user?.id || "");
  const { addresses } = useGetAddresses(user?.id || "");
  const { provinces } = useGetProvinces();
  const { addOrder, isLoading: isCreatingOrder } = useAddOrder();
  const { createPaymentMomo, isLoading: isCreatingMomo } = usePaymentMomo();

  const [selectedAddressId, setSelectedAddressId] = useState<string>("");
  const [form, setForm] = useState({
    fullname: "",
    phone: "",
    speaddress: "",
    city: "",
    ward: "",
  });
  const [paymethod, setPaymethod] = useState<"cod" | "momo">("cod");
  const [initializedAddr, setInitializedAddr] = useState(false);

  const items = cart?.items ?? [];
  const hasProvinces = Array.isArray(provinces) && provinces.length > 0;
  const isBusy = isCreatingOrder || isCreatingMomo;

  const selectedProvince = useMemo(
    () => provinces?.find((p) => p.province === form.city),
    [provinces, form.city]
  );

  const provinceWards = selectedProvince?.wards ?? [];
  const hasWardOptions = hasProvinces && provinceWards.length > 0;
  const hasCustomCity =
    Boolean(form.city.trim()) && hasProvinces && !selectedProvince;
  const hasCustomWard =
    Boolean(form.ward.trim()) &&
    hasWardOptions &&
    !provinceWards.some((w) => w.name === form.ward);

  // Tự động điền địa chỉ đầu tiên nếu khách đã lưu sổ địa chỉ
  useEffect(() => {
    if (!initializedAddr && addresses.length > 0) {
      const first = addresses[0];
      setSelectedAddressId(first.id || "");
      setForm({
        fullname: first.fullname || "",
        phone: first.phone || "",
        speaddress: first.speaddress || "",
        city: first.city || "",
        ward: first.ward || "",
      });
      setInitializedAddr(true);
    } else if (!initializedAddr && user?.fullname && !form.fullname) {
      setForm((prev) => ({ ...prev, fullname: user.fullname }));
    }
  }, [addresses, initializedAddr, user?.fullname, form.fullname]);

  const handleSelectSavedAddress = (addressId: string) => {
    setSelectedAddressId(addressId);
    if (!addressId) return;
    const found = addresses.find((a) => a.id === addressId);
    if (found) {
      setForm({
        fullname: found.fullname,
        phone: found.phone,
        speaddress: found.speaddress,
        city: found.city,
        ward: found.ward,
      });
    }
  };

  const subtotalOriginal = items.reduce(
    (sum, item) => sum + item.price * item.quantity,
    0
  );
  const totalDiscount = items.reduce(
    (sum, item) => sum + (item.discount || 0) * item.quantity,
    0
  );
  const grandTotal = Math.max(0, subtotalOriginal - totalDiscount);

  const hasInvalidItem = items.some(
    (item) => (item.stock ?? 0) <= 0 || item.quantity > item.stock
  );

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (isBusy) return;

    if (items.length === 0) {
      toast.error("Giỏ hàng của bạn đang trống.");
      return;
    }

    if (hasInvalidItem) {
      toast.error(
        "Có sản phẩm hết hàng hoặc vượt tồn kho. Vui lòng quay lại giỏ hàng để điều chỉnh."
      );
      return;
    }

    if (
      !form.fullname.trim() ||
      !form.speaddress.trim() ||
      !form.city.trim() ||
      !form.ward.trim()
    ) {
      toast.error("Vui lòng điền đầy đủ thông tin nhận hàng.");
      return;
    }

    if (!validatePhone(form.phone.trim())) {
      toast.error("Số điện thoại nhận hàng không hợp lệ.");
      return;
    }

    try {
      // Chỉ gửi productId và quantity; giá bán & tổng đơn do backend tính và chốt snapshot từ DB
      const created = await addOrder({
        fullname: form.fullname.trim(),
        phone: form.phone.trim(),
        speaddress: form.speaddress.trim(),
        city: form.city.trim(),
        ward: form.ward.trim(),
        paymethod,
        items: items.map((item) => ({
          productId: item.productId,
          quantity: item.quantity,
        })),
      });

      if (!created) return;

      if (paymethod === "cod") {
        toast.success(`Đặt hàng thành công! Mã đơn: ${created.orderCode}`);
        navigate(
          `/order-result?result=successful&orderCode=${encodeURIComponent(
            created.orderCode
          )}`
        );
        return;
      }

      // Luồng MoMo sandbox
      try {
        const momoRes = await createPaymentMomo(created.orderCode);
        if (momoRes?.payUrl) {
          window.location.href = momoRes.payUrl;
        } else {
          toast.error(
            momoRes?.message ||
              "Không nhận được liên kết thanh toán MoMo. Bạn có thể kiểm tra lại cấu hình MoMo sandbox."
          );
          navigate(
            `/order-result?result=pending&orderCode=${encodeURIComponent(
              created.orderCode
            )}`
          );
        }
      } catch (momoErr) {
        toast.error(
          getApiErrorMessage(
            momoErr,
            "Không thể khởi tạo thanh toán MoMo sandbox."
          )
        );
        navigate(
          `/order-result?result=pending&orderCode=${encodeURIComponent(
            created.orderCode
          )}`
        );
      }
    } catch (err) {
      toast.error(getApiErrorMessage(err, "Đặt hàng thất bại."));
    }
  };

  if (cartLoading) {
    return (
      <div className="py-16 bg-[#F8F9FB] min-h-[60vh]">
        <Loading height={50} size={40} color="#C62028" thickness={3} />
      </div>
    );
  }

  if (items.length === 0) {
    return (
      <div className="bg-[#F8F9FB] min-h-[60vh] py-16 px-4">
        <div className="max-w-lg mx-auto bg-white border border-gray-200 rounded-md p-8 text-center space-y-4">
          <h1 className="text-xl font-bold text-gray-900">
            Giỏ hàng đang trống
          </h1>
          <p className="text-sm text-gray-600">
            Vui lòng thêm sản phẩm vào giỏ trước khi tiến hành thanh toán.
          </p>
          <Link
            to="/products/all"
            className="inline-block px-5 py-2.5 bg-[#C62028] text-white text-sm font-semibold rounded-sm"
          >
            Xem sản phẩm văn phòng phẩm
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="bg-[#F8F9FB] min-h-[75vh] pb-14">
      <BreadCrumb
        items={[
          { name: "Trang chủ", href: "/" },
          { name: "Giỏ hàng", href: "/cart" },
          { name: "Đặt hàng & Thanh toán" },
        ]}
      />

      <form
        onSubmit={handleSubmit}
        className="max-w-[1200px] mx-auto px-[15px] grid grid-cols-1 lg:grid-cols-12 gap-6 items-start"
      >
        {/* Cột trái: Thông tin nhận hàng + Phương thức thanh toán */}
        <div className="lg:col-span-7 space-y-5">
          <div className="bg-white border border-gray-200 rounded-md p-5 space-y-4">
            <div className="flex items-center justify-between flex-wrap gap-2 border-b border-gray-100 pb-2.5">
              <h2 className="text-base font-bold text-gray-900">
                1. Thông tin giao hàng
              </h2>
              <Link
                to="/address"
                className="text-xs font-medium text-[#C62028] hover:underline"
              >
                Quản lý sổ địa chỉ
              </Link>
            </div>

            {addresses.length > 0 && (
              <div className="space-y-1.5">
                <label
                  htmlFor="saved-address-select"
                  className="text-xs font-semibold text-gray-600"
                >
                  Chọn nhanh từ sổ địa chỉ đã lưu
                </label>
                <select
                  id="saved-address-select"
                  value={selectedAddressId}
                  onChange={(e) => handleSelectSavedAddress(e.target.value)}
                  className="w-full border border-gray-300 rounded-sm px-3 py-2 text-sm bg-gray-50 outline-none focus:border-gray-500"
                >
                  <option value="">-- Nhập địa chỉ giao hàng mới --</option>
                  {addresses.map((addr) => (
                    <option key={addr.id} value={addr.id}>
                      {addr.fullname} ({addr.phone}) — {addr.speaddress},{" "}
                      {addr.ward}, {addr.city}
                    </option>
                  ))}
                </select>
              </div>
            )}

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
              <div className="space-y-1">
                <label
                  htmlFor="checkout-fullname"
                  className="text-sm font-medium text-gray-700"
                >
                  Họ tên người nhận <span className="text-red-500">*</span>
                </label>
                <input
                  id="checkout-fullname"
                  type="text"
                  required
                  value={form.fullname}
                  onChange={(e) =>
                    setForm((prev) => ({ ...prev, fullname: e.target.value }))
                  }
                  placeholder="Nguyễn Văn A"
                  className="w-full border border-gray-300 rounded-sm px-3 py-2 text-sm outline-none focus:border-gray-500"
                />
              </div>

              <div className="space-y-1">
                <label
                  htmlFor="checkout-phone"
                  className="text-sm font-medium text-gray-700"
                >
                  Số điện thoại <span className="text-red-500">*</span>
                </label>
                <input
                  id="checkout-phone"
                  type="tel"
                  required
                  value={form.phone}
                  onChange={(e) =>
                    setForm((prev) => ({ ...prev, phone: e.target.value }))
                  }
                  placeholder="0901234567"
                  className="w-full border border-gray-300 rounded-sm px-3 py-2 text-sm outline-none focus:border-gray-500"
                />
              </div>

              <div className="sm:col-span-2 space-y-1">
                <label
                  htmlFor="checkout-speaddress"
                  className="text-sm font-medium text-gray-700"
                >
                  Địa chỉ cụ thể <span className="text-red-500">*</span>
                </label>
                <input
                  id="checkout-speaddress"
                  type="text"
                  required
                  value={form.speaddress}
                  onChange={(e) =>
                    setForm((prev) => ({ ...prev, speaddress: e.target.value }))
                  }
                  placeholder="Số nhà, tên đường..."
                  className="w-full border border-gray-300 rounded-sm px-3 py-2 text-sm outline-none focus:border-gray-500"
                />
              </div>

              <div className="space-y-1">
                <label
                  htmlFor="checkout-city"
                  className="text-sm font-medium text-gray-700"
                >
                  Tỉnh / Thành phố <span className="text-red-500">*</span>
                </label>
                {hasProvinces ? (
                  <select
                    id="checkout-city"
                    required
                    value={form.city}
                    onChange={(e) =>
                      setForm((prev) => ({
                        ...prev,
                        city: e.target.value,
                        ward: "",
                      }))
                    }
                    className="w-full border border-gray-300 rounded-sm px-3 py-2 text-sm bg-white outline-none focus:border-gray-500"
                  >
                    <option value="">Chọn Tỉnh/Thành phố</option>
                    {hasCustomCity && (
                      <option value={form.city}>{form.city} (đã lưu)</option>
                    )}
                    {provinces.map((p) => (
                      <option key={p.id} value={p.province}>
                        {p.province}
                      </option>
                    ))}
                  </select>
                ) : (
                  <input
                    id="checkout-city"
                    type="text"
                    required
                    value={form.city}
                    onChange={(e) =>
                      setForm((prev) => ({ ...prev, city: e.target.value }))
                    }
                    placeholder="TP. Hồ Chí Minh"
                    className="w-full border border-gray-300 rounded-sm px-3 py-2 text-sm outline-none focus:border-gray-500"
                  />
                )}
              </div>

              <div className="space-y-1">
                <label
                  htmlFor="checkout-ward"
                  className="text-sm font-medium text-gray-700"
                >
                  Phường / Xã <span className="text-red-500">*</span>
                </label>
                {hasWardOptions ? (
                  <select
                    id="checkout-ward"
                    required
                    value={form.ward}
                    onChange={(e) =>
                      setForm((prev) => ({ ...prev, ward: e.target.value }))
                    }
                    className="w-full border border-gray-300 rounded-sm px-3 py-2 text-sm bg-white outline-none focus:border-gray-500"
                  >
                    <option value="">Chọn Phường/Xã</option>
                    {hasCustomWard && (
                      <option value={form.ward}>{form.ward} (đã lưu)</option>
                    )}
                    {provinceWards.map((w, idx) => (
                      <option key={idx} value={w.name}>
                        {w.name}
                      </option>
                    ))}
                  </select>
                ) : (
                  <input
                    id="checkout-ward"
                    type="text"
                    required
                    value={form.ward}
                    onChange={(e) =>
                      setForm((prev) => ({ ...prev, ward: e.target.value }))
                    }
                    placeholder="Phường Bến Nghé"
                    className="w-full border border-gray-300 rounded-sm px-3 py-2 text-sm outline-none focus:border-gray-500"
                  />
                )}
              </div>
            </div>
          </div>

          <div className="bg-white border border-gray-200 rounded-md p-5 space-y-3">
            <h2 className="text-base font-bold text-gray-900 border-b border-gray-100 pb-2.5">
              2. Phương thức thanh toán
            </h2>

            <label className="flex items-start gap-3 p-3.5 rounded-sm border cursor-pointer hover:bg-gray-50 border-gray-200">
              <input
                type="radio"
                name="paymethod"
                value="cod"
                checked={paymethod === "cod"}
                onChange={() => setPaymethod("cod")}
                className="mt-1 accent-[#C62028]"
              />
              <div>
                <p className="text-sm font-semibold text-gray-900">
                  Thanh toán khi nhận hàng (COD)
                </p>
                <p className="text-xs text-gray-500 mt-0.5">
                  Kiểm tra đơn văn phòng phẩm và thanh toán tiền mặt trực tiếp
                  khi nhận hàng.
                </p>
              </div>
            </label>

            <label className="flex items-start gap-3 p-3.5 rounded-sm border cursor-pointer hover:bg-gray-50 border-gray-200">
              <input
                type="radio"
                name="paymethod"
                value="momo"
                checked={paymethod === "momo"}
                onChange={() => setPaymethod("momo")}
                className="mt-1 accent-[#C62028]"
              />
              <div>
                <p className="text-sm font-semibold text-gray-900">
                  Ví điện tử MoMo (Sandbox)
                </p>
                <p className="text-xs text-gray-500 mt-0.5">
                  Chuyển hướng sang cổng MoMo sandbox; đơn hàng được xác nhận và
                  trừ tồn kho sau khi IPN xác minh chữ ký thành công.
                </p>
              </div>
            </label>
          </div>
        </div>

        {/* Cột phải: Tóm tắt sản phẩm & đặt hàng */}
        <div className="lg:col-span-5 bg-white border border-gray-200 rounded-md p-5 space-y-4 sticky top-24">
          <h2 className="text-base font-bold text-gray-900 border-b border-gray-100 pb-2.5">
            Đơn hàng của bạn ({items.length} mặt hàng)
          </h2>

          <div className="divide-y divide-gray-100 max-h-80 overflow-y-auto pr-1">
            {items.map((item) => {
              const unitEffective = Math.max(
                0,
                item.price - (item.discount || 0)
              );
              const imgUrl = resolveProductImageUrl(item.images?.[0]);
              return (
                <div
                  key={item.id}
                  className="py-3 flex gap-3 items-start justify-between"
                >
                  <div className="flex gap-2.5 min-w-0">
                    <img
                      src={imgUrl}
                      alt={item.name}
                      onError={(e) => {
                        const el = e.currentTarget;
                        if (!el.src.endsWith(FALLBACK_PRODUCT_IMAGE)) {
                          el.src = FALLBACK_PRODUCT_IMAGE;
                        }
                      }}
                      className="w-12 h-12 rounded border border-gray-200 object-cover shrink-0 bg-white"
                    />
                    <div className="min-w-0">
                      <p className="text-sm font-semibold text-gray-900 line-clamp-2">
                        {item.name}
                      </p>
                      <p className="text-xs text-gray-500">
                        {item.quantity} {item.saleUnit} • {item.specification}
                      </p>
                    </div>
                  </div>
                  <p className="text-sm font-bold text-gray-900 whitespace-nowrap">
                    {formatVnd(unitEffective * item.quantity)}
                  </p>
                </div>
              );
            })}
          </div>

          <div className="pt-3 border-t border-gray-100 space-y-1.5 text-sm">
            <div className="flex justify-between text-gray-600">
              <span>Tạm tính</span>
              <span>{formatVnd(subtotalOriginal)}</span>
            </div>
            {totalDiscount > 0 && (
              <div className="flex justify-between text-emerald-700">
                <span>Giảm giá sản phẩm</span>
                <span>-{formatVnd(totalDiscount)}</span>
              </div>
            )}
            <div className="flex justify-between text-gray-600">
              <span>Phí vận chuyển</span>
              <span className="text-emerald-700 font-medium">Miễn phí</span>
            </div>
          </div>

          <div className="pt-3 border-t border-gray-200 flex justify-between items-baseline">
            <span className="font-bold text-gray-900">Tổng thanh toán</span>
            <span
              data-testid="checkout-grand-total"
              className="text-xl font-extrabold text-[#C62028]"
            >
              {formatVnd(grandTotal)}
            </span>
          </div>

          <button
            type="submit"
            data-testid="place-order-btn"
            disabled={isBusy || hasInvalidItem}
            className="w-full py-3 bg-[#C62028] hover:bg-[#a91a21] text-white text-sm font-bold rounded-sm cursor-pointer disabled:opacity-50"
          >
            {isBusy
              ? "Đang xử lý đơn hàng..."
              : paymethod === "momo"
              ? "Đặt hàng & Thanh toán MoMo"
              : "Đặt hàng (COD)"}
          </button>
        </div>
      </form>
    </div>
  );
}

export default CheckoutForm;
