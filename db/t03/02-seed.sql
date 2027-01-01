-- Local demo catalog from docs/T02.md. Run after 01-schema.sql on an empty database.
USE stationery_dev;
SET NAMES utf8mb4;
START TRANSACTION;

INSERT INTO `category` (id, name, slug) VALUES
    ('b7030000-0000-4000-8001-000000000001', 'Bút viết', 'but-viet'),
    ('b7030000-0000-4000-8001-000000000002', 'Sổ tay và giấy', 'so-tay-va-giay'),
    ('b7030000-0000-4000-8001-000000000003', 'Dụng cụ văn phòng', 'dung-cu-van-phong'),
    ('b7030000-0000-4000-8001-000000000004', 'Bìa hồ sơ và lưu trữ', 'bia-ho-so-va-luu-tru');

INSERT INTO `brand` (id, name, slug) VALUES
    ('b7030000-0000-4000-8002-000000000001', 'Nét Mực', 'net-muc'),
    ('b7030000-0000-4000-8002-000000000002', 'Nếp Giấy', 'nep-giay'),
    ('b7030000-0000-4000-8002-000000000003', 'Bàn Gọn', 'ban-gon');

INSERT INTO `product` (id, category_id, brand_id, name, slug, sale_unit, specification, description, price, discount, stock, status) VALUES
    ('b7030000-0000-4000-8003-000000000001', 'b7030000-0000-4000-8001-000000000001', 'b7030000-0000-4000-8002-000000000001', 'Bút gel xanh 0,5 mm', 'but-gel-xanh-0-5-mm', 'cây', '1 bút bấm, mực xanh', 'Bút bấm mực xanh, ngòi 0,5 mm để ghi chép hằng ngày.', 10000, 1000, 80, 1),
    ('b7030000-0000-4000-8003-000000000002', 'b7030000-0000-4000-8001-000000000001', 'b7030000-0000-4000-8002-000000000001', 'Bút chì gỗ HB', 'but-chi-go-hb', 'cây', '1 bút, ruột HB', 'Bút chì gỗ ruột HB dùng để viết hoặc phác thảo.', 5000, 0, 60, 1),
    ('b7030000-0000-4000-8003-000000000003', 'b7030000-0000-4000-8001-000000000001', 'b7030000-0000-4000-8002-000000000001', 'Bộ bút nhớ dòng pastel', 'bo-but-nho-dong-pastel', 'bộ', '3 màu đầu vát', 'Bộ ba màu pastel với đầu vát để đánh dấu tài liệu.', 36000, 6000, 20, 1),
    ('b7030000-0000-4000-8003-000000000004', 'b7030000-0000-4000-8001-000000000002', 'b7030000-0000-4000-8002-000000000002', 'Sổ lò xo A5', 'so-lo-xo-a5', 'quyển', 'A5, 100 trang kẻ ngang', 'Sổ khổ A5 đóng lò xo, giấy kẻ ngang thuận tiện ghi bài.', 32000, 0, 35, 1),
    ('b7030000-0000-4000-8003-000000000005', 'b7030000-0000-4000-8001-000000000002', 'b7030000-0000-4000-8002-000000000002', 'Giấy ghi chú vàng', 'giay-ghi-chu-vang', 'xấp', '76 × 76 mm, 100 tờ/xấp', 'Xấp giấy ghi chú màu vàng có mép keo, kích thước 76 × 76 mm.', 15000, 2000, 50, 1),
    ('b7030000-0000-4000-8003-000000000006', 'b7030000-0000-4000-8001-000000000002', 'b7030000-0000-4000-8002-000000000002', 'Giấy in A4 80 gsm', 'giay-in-a4-80-gsm', 'ram', 'A4, 80 g/m², 500 tờ/ram', 'Giấy trắng khổ A4, định lượng 80 g/m², đóng theo ram 500 tờ.', 80000, 0, 25, 1),
    ('b7030000-0000-4000-8003-000000000007', 'b7030000-0000-4000-8001-000000000003', 'b7030000-0000-4000-8002-000000000003', 'Dập ghim mini số 10', 'dap-ghim-mini-so-10', 'cái', 'Dùng kim số 10', 'Dập ghim nhỏ gọn đặt trên bàn làm việc, dùng kim số 10.', 45000, 5000, 15, 1),
    ('b7030000-0000-4000-8003-000000000008', 'b7030000-0000-4000-8001-000000000003', 'b7030000-0000-4000-8002-000000000003', 'Kim bấm số 10', 'kim-bam-so-10', 'hộp', '1.000 kim/hộp', 'Kim số 10 dành cho dập ghim mini, đóng hộp 1.000 kim.', 6000, 0, 45, 1),
    ('b7030000-0000-4000-8003-000000000009', 'b7030000-0000-4000-8001-000000000003', 'b7030000-0000-4000-8002-000000000003', 'Kéo văn phòng 17 cm', 'keo-van-phong-17-cm', 'cái', 'Lưỡi thép, tay cầm nhựa', 'Kéo dài 17 cm, lưỡi thép và tay cầm nhựa.', 28000, 0, 0, 1),
    ('b7030000-0000-4000-8003-000000000010', 'b7030000-0000-4000-8001-000000000004', 'b7030000-0000-4000-8002-000000000003', 'Bìa nút A4 xanh', 'bia-nut-a4-xanh', 'chiếc', 'Nhựa PP, 1 ngăn', 'Bìa hồ sơ nhựa xanh có nút bấm, vừa tài liệu A4.', 8000, 0, 100, 1),
    ('b7030000-0000-4000-8003-000000000011', 'b7030000-0000-4000-8001-000000000004', 'b7030000-0000-4000-8002-000000000003', 'Bìa còng A4 gáy 5 cm', 'bia-cong-a4-gay-5-cm', 'chiếc', 'Hai còng, gáy 5 cm', 'Bìa hai còng giữ giấy A4 đã đục lỗ, gáy rộng 5 cm.', 48000, 3000, 18, 1),
    ('b7030000-0000-4000-8003-000000000012', 'b7030000-0000-4000-8001-000000000004', 'b7030000-0000-4000-8002-000000000002', 'Hộp lưu trữ tài liệu A4', 'hop-luu-tru-tai-lieu-a4', 'cái', 'Bìa cứng, gáy 10 cm', 'Hộp bìa cứng đặt đứng để sắp xếp tài liệu A4, gáy rộng 10 cm.', 30000, 0, 24, 1);

