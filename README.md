# Góc Bút — Website Thương Mại Điện Tử Văn Phòng Phẩm

Website thương mại điện tử bán văn phòng phẩm **Góc Bút**, phát triển bằng **React + TypeScript + Vite + Tailwind CSS**, **Spring Boot + Spring Data JPA + Spring Security (Bearer JWT)** và **MySQL 8** (chuyển đổi có kiểm soát từ mã nguồn cửa hàng sách Fahasa gốc).

---

## 1. Tính năng chính đã triển khai

- **Cửa hàng khách hàng (`http://localhost:5174`):**
  - Trang chủ, danh mục văn phòng phẩm (`/products/:slug`), khuyến mãi (`/sale`), tìm kiếm/lọc giá/sắp xếp, chi tiết sản phẩm (`/product/:slug`) hiển thị đầy đủ thương hiệu, đơn vị bán (`cây`, `quyển`, `ram`, `hộp`...), quy cách, giá gốc, giảm giá VNĐ, giá thực bán và tồn kho.
  - Đăng ký, đăng nhập, quản lý thông tin cá nhân & đổi mật khẩu (`/account`), sổ địa chỉ (`/address`).
  - Giỏ hàng (`/cart`, giới hạn 1–15 đơn vị/mặt hàng, kiểm soát tồn kho), đặt hàng COD hoặc MoMo (`/checkout`), lịch sử & chi tiết đơn hàng (`/order`, `/order/:code`), tự hủy đơn COD đang chờ xác nhận.
- **Cổng quản trị & nhân viên (`http://localhost:5174/admin/login`):**
  - Phân quyền chặt theo **4 vai trò** (`0 = ADMIN`, `1 = SALES_STAFF`, `2 = WAREHOUSE_STAFF`, `3 = CUSTOMER`) trên cả API backend và route/menu frontend.
  - Dashboard thống kê doanh thu, sản lượng bán (tính từ đơn giao thành công `status = 3` theo ngày Việt Nam `UTC+7`), thống kê trạng thái đơn hàng và Top sản phẩm bán chạy.
  - Quản lý danh mục, thương hiệu, sản phẩm & hình ảnh, tồn kho chuyên biệt (`/admin/inventory`), đơn hàng (`/admin/orders` hỗ trợ tìm theo mã đơn/tên/SĐT, lọc trạng thái và khoảng ngày), giao dịch thanh toán MoMo (`/admin/payments`), tài khoản khách hàng và nhân viên.

---

## 2. Yêu cầu môi trường

- **Docker Desktop** (Linux containers) hoặc Docker Engine + Docker Compose.
- Nếu chạy trực tiếp không qua Docker cho ứng dụng: **JDK 17+**, **Maven 3.9+**, **Node.js 20+**.

---

## 3. Hướng dẫn khởi chạy Góc Bút (`5174` / `8081` / `3308`)

### Bước 0: Clone mã nguồn

```sh
git clone --branch develop https://github.com/minhduc-dev-vn/stationery-ecommerce.git
cd stationery-ecommerce
```

### Bước 1: Chuẩn bị biến môi trường cục bộ (không commit mật khẩu thật)

1. Tạo file `.env.t03` ở thư mục gốc cho MySQL Góc Bút:
   ```powershell
   if (!(Test-Path .env.t03)) { Copy-Item db/t03/local.env.example .env.t03 }
   ```
   Điền 2 mật khẩu riêng vào `T03_MYSQL_ROOT_PASSWORD` và `T03_MYSQL_PASSWORD`.
2. Tạo file `.env` ở thư mục gốc từ `.env.example` và điền `JWT_SECRET` dài tối thiểu 32 byte.
   - **Cấu hình MoMo (tùy chọn khi thử sandbox thật):** điền `MOMO_PARTNERCODE`, `MOMO_ACCESSKEY`, `MOMO_SECRETKEY`; tách rõ `MOMO_IPN_URL` (`POST /api/payment/momo/ipn`, cần URL công khai khi thử sandbox thật) và `MOMO_REDIRECT_URL` (`GET /api/payment/momo/redirect`, chỉ điều hướng frontend).

### Bước 2: Khởi động MySQL 8 Góc Bút (`127.0.0.1:3308`, DB `stationery_dev`)

