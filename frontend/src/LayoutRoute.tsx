import { Navigate, Route, Routes } from "react-router-dom";
import LoginPage from "./pages/client/LoginPage";
import RegisterPage from "./pages/client/RegisterPage";
import HomePage from "./pages/client/HomePage";
import ProductCategoryPage from "./pages/client/ProductCategoryPage";
import ProductSalePage from "./pages/client/ProductSalePage";
import ProductDetailPage from "./pages/client/ProductDetailPage";
import AccountPage from "./pages/client/AccountPage";
import AddressPage from "./pages/client/AddressPage";
import OrderPage from "./pages/client/OrderPage";
import OrderDetailPage from "./pages/client/OrderDetailPage";
import CartPage from "./pages/client/CartPage";
import CheckoutPage from "./pages/client/CheckoutPage";
import LoginAdminPage from "./pages/admin/LoginAdminPage";
import AccountAdminPage from "./pages/admin/AccountAdminPage";
import CategoryPage from "./pages/admin/CategoryPage";
import AddCategoryPage from "./pages/admin/AddCategoryPage";
import EditCategoryPage from "./pages/admin/EditCategoryPage";
import BrandPage from "./pages/admin/BrandPage";
import AddBrandPage from "./pages/admin/AddBrandPage";
import EditBrandPage from "./pages/admin/EditBrandPage";
import ProductPage from "./pages/admin/ProductPage";
import AddProductPage from "./pages/admin/AddProductPage";
import EditProductPage from "./pages/admin/EditProductPage";
import InventoryPage from "./pages/admin/InventoryPage";
import AdminPage from "./pages/admin/AdminPage";
import AddAdminPage from "./pages/admin/AddAdminPage";
import EditAdminPage from "./pages/admin/EditAdminPage";
import CustomerPage from "./pages/admin/CustomerPage";
import AddCustomerPage from "./pages/admin/AddCustomerPage";
import EditCustomerPage from "./pages/admin/EditCustomerPage";
import PrivateRoute from "./components/PrivateRoute";
import PublicRoute from "./components/PublicRoute";
import OrderAdminPage from "./pages/admin/OrderAdminPage";
import OrderDetailAdminPage from "./pages/admin/OrderDetailAdminPage";
import DashboardPage from "./pages/admin/DashboardPage";
import OrderResultPage from "./pages/client/OrderResultPage";
import PaymentPage from "./pages/admin/PaymentPage";
import { STAFF_ROLES, USER_ROLE } from "./utils/auth";

function LayoutRoute() {
  return (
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
      <Route path="/books/:slug" element={<Navigate to="/products/all" replace />} />
      <Route path="/book/:slug" element={<Navigate to="/products/all" replace />} />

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
      <Route path="/admin/books" element={<Navigate to="/admin/products" replace />} />
      <Route path="/admin/add-book" element={<Navigate to="/admin/add-product" replace />} />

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
      <Route path="/admin/publishers" element={<Navigate to="/admin/brands" replace />} />
      <Route path="/admin/add-publisher" element={<Navigate to="/admin/add-brand" replace />} />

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

      {/* Fallback an toàn cho route không tồn tại */}
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}

export default LayoutRoute;
