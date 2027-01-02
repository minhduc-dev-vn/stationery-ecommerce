# Góc Bút — Website Thương Mại Điện Tử Văn Phòng Phẩm

Website thương mại điện tử bán văn phòng phẩm **Góc Bút** (đồ án môn Thương mại điện tử, phát triển có kiểm soát từ mã nguồn cửa hàng sách Fahasa gốc).

---

## 1. Công nghệ sử dụng

- **Frontend:** React, TypeScript, Vite, Tailwind CSS, Axios, SWR.
- **Backend:** Java 17, Spring Boot, Spring Data JPA, Hibernate, Spring Security (Bearer JWT stateless).
- **Cơ sở dữ liệu:** MySQL 8 (`stationery_dev`, 13 bảng: 11 bảng chuẩn T03 + 2 bảng voucher `vouchers`, `voucher_usages` từ T14.1).
- **Kiểm thử & Môi trường:** JUnit 5, Mockito, H2, Docker, Docker Compose, GitHub Actions CI.

---

## 2. Chức năng chính

- **Khách hàng (`http://localhost:5174`):**
  - Trang chủ, danh mục (`/products/:slug`), khuyến mãi (`/sale`), mã giảm giá (`/vouchers`), tìm kiếm/lọc giá/sắp xếp, chi tiết sản phẩm (`/product/:slug`) hiển thị thương hiệu, đơn vị bán (`cây`, `quyển`, `ram`, `hộp`...), quy cách, giá gốc, giảm giá VNĐ, giá thực bán và trạng thái tồn kho.
  - Các trang thông tin & chính sách cửa hàng (`/about`, `/contact`, `/faq`, `/shipping-policy`, `/return-policy`, `/payment-policy`, `/privacy-policy`).
  - Đăng ký, đăng nhập, quản lý hồ sơ & đổi mật khẩu (`/account`), sổ địa chỉ (`/address`).
  - Giỏ hàng (`/cart`, giới hạn 1–15 đơn vị/mặt hàng, kiểm soát tồn kho), đặt hàng COD hoặc MoMo có hỗ trợ áp dụng mã giảm giá (`/checkout`), lịch sử & chi tiết đơn (`/order`, `/order/:code`), tự hủy đơn COD đang chờ xác nhận (tự hoàn kho và hoàn lượt voucher).
- **Quản trị & Nhân viên (`http://localhost:5174/admin/login`):**
  - Phân quyền 4 vai trò (`0 = ADMIN`, `1 = SALES_STAFF`, `2 = WAREHOUSE_STAFF`, `3 = CUSTOMER`) trên cả API và giao diện.
  - Dashboard thống kê doanh thu (sau giảm voucher), sản lượng bán (đơn `status = 3`), trạng thái đơn hàng và Top sản phẩm bán chạy.
  - Quản lý danh mục, thương hiệu, sản phẩm & hình ảnh, tồn kho (`/admin/inventory`), mã giảm giá (`/admin/vouchers`, chỉ `ADMIN`), đơn hàng (`/admin/orders` hỗ trợ tìm theo mã đơn/họ tên/SĐT, lọc trạng thái và khoảng ngày), giao dịch thanh toán (`/admin/payments`), tài khoản khách hàng và nhân viên.

---

## 3. Yêu cầu môi trường

- **Docker Desktop** (Linux containers) hoặc Docker Engine + Docker Compose (khuyến nghị để chạy nhanh nhất).
- Tùy chọn nếu chạy trực tiếp không qua Docker: **JDK 17+**, **Maven 3.9+**, **Node.js 20+**.

---

## 4. Hướng dẫn cài đặt và chạy bằng Docker (khuyến nghị)

### Bước 1: Clone repository
```sh
git clone --branch develop https://github.com/minhduc-dev-vn/stationery-ecommerce.git
cd stationery-ecommerce
```

### Bước 2: Tạo file biến môi trường cục bộ (không commit secret thật)
- Tạo `.env.t03` cho MySQL 8:
  ```powershell
  # PowerShell (Windows)
  Copy-Item db/t03/local.env.example .env.t03
  # Hoặc bash (Linux/macOS): cp db/t03/local.env.example .env.t03
  ```
  Điền 2 mật khẩu riêng vào `T03_MYSQL_ROOT_PASSWORD` và `T03_MYSQL_PASSWORD`.
- Tạo `.env` từ `.env.example` và điền `JWT_SECRET` dài tối thiểu 32 byte (tạo nhanh bằng `node -p "require('node:crypto').randomBytes(32).toString('hex')"`).

### Bước 3: Khởi động MySQL 8 Góc Bút (`127.0.0.1:3308`)
```sh
docker compose --env-file .env.t03 -f compose.t03.yml up -d --wait
```
Lần khởi tạo đầu tiên trên volume mới tự nạp schema 11 bảng (`db/t03/01-schema.sql`), dữ liệu gốc (`db/t03/02-seed.sql`: 4 danh mục, 3 thương hiệu, 12 sản phẩm, 4 tài khoản demo) và migration T14.1 (`db/migrations/T14.1-vouchers.sql`, nâng lên 13 bảng).