```sh
docker compose --env-file .env.t03 -f compose.t03.yml up -d --wait
```

Lần đầu khởi tạo volume `stationery-t03_stationery_data` sẽ tự nạp schema 11 bảng (`db/t03/01-schema.sql`) và dữ liệu mẫu gồm 4 danh mục, 3 thương hiệu, 12 sản phẩm (kèm 12 ảnh WebP tại `uploads/products/`) và 4 tài khoản demo cục bộ (`admin@gocbut.example`, `sales@gocbut.example`, `role2@gocbut.example`, `customer@gocbut.example` — mật khẩu demo cục bộ xem tại [docs/T03.md](docs/T03.md)).

### Bước 3: Khởi động Backend (`8081`) và Frontend (`5174`)

- **Cách A — Chạy bằng Docker Compose (khuyến nghị):**
  ```sh
  docker compose --env-file .env.t03 --env-file .env -f compose.stationery.yml up -d --build
  ```
  Dừng stack (giữ nguyên dữ liệu volume):
  ```sh
  docker compose --env-file .env.t03 --env-file .env -f compose.stationery.yml down
  ```

- **Cách B — Chạy trực tiếp để phát triển:**
  ```sh
  # Terminal 1 — Backend (cổng 8081, profile stationery)
  cd backend
  mvn spring-boot:run "-Dspring-boot.run.profiles=stationery"

  # Terminal 2 — Frontend (cổng 5174)
  cd frontend
  cp .env.example .env
  npm ci
  npm run dev
  ```

### Địa chỉ truy cập sau khi khởi động
- Cửa hàng khách hàng: `http://localhost:5174`
- Cổng quản trị & nhân viên: `http://localhost:5174/admin/login`
- Backend API: `http://localhost:8081` (`/api/category/active`, `/api/brand/all`, `/api/product/active`)

### Giới hạn MoMo & hướng dẫn đối soát thủ công
- **Timeout & xác nhận hoàn tiền (`MomoService.refundPayment`):**
  - Tách riêng `RestTemplate` cho hoàn tiền với `connectTimeout = 5s` và **`readTimeout = 30s`** theo khuyến nghị tài liệu MoMo Refund API (giữ nguyên `readTimeout = 10s` cho API tạo giao dịch).
  - Chỉ xác nhận hoàn tiền thành công (`SUCCEEDED` và lưu `Payment(status=0)`) khi `resultCode == 0` **và** khớp đủ `partnerCode`, `orderId` (bằng `refundOrderId` đã gửi — khác `orderCode` đơn gốc), `requestId`, `amount` và có `transId` hoàn tiền số nguyên dương hợp lệ (không bắt bằng `transId` thanh toán gốc).
  - Khi gặp timeout, phản hồi rỗng/thiếu trường/sai đối chiếu, mã trùng định danh (`40`, `41`) hoặc mã lạ/chưa xác định: hệ thống giữ `UNKNOWN_RECONCILIATION_REQUIRED` (không lưu `Payment(status=0)`, không tự tạo `refundOrderId`/`requestId` mới và chặn gửi lại). Chỉ mã từ chối xác định trước khi thực hiện (`11`, `13`, `20`, `21`, `22`, `42`, `1088`) mới giải phóng guard.
- **Đối soát thủ công đúng API MoMo v2:**
  - Phân biệt rõ **mã giao dịch thanh toán gốc** (`orderCode` / `Payment(status=1).transactionId`) với **mã giao dịch hoàn tiền** (`refundOrderId` / `refundTransId` do MoMo cấp riêng).
  - Để kiểm tra đơn gốc và danh sách hoàn tiền `refundTrans`: gọi `POST /v2/gateway/api/query` với `orderId = <orderCode gốc>` và `requestId` mới.
  - Để tra cứu trực tiếp một yêu cầu hoàn tiền đã gửi: gọi `POST /v2/gateway/api/refund/query` với `orderId = <refundOrderId>` (và `requestId` tương ứng theo đặc tả MoMo v2/v3).
- **Giới hạn single-JVM (giữ nguyên schema 11 bảng T03):** Trạng thái `UNKNOWN_RECONCILIATION_REQUIRED` lưu trong bộ nhớ tiến trình backend nên sẽ mất nếu backend khởi động lại và không chia sẻ đa node; sau khi restart hoặc gặp timeout, bắt buộc đối soát trên MoMo trước khi thao tác lại. Dự án chưa kiểm thử trực tiếp với MoMo sandbox thật.

