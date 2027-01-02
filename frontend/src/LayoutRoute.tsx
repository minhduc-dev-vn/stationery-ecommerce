import { lazy, Suspense } from "react";
import { Navigate, Route, Routes } from "react-router-dom";
import Loading from "./components/Loading";
import PrivateRoute from "./components/PrivateRoute";
import PublicRoute from "./components/PublicRoute";
import { STAFF_ROLES, USER_ROLE } from "./utils/auth";

// Code-splitting theo từng trang bằng React.lazy để giảm kích thước bundle khởi tạo
const HomePage = lazy(() => import("./pages/client/HomePage"));
const LoginPage = lazy(() => import("./pages/client/LoginPage"));
const RegisterPage = lazy(() => import("./pages/client/RegisterPage"));
const ProductCategoryPage = lazy(
  () => import("./pages/client/ProductCategoryPage")
);
const ProductSalePage = lazy(() => import("./pages/client/ProductSalePage"));
const ProductDetailPage = lazy(
  () => import("./pages/client/ProductDetailPage")
);
const AccountPage = lazy(() => import("./pages/client/AccountPage"));
const AddressPage = lazy(() => import("./pages/client/AddressPage"));
const OrderPage = lazy(() => import("./pages/client/OrderPage"));
const OrderDetailPage = lazy(() => import("./pages/client/OrderDetailPage"));
const CartPage = lazy(() => import("./pages/client/CartPage"));
const CheckoutPage = lazy(() => import("./pages/client/CheckoutPage"));
const OrderResultPage = lazy(() => import("./pages/client/OrderResultPage"));
const AboutPage = lazy(() => import("./pages/client/AboutPage"));
const ContactPage = lazy(() => import("./pages/client/ContactPage"));
const FaqPage = lazy(() => import("./pages/client/FaqPage"));
const ShippingPolicyPage = lazy(
  () => import("./pages/client/ShippingPolicyPage")
);
const ReturnPolicyPage = lazy(() => import("./pages/client/ReturnPolicyPage"));
const PaymentPolicyPage = lazy(
  () => import("./pages/client/PaymentPolicyPage")
);
const PrivacyPolicyPage = lazy(
  () => import("./pages/client/PrivacyPolicyPage")
);
const VouchersPage = lazy(() => import("./pages/client/VouchersPage"));

const LoginAdminPage = lazy(() => import("./pages/admin/LoginAdminPage"));
const DashboardPage = lazy(() => import("./pages/admin/DashboardPage"));
const AccountAdminPage = lazy(() => import("./pages/admin/AccountAdminPage"));
const CategoryPage = lazy(() => import("./pages/admin/CategoryPage"));
const AddCategoryPage = lazy(() => import("./pages/admin/AddCategoryPage"));
const EditCategoryPage = lazy(() => import("./pages/admin/EditCategoryPage"));
const BrandPage = lazy(() => import("./pages/admin/BrandPage"));
const AddBrandPage = lazy(() => import("./pages/admin/AddBrandPage"));
const EditBrandPage = lazy(() => import("./pages/admin/EditBrandPage"));
const ProductPage = lazy(() => import("./pages/admin/ProductPage"));
const AddProductPage = lazy(() => import("./pages/admin/AddProductPage"));
const EditProductPage = lazy(() => import("./pages/admin/EditProductPage"));
const InventoryPage = lazy(() => import("./pages/admin/InventoryPage"));
const AdminPage = lazy(() => import("./pages/admin/AdminPage"));
const AddAdminPage = lazy(() => import("./pages/admin/AddAdminPage"));
const EditAdminPage = lazy(() => import("./pages/admin/EditAdminPage"));
const CustomerPage = lazy(() => import("./pages/admin/CustomerPage"));
const AddCustomerPage = lazy(() => import("./pages/admin/AddCustomerPage"));
const EditCustomerPage = lazy(() => import("./pages/admin/EditCustomerPage"));
const OrderAdminPage = lazy(() => import("./pages/admin/OrderAdminPage"));
const OrderDetailAdminPage = lazy(
  () => import("./pages/admin/OrderDetailAdminPage")
);
const PaymentPage = lazy(() => import("./pages/admin/PaymentPage"));
const VoucherAdminPage = lazy(() => import("./pages/admin/VoucherAdminPage"));