#### Nâng cấp database cũ (nếu đã có volume T03/T13) & nạp dữ liệu demo tùy chọn
```powershell
# 1. Nâng cấp schema lên 13 bảng (idempotent, bảo toàn dữ liệu T03/T13 cũ):
Get-Content -Raw -Encoding UTF8 db/migrations/T14.1-vouchers.sql | docker compose --env-file .env.t03 -f compose.t03.yml exec -T mysql-stationery mysql -uroot -p<T03_MYSQL_ROOT_PASSWORD> --default-character-set=utf8mb4 stationery_dev

# 2. (Tùy chọn) Nạp dữ liệu demo T13 (16 SP mới, 10 khách, 40 đơn COD) và T14.1 (6 voucher mẫu):
foreach ($file in @("db/demo/01-products.sql", "db/demo/02-customers.sql", "db/demo/03-orders.sql", "db/demo/04-vouchers.sql")) {
  Get-Content -Raw -Encoding UTF8 $file | docker compose --env-file .env.t03 -f compose.t03.yml exec -T mysql-stationery mysql -ustationery -p<T03_MYSQL_PASSWORD> --default-character-set=utf8mb4 stationery_dev
}
```

### Bước 4: Khởi động Backend (`8081`) và Frontend (`5174`)
```sh
docker compose --env-file .env.t03 --env-file .env -f compose.stationery.yml up -d --build
```

### Địa chỉ dịch vụ sau khi khởi động
| Dịch vụ | Địa chỉ |
| --- | --- |
| Frontend khách hàng | `http://localhost:5174` |
| Cổng quản trị & nhân viên | `http://localhost:5174/admin/login` |
| Backend API | `http://localhost:8081` |
| MySQL 8 (`stationery_dev`) | `127.0.0.1:3308` |

### Tài khoản demo cục bộ (nạp từ `db/t03/02-seed.sql`)
Mật khẩu dùng chung của 4 tài khoản demo local: `GocBut-Demo-T03!` (chỉ dùng cho môi trường học tập/demo local).

| Vai trò | Role | Email |
| --- | :---: | --- |
| Quản trị viên | `0` | `admin@gocbut.example` |
| Nhân viên bán hàng | `1` | `sales@gocbut.example` |
| Nhân viên kho | `2` | `role2@gocbut.example` |
| Khách hàng | `3` | `customer@gocbut.example` |

### Kiểm tra nhanh ứng dụng hoạt động
- API công khai: `GET http://localhost:8081/api/category/active` (4 danh mục), `GET http://localhost:8081/api/brand/all` (3 thương hiệu), `GET http://localhost:8081/api/product/active` (12 sản phẩm).
- Mở `http://localhost:5174` xem 12 sản phẩm và ảnh WebP hiển thị đầy đủ; đăng nhập `http://localhost:5174/admin/login` bằng tài khoản demo ở trên.

### Dừng và khởi động lại (không mất dữ liệu)
```sh
# Dừng (giữ nguyên dữ liệu trong volume MySQL)
docker compose --env-file .env.t03 --env-file .env -f compose.stationery.yml stop
docker compose --env-file .env.t03 -f compose.t03.yml stop

# Khởi động lại
docker compose --env-file .env.t03 -f compose.t03.yml start
docker compose --env-file .env.t03 --env-file .env -f compose.stationery.yml start
```
*(Không dùng `down -v` nếu muốn giữ dữ liệu đã tạo.)*

---

## 5. Thanh toán COD & cấu hình MoMo (tùy chọn)

- **COD (mặc định):** Hoạt động trực tiếp không cần cấu hình cổng thanh toán ngoài; trừ kho và dọn giỏ trong cùng transaction, hoàn kho đúng 1 lần khi hủy/trả đơn hợp lệ.
- **MoMo (tùy chọn):** Điền `MOMO_PARTNERCODE`, `MOMO_ACCESSKEY`, `MOMO_SECRETKEY` trong `.env`. Tách rõ:
  - `MOMO_IPN_URL`: `POST /api/payment/momo/ipn` (cần URL công khai khi thử sandbox thật).
  - `MOMO_REDIRECT_URL`: `GET /api/payment/momo/redirect` (chỉ điều hướng trình duyệt về frontend, không tự xác nhận thanh toán).
- **Timeout & xác nhận hoàn tiền:** `refundRestTemplate` dùng `connectTimeout = 5s`, `readTimeout = 30s` (tách khỏi `createPayment` 10s). Chỉ xác nhận hoàn tiền khi `resultCode == 0` kèm khớp `partnerCode`, `orderId == refundOrderId`, `requestId`, `amount` và `transId > 0`. Khi gặp timeout, mã trùng (`40`/`41`), mã lạ hoặc phản hồi thiếu trường, hệ thống giữ trạng thái `UNKNOWN_RECONCILIATION_REQUIRED` và chặn gọi lại.