### Xử lý lỗi phổ biến
- **Backend báo lỗi kết nối MySQL:** bảo đảm đã chạy Bước 2 (`compose.t03.yml up -d --wait`) và mật khẩu trong `.env.t03` khớp với volume đã khởi tạo.
- **Trùng cổng `5174`/`8081`/`3308`:** kiểm tra tiến trình đang chiếm cổng hoặc đổi biến `STATIONERY_FRONTEND_PORT`, `STATIONERY_BACKEND_PORT`, `T03_MYSQL_PORT`.
- **Lỗi `409` khi nhấn thanh toán MoMo:** do chưa điền `MOMO_PARTNERCODE` / `MOMO_ACCESSKEY` / `MOMO_SECRETKEY` trong `.env` (COD vẫn hoạt động bình thường).
- **Lỗi CORS khi đổi cổng frontend:** cập nhật biến `CORS_ALLOWED_ORIGINS` khớp origin thực tế.

---

## 4. Kiểm thử và build

| Thành phần | Lệnh | Ghi chú |
| --- | --- | --- |
| Backend format | `cd backend && mvn spotless:check` | Kiểm tra định dạng mã nguồn Java |
| Backend test | `cd backend && mvn "-Dspring.profiles.active=test" test` | Chạy unit & integration test trên H2 |
| Frontend test | `cd frontend && npm test` | Chạy unit test tiện ích xác thực/HTTP |
| Frontend lint & build | `cd frontend && npm run lint && npm run build` | Kiểm tra ESLint, TypeScript và đóng gói Vite |
| Kiểm thử ghi dữ liệu MySQL 8 | Sử dụng `scripts/isolated_mysql_guard.py` + `scripts/compose.isolated-test.yml` | Bắt buộc chạy trên container cô lập, không ghi vào cổng `3307`/`3308` |
| Kiểm thử Docker stack cô lập | `python scripts/verify_docker_isolated.py` | Build & kiểm tra API/ảnh/restart persistence trên project cô lập rồi tự dọn sạch |

---

## 5. Tài liệu các giai đoạn triển khai

- [docs/T02.md](docs/T02.md) — Phân tích và thiết kế hệ thống (ERD 11 bảng, hợp đồng API).
- [docs/T03.md](docs/T03.md) — Schema MySQL 8 `stationery_dev`, dữ liệu mẫu và tài khoản demo 4 vai trò.
- [docs/T03.5.md](docs/T03.5.md) — Chuyển đổi backend Spring Boot sang văn phòng phẩm.
- [docs/T04.md](docs/T04.md) — Xác thực Bearer JWT stateless và ma trận phân quyền 4 vai trò.
- [docs/T05.1.md](docs/T05.1.md) & [docs/T05.2.md](docs/T05.2.md) — Xác thực frontend & quản lý tài khoản.
- [docs/T06.1.md](docs/T06.1.md), [docs/T06.2.md](docs/T06.2.md), [docs/T06.3.md](docs/T06.3.md) — Quản lý danh mục, thương hiệu, sản phẩm, hình ảnh và tồn kho.
- [docs/T07-T12.md](docs/T07-T12.md) — Cửa hàng, giỏ hàng, đặt hàng COD, MoMo IPN/hoàn tiền, Dashboard và gia cố T12-FIX.1.

---

## 6. Tài liệu lịch sử bản sách gốc Fahasa (T01 — đối chiếu hồi quy)

Môi trường **T01** bảo toàn dữ liệu cửa hàng sách Fahasa gốc (`bookstore_dev`, cổng `3307`/`8080`/`5173`, volume `stationery-t01_mysql_data` và `stationery-t01_uploads`, file `docker-compose.yml` và `db/db.sql`). Để khôi phục bản sách gốc, checkout commit T01 (`735d31c`) hoặc bật lại container T01 bằng `docker compose -p stationery-t01 start`.

Toàn bộ báo cáo thiết kế và kiểm thử nguyên bản của dự án sách Fahasa đã được lưu trữ đầy đủ tại:
- [docs/legacy/README_FAHASA_ORIGINAL.md](docs/legacy/README_FAHASA_ORIGINAL.md)