function LayoutRoute() {
  return (
    <Suspense
      fallback={<Loading height={60} size={42} color="#C62028" thickness={3} />}
    >
      <Routes>
        {/* Khu vực công khai khách hàng */}
        <Route path="/" element={<HomePage />} />
        <Route
          path="/login"
          element={
            <PublicRoute type="client" redirectPath="/">
              <LoginPage />
            </PublicRoute>
          }
        />
        <Route
          path="/register"
          element={
            <PublicRoute type="client" redirectPath="/">
              <RegisterPage />
            </PublicRoute>
          }
        />

        {/* Danh mục, tìm kiếm, khuyến mãi và chi tiết sản phẩm văn phòng phẩm (T07) */}
        <Route path="/products/:slug" element={<ProductCategoryPage />} />
        <Route path="/product/:slug" element={<ProductDetailPage />} />
        <Route path="/sale" element={<ProductSalePage />} />
        <Route path="/vouchers" element={<VouchersPage />} />

        {/* Giới thiệu, hỗ trợ khách hàng và chính sách cửa hàng (T13) */}
        <Route path="/about" element={<AboutPage />} />
        <Route path="/contact" element={<ContactPage />} />
        <Route path="/faq" element={<FaqPage />} />
        <Route path="/shipping-policy" element={<ShippingPolicyPage />} />
        <Route path="/return-policy" element={<ReturnPolicyPage />} />
        <Route path="/payment-policy" element={<PaymentPolicyPage />} />
        <Route path="/privacy-policy" element={<PrivacyPolicyPage />} />
        <Route
          path="/books/:slug"
          element={<Navigate to="/products/all" replace />}
        />
        <Route
          path="/book/:slug"
          element={<Navigate to="/products/all" replace />}
        />

        {/* Khu vực yêu cầu đăng nhập CUSTOMER (role = 3) */}
        <Route
          path="/account"
          element={
            <PrivateRoute
              type="client"
              allowedRoles={[USER_ROLE.CUSTOMER]}
              redirectPath="/login"
            >
              <AccountPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/address"
          element={
            <PrivateRoute
              type="client"
              allowedRoles={[USER_ROLE.CUSTOMER]}
              redirectPath="/login"
            >
              <AddressPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/order"
          element={
            <PrivateRoute
              type="client"
              allowedRoles={[USER_ROLE.CUSTOMER]}
              redirectPath="/login"
            >
              <OrderPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/order/:code"
          element={
            <PrivateRoute
              type="client"
              allowedRoles={[USER_ROLE.CUSTOMER]}
              redirectPath="/login"
            >
              <OrderDetailPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/cart"
          element={
            <PrivateRoute
              type="client"
              allowedRoles={[USER_ROLE.CUSTOMER]}
              redirectPath="/login"
            >
              <CartPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/checkout"
          element={
            <PrivateRoute
              type="client"
              allowedRoles={[USER_ROLE.CUSTOMER]}
              redirectPath="/login"
            >
              <CheckoutPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/order-result"
          element={
            <PrivateRoute
              type="client"
              allowedRoles={[USER_ROLE.CUSTOMER]}
              redirectPath="/login"
            >
              <OrderResultPage />
            </PrivateRoute>
          }
        />

        {/* Đăng nhập quản trị & nhân viên */}
        <Route path="/admin" element={<Navigate to="/admin/login" replace />} />
        <Route
          path="/admin/login"
          element={
            <PublicRoute type="admin">
              <LoginAdminPage />
            </PublicRoute>
          }
        />

        {/* Dashboard & Thống kê: CHỈ ADMIN (role = 0) */}
        <Route
          path="/admin/dashboard"
          element={
            <PrivateRoute
              type="admin"
              allowedRoles={[USER_ROLE.ADMIN]}
              redirectPath="/admin/login"
            >
              <DashboardPage />
            </PrivateRoute>
          }
        />

        {/* Thông tin cá nhân quản trị: ADMIN, SALES_STAFF, WAREHOUSE_STAFF */}
        <Route
          path="/admin/account"
          element={
            <PrivateRoute
              type="admin"
              allowedRoles={STAFF_ROLES}
              redirectPath="/admin/login"
            >
              <AccountAdminPage />
            </PrivateRoute>
          }
        />

        {/* Sản phẩm quản trị: xem cho ADMIN, SALES_STAFF, WAREHOUSE_STAFF; thêm/sửa CHỈ ADMIN */}
        <Route
          path="/admin/products"
          element={
            <PrivateRoute
              type="admin"
              allowedRoles={STAFF_ROLES}
              redirectPath="/admin/login"
            >
              <ProductPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/admin/add-product"
          element={
            <PrivateRoute
              type="admin"
              allowedRoles={[USER_ROLE.ADMIN]}
              redirectPath="/admin/login"
            >
              <AddProductPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/admin/edit-product/:id"
          element={
            <PrivateRoute
              type="admin"
              allowedRoles={[USER_ROLE.ADMIN]}
              redirectPath="/admin/login"
            >
              <EditProductPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/admin/books"
          element={<Navigate to="/admin/products" replace />}
        />
        <Route
          path="/admin/add-book"
          element={<Navigate to="/admin/add-product" replace />}
        />

        {/* Quản lý tồn kho: CHỈ ADMIN & WAREHOUSE_STAFF */}
        <Route
          path="/admin/inventory"
          element={
            <PrivateRoute
              type="admin"
              allowedRoles={[USER_ROLE.ADMIN, USER_ROLE.WAREHOUSE_STAFF]}
              redirectPath="/admin/login"
            >
              <InventoryPage />
            </PrivateRoute>
          }
        />

        {/* Thương hiệu: CHỈ ADMIN */}
        <Route
          path="/admin/brands"
          element={
            <PrivateRoute
              type="admin"
              allowedRoles={[USER_ROLE.ADMIN]}
              redirectPath="/admin/login"
            >
              <BrandPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/admin/add-brand"
          element={
            <PrivateRoute
              type="admin"
              allowedRoles={[USER_ROLE.ADMIN]}
              redirectPath="/admin/login"
            >
              <AddBrandPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/admin/edit-brand/:id"
          element={
            <PrivateRoute
              type="admin"
              allowedRoles={[USER_ROLE.ADMIN]}
              redirectPath="/admin/login"
            >
              <EditBrandPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/admin/publishers"
          element={<Navigate to="/admin/brands" replace />}
        />
        <Route
          path="/admin/add-publisher"
          element={<Navigate to="/admin/add-brand" replace />}
        />

        {/* Danh mục: CHỈ ADMIN */}
        <Route
          path="/admin/categories"
          element={
            <PrivateRoute
              type="admin"
              allowedRoles={[USER_ROLE.ADMIN]}
              redirectPath="/admin/login"
            >
              <CategoryPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/admin/add-category"
          element={
            <PrivateRoute
              type="admin"
              allowedRoles={[USER_ROLE.ADMIN]}
              redirectPath="/admin/login"
            >
              <AddCategoryPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/admin/edit-category/:id"
          element={
            <PrivateRoute
              type="admin"
              allowedRoles={[USER_ROLE.ADMIN]}
              redirectPath="/admin/login"
            >
              <EditCategoryPage />
            </PrivateRoute>
          }
        />

        {/* Quản lý tài khoản nhân viên & khách hàng: CHỈ ADMIN */}
        <Route
          path="/admin/admins"
          element={
            <PrivateRoute
              type="admin"
              allowedRoles={[USER_ROLE.ADMIN]}
              redirectPath="/admin/login"
            >
              <AdminPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/admin/add-admin"
          element={
            <PrivateRoute
              type="admin"
              allowedRoles={[USER_ROLE.ADMIN]}
              redirectPath="/admin/login"
            >
              <AddAdminPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/admin/edit-admin/:id"
          element={
            <PrivateRoute
              type="admin"
              allowedRoles={[USER_ROLE.ADMIN]}
              redirectPath="/admin/login"
            >
              <EditAdminPage />
            </PrivateRoute>
          }
        />

        <Route
          path="/admin/customers"
          element={
            <PrivateRoute
              type="admin"
              allowedRoles={[USER_ROLE.ADMIN]}
              redirectPath="/admin/login"
            >
              <CustomerPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/admin/add-customer"
          element={
            <PrivateRoute
              type="admin"
              allowedRoles={[USER_ROLE.ADMIN]}
              redirectPath="/admin/login"
            >
              <AddCustomerPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/admin/edit-customer/:id"
          element={
            <PrivateRoute
              type="admin"
              allowedRoles={[USER_ROLE.ADMIN]}
              redirectPath="/admin/login"
            >
              <EditCustomerPage />
            </PrivateRoute>
          }
        />

        {/* Quản lý đơn hàng & giao dịch thanh toán: CHỈ ADMIN & SALES_STAFF */}
        <Route
          path="/admin/orders"
          element={
            <PrivateRoute
              type="admin"
              allowedRoles={[USER_ROLE.ADMIN, USER_ROLE.SALES_STAFF]}
              redirectPath="/admin/login"
            >
              <OrderAdminPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/admin/order/:id"
          element={
            <PrivateRoute
              type="admin"
              allowedRoles={[USER_ROLE.ADMIN, USER_ROLE.SALES_STAFF]}
              redirectPath="/admin/login"
            >
              <OrderDetailAdminPage />
            </PrivateRoute>
          }
        />
        <Route
          path="/admin/payments"
          element={
            <PrivateRoute
              type="admin"
              allowedRoles={[USER_ROLE.ADMIN, USER_ROLE.SALES_STAFF]}
              redirectPath="/admin/login"
            >
              <PaymentPage />
            </PrivateRoute>
          }
        />
        {/* Quản lý mã giảm giá (Voucher): CHỈ ADMIN */}
        <Route
          path="/admin/vouchers"
          element={
            <PrivateRoute
              type="admin"
              allowedRoles={[USER_ROLE.ADMIN]}
              redirectPath="/admin/login"
            >
              <VoucherAdminPage />
            </PrivateRoute>
          }
        />

        {/* Fallback an toàn cho route không tồn tại */}
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </Suspense>
  );
}

export default LayoutRoute;