---

## 6. Chạy kiểm thử

| Thành phần | Lệnh | Ghi chú |
| --- | --- | --- |
| Backend Spotless & Unit/Integration | `cd backend && mvn spotless:check && mvn "-Dspring.profiles.active=test" test` | Chạy trên H2 trong bộ nhớ |
| Frontend Test, Lint & Build | `cd frontend && npm test && npm run lint && npm run build` | ESLint, unit test JWT/HTTP và Vite build |
| Tự kiểm thử guard DB cô lập | `python scripts/test_isolated_mysql_guard.py` | Xác minh cơ chế chặn ghi nhầm cổng `3307`/`3308` |
| Kiểm thử Docker cô lập đầu cuối | `python scripts/verify_docker_isolated.py` | Dựng stack cô lập riêng, kiểm tra canary, seed, ảnh, restart rồi tự dọn sạch |

---

## 7. Xử lý lỗi phổ biến

- **Docker chưa chạy:** Mở Docker Desktop (Linux containers) và chờ `docker info` trả về bình thường trước khi chạy `docker compose`.
- **Trùng cổng (`5174`, `8081`, `3308`):** Đổi cổng qua các biến `STATIONERY_FRONTEND_PORT`, `STATIONERY_BACKEND_PORT`, `T03_MYSQL_PORT` trong file `.env`/`.env.t03`.
- **Backend không kết nối được MySQL:** Đảm bảo đã chạy Bước 3 (`compose.t03.yml up -d --wait`) để tạo network `stationery-t03_default` và mật khẩu `T03_MYSQL_PASSWORD` khớp với volume đã khởi tạo.
- **Thiếu biến môi trường:** Kiểm tra đã tạo đủ `.env` (có `JWT_SECRET`) và `.env.t03` (có 2 mật khẩu MySQL) ở thư mục gốc.
- **Ảnh sản phẩm không hiển thị:** Kiểm tra thư mục `uploads/products/` còn đủ 12 file `.webp` và backend mount đúng `./uploads:/app/uploads`.

---

## 8. CI/CD và giới hạn kỹ thuật hiện tại

- **GitHub Actions CI ([ci-cd.yml](.github/workflows/ci-cd.yml)):** Chạy tự động trên `push` và `pull_request` tới `develop`/`main` (Spotless, full Maven test profile `test`, `npm ci`, ESLint, `npm test`, `npm run build`). Cơ chế deploy tự động lên Render kế thừa đã được gỡ khỏi workflow; dự án hiện chạy local bằng Docker.
- **Giới hạn đã ghi nhận (phạm vi đồ án, giữ nguyên schema 11 bảng T03):**
  - Chưa kiểm thử trực tiếp với MoMo sandbox thật (chỉ kiểm thử mock và IPN ký cục bộ trên MySQL cô lập).
  - Bộ bảo vệ chống hoàn tiền lặp (`UNKNOWN_RECONCILIATION_REQUIRED`) lưu trong bộ nhớ **single-JVM**, sẽ mất nếu restart backend; cần đối soát thủ công trên MoMo (`POST /v2/gateway/api/query` với `orderCode` gốc hoặc `POST /v2/gateway/api/refund/query` với `refundOrderId`) trước khi thao tác lại.
  - Bản ghi hoàn tiền `Payment(status = 0)` hiện lưu `transactionId` của giao dịch thanh toán gốc, chưa tách cột riêng lưu `refundTransId` của MoMo.
  - Doanh thu & sản lượng hôm nay tính theo `created_at` (múi giờ Việt Nam `Asia/Ho_Chi_Minh`, `UTC+7`) của các đơn `status = 3` do schema không có cột `delivered_at`.

---

## 9. Tài liệu tham chiếu

- Kiến trúc & các mốc triển khai Góc Bút: [docs/T02.md](docs/T02.md), [docs/T03.md](docs/T03.md), [docs/T03.5.md](docs/T03.5.md), [docs/T04.md](docs/T04.md), [docs/T05.1.md](docs/T05.1.md), [docs/T05.2.md](docs/T05.2.md), [docs/T06.1.md](docs/T06.1.md), [docs/T06.2.md](docs/T06.2.md), [docs/T06.3.md](docs/T06.3.md), [docs/T07-T12.md](docs/T07-T12.md), [docs/T13.md](docs/T13.md), [docs/T14.1.md](docs/T14.1.md).
- Bản sách gốc Fahasa (T01 — đối chiếu hồi quy, `docker-compose.yml`, `db/db.sql`): [docs/legacy/README_FAHASA_ORIGINAL.md](docs/legacy/README_FAHASA_ORIGINAL.md).
