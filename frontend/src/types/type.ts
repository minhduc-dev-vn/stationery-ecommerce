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

export interface Author {
  id?: string;
  fullname: string;
  slug?: string;
}

export interface Publisher {
  id?: string;
  name: string;
  slug?: string;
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

export interface Book {
  id: string;
  images: ImageBook[];
  title: string;
  price: number;
  discount: number;
  description: string;
  publicationDate: string;
  numberOfPages: number;
  weight: number;
  width: number;
  length: number;
  thickness: number;
  slug: string;
  status: number;
  stock: number;
  category: Category;
  author: Author;
  publisher: Publisher;
  totalSold?: number;
}

export interface ImageBook {
  id: string;
  image: string;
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
  items: {
    productId: string;
    quantity: number;
  }[];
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
