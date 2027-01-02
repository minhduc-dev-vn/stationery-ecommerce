export interface User {
  id?: string;
  fullname: string;
  email: string;
  role?: number;
  password?: string;
  status?: number;
}

export interface RegisterPayload {
  fullname: string;
  email: string;
  password: string;
}

export interface UpdateProfilePayload {
  fullname: string;
  email: string;
}

export interface ChangePasswordPayload {
  currentPassword: string;
  newPassword: string;
}

export interface LoginResponse {
  token: string;
  id: string;
  email: string;
  fullname: string;
  role: number;
}

export interface Category {
  id?: string;
  name: string;
  slug?: string;
  status: number;
}

export interface Brand {
  id?: string;
  name: string;
  slug?: string;
}

export interface ProductImage {
  id: string;
  image: string;
  createdAt?: string;
}

export interface Product {
  id: string;
  name: string;
  slug: string;
  saleUnit: string;
  specification: string;
  description?: string;
  price: number;
  discount: number;
  stock: number;
  status: number;
  createdAt?: string;
  brand?: Brand;
  category?: Category;
  totalSold?: number;
  images: ProductImage[];
}

export interface Address {
  id?: string;
  fullname: string;
  phone: string;
  speaddress: string;
  ward: string;
  city: string;
  user?: string;
}

export interface Order {
  id: string;
  orderCode: string;
  userId: string;
  fullname: string;
  phone: string;
  speaddress: string;
  city: string;
  ward: string;
  accountEmail: string;
  paymethod: string;
  items: ProductBuy[];
  status: number;
  subtotal?: number;
  voucherCode?: string | null;
  voucherDiscount?: number;
  total: number;
  createdAt: string;
}

export interface ProductBuy {
  id?: string;
  productId: string;
  name: string;
  saleUnit: string;
  specification: string;
  images: string[];
  quantity: number;
  price: number;
  discount: number;
}

export interface OrderAdd {
  fullname: string;
  phone: string;
  speaddress: string;
  city: string;
  ward: string;
  paymethod: string;
  voucherCode?: string;
  expectedTotal?: number;
  items: {
    productId: string;
    quantity: number;
  }[];
}

export type VoucherDiscountType = "PERCENTAGE" | "FIXED_AMOUNT";
export type VoucherStatusCode =
  | "UPCOMING"
  | "ACTIVE"
  | "EXPIRED"
  | "EXHAUSTED"
  | "PAUSED";

export interface Voucher {
  id: string;
  code: string;
  name: string;
  description?: string | null;
  discountType: VoucherDiscountType;
  discountValue: number;
  minOrderAmount: number;
  maxDiscountAmount?: number | null;
  usageLimit: number;
  perUserLimit: number;
  usedCount: number;
  remainingCount: number;
  startAt: string;
  endAt: string;
  active: boolean;
  status: VoucherStatusCode;
  hasUsageHistory?: boolean;
  userUsedCount?: number | null;
  createdAt?: string;
  updatedAt?: string;
}

export interface VoucherFormPayload {
  code: string;
  name: string;
  description?: string;
  discountType: VoucherDiscountType;
  discountValue: number;
  minOrderAmount: number;
  maxDiscountAmount?: number | null;
  usageLimit: number;
  perUserLimit: number;
  startAt: string;
  endAt: string;
  active: boolean;
}

export interface VoucherUsageItem {
  id: string;
  voucherId: string;
  voucherCode: string;
  orderId: string;
  orderCode: string;
  userId: string;
  userEmail: string;
  userFullname: string;
  discountAmount: number;
  status: "RESERVED" | "USED" | "RELEASED" | "REFUNDED";
  createdAt: string;
  updatedAt: string;
}

export interface VoucherValidateResponse {
  valid: boolean;
  voucherCode: string;
  voucherName: string;
  discountType: VoucherDiscountType;
  discountValue: number;
  maxDiscountAmount?: number | null;
  minOrderAmount: number;
  subtotal: number;
  discountAmount: number;
  finalTotal: number;
  message: string;
}

export interface Payment {
  id?: string;
  orderId: string;
  orderCode: string;
  paymethod: string;
  amount: number;
  transactionId: string;
  status: number;
  createdAt: string;
}

export interface ProductInCart {
  id: string;
  productId: string;
  name: string;
  saleUnit: string;
  specification: string;
  slug: string;
  images: string[];
  price: number;
  discount: number;
  stock: number;
  quantity: number;
}

export interface Cart {
  id?: string;
  user?: string;
  items: ProductInCart[];
}

export type Ward = {
  name: string;
  mergedFrom: string[];
};

export type Province = {
  id: string;
  province: string;
  wards: Ward[];
};