INSERT INTO `product_image` (id, product_id, image) VALUES
    ('b7030000-0000-4000-8004-000000000001', 'b7030000-0000-4000-8003-000000000001', '/uploads/products/b7030000-0000-4000-8003-000000000001/product.webp'),
    ('b7030000-0000-4000-8004-000000000002', 'b7030000-0000-4000-8003-000000000002', '/uploads/products/b7030000-0000-4000-8003-000000000002/product.webp'),
    ('b7030000-0000-4000-8004-000000000003', 'b7030000-0000-4000-8003-000000000003', '/uploads/products/b7030000-0000-4000-8003-000000000003/product.webp'),
    ('b7030000-0000-4000-8004-000000000004', 'b7030000-0000-4000-8003-000000000004', '/uploads/products/b7030000-0000-4000-8003-000000000004/product.webp'),
    ('b7030000-0000-4000-8004-000000000005', 'b7030000-0000-4000-8003-000000000005', '/uploads/products/b7030000-0000-4000-8003-000000000005/product.webp'),
    ('b7030000-0000-4000-8004-000000000006', 'b7030000-0000-4000-8003-000000000006', '/uploads/products/b7030000-0000-4000-8003-000000000006/product.webp'),
    ('b7030000-0000-4000-8004-000000000007', 'b7030000-0000-4000-8003-000000000007', '/uploads/products/b7030000-0000-4000-8003-000000000007/product.webp'),
    ('b7030000-0000-4000-8004-000000000008', 'b7030000-0000-4000-8003-000000000008', '/uploads/products/b7030000-0000-4000-8003-000000000008/product.webp'),
    ('b7030000-0000-4000-8004-000000000009', 'b7030000-0000-4000-8003-000000000009', '/uploads/products/b7030000-0000-4000-8003-000000000009/product.webp'),
    ('b7030000-0000-4000-8004-000000000010', 'b7030000-0000-4000-8003-000000000010', '/uploads/products/b7030000-0000-4000-8003-000000000010/product.webp'),
    ('b7030000-0000-4000-8004-000000000011', 'b7030000-0000-4000-8003-000000000011', '/uploads/products/b7030000-0000-4000-8003-000000000011/product.webp'),
    ('b7030000-0000-4000-8004-000000000012', 'b7030000-0000-4000-8003-000000000012', '/uploads/products/b7030000-0000-4000-8003-000000000012/product.webp');

INSERT INTO `user` (id, email, fullname, password, role, status) VALUES
    ('b7030000-0000-4000-8005-000000000001', 'admin@gocbut.example', 'Quản trị Góc Bút', '$2a$10$UUV8/ZkersrwMaBt9Krl7.7ZUep3jj.UrsTelVkkPdJo3TCL/X/UG', 0, 1),
    ('b7030000-0000-4000-8005-000000000002', 'sales@gocbut.example', 'Nhân viên bán hàng', '$2a$10$w0iwtUAsT1CkwnmSUtuPWOXJdjl2uDMl8/gZTNlzNao9wSrP0jUEe', 1, 1),
    ('b7030000-0000-4000-8005-000000000003', 'role2@gocbut.example', 'Tài khoản vai trò 2', '$2a$10$9wB4ZQO0YYs7CkY9wo68AePKogOxeSTcFa6fNN5tqEE6y/yH8Ba4m', 2, 1),
    ('b7030000-0000-4000-8005-000000000004', 'customer@gocbut.example', 'Khách hàng mẫu', '$2a$10$4izq/bROc16fWMDkwS/2pe0vV.0Gl9L8ko8GAVY5MKhc6dODSBq9a', 3, 1);

COMMIT;
