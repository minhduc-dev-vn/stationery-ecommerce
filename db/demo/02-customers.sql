-- T13.5: Bổ sung 10 khách hàng mẫu và 10 địa chỉ giao hàng mẫu (dữ liệu minh họa @gocbut.example).
-- Mật khẩu dùng chung bản demo: GocBut-Demo-T03! (chạy lại an toàn bằng INSERT IGNORE).
SET NAMES utf8mb4;
START TRANSACTION;

INSERT IGNORE INTO `user` (id, email, fullname, password, role, status, created_at) VALUES
    ('b7130000-0000-4000-8005-000000000001', 'an.nguyen@gocbut.example', 'Nguyễn Minh An', '$2a$10$4izq/bROc16fWMDkwS/2pe0vV.0Gl9L8ko8GAVY5MKhc6dODSBq9a', 3, 1, DATE_SUB(NOW(), INTERVAL 91 DAY)),
    ('b7130000-0000-4000-8005-000000000002', 'binh.tran@gocbut.example', 'Trần Quốc Bình', '$2a$10$4izq/bROc16fWMDkwS/2pe0vV.0Gl9L8ko8GAVY5MKhc6dODSBq9a', 3, 1, DATE_SUB(NOW(), INTERVAL 90 DAY)),
    ('b7130000-0000-4000-8005-000000000003', 'chau.le@gocbut.example', 'Lê Thảo Châu', '$2a$10$4izq/bROc16fWMDkwS/2pe0vV.0Gl9L8ko8GAVY5MKhc6dODSBq9a', 3, 1, DATE_SUB(NOW(), INTERVAL 89 DAY)),
    ('b7130000-0000-4000-8005-000000000004', 'dung.pham@gocbut.example', 'Phạm Hoàng Dũng', '$2a$10$4izq/bROc16fWMDkwS/2pe0vV.0Gl9L8ko8GAVY5MKhc6dODSBq9a', 3, 1, DATE_SUB(NOW(), INTERVAL 88 DAY)),
    ('b7130000-0000-4000-8005-000000000005', 'giang.hoang@gocbut.example', 'Hoàng Thu Giang', '$2a$10$4izq/bROc16fWMDkwS/2pe0vV.0Gl9L8ko8GAVY5MKhc6dODSBq9a', 3, 1, DATE_SUB(NOW(), INTERVAL 87 DAY)),
    ('b7130000-0000-4000-8005-000000000006', 'huy.vu@gocbut.example', 'Vũ Gia Huy', '$2a$10$4izq/bROc16fWMDkwS/2pe0vV.0Gl9L8ko8GAVY5MKhc6dODSBq9a', 3, 1, DATE_SUB(NOW(), INTERVAL 86 DAY)),
    ('b7130000-0000-4000-8005-000000000007', 'khanh.do@gocbut.example', 'Đỗ Bảo Khánh', '$2a$10$4izq/bROc16fWMDkwS/2pe0vV.0Gl9L8ko8GAVY5MKhc6dODSBq9a', 3, 1, DATE_SUB(NOW(), INTERVAL 85 DAY)),
    ('b7130000-0000-4000-8005-000000000008', 'linh.bui@gocbut.example', 'Bùi Ngọc Linh', '$2a$10$4izq/bROc16fWMDkwS/2pe0vV.0Gl9L8ko8GAVY5MKhc6dODSBq9a', 3, 1, DATE_SUB(NOW(), INTERVAL 84 DAY)),
    ('b7130000-0000-4000-8005-000000000009', 'nam.ngo@gocbut.example', 'Ngô Hải Nam', '$2a$10$4izq/bROc16fWMDkwS/2pe0vV.0Gl9L8ko8GAVY5MKhc6dODSBq9a', 3, 1, DATE_SUB(NOW(), INTERVAL 83 DAY)),
    ('b7130000-0000-4000-8005-000000000010', 'phuong.dang@gocbut.example', 'Đặng Mai Phương', '$2a$10$4izq/bROc16fWMDkwS/2pe0vV.0Gl9L8ko8GAVY5MKhc6dODSBq9a', 3, 1, DATE_SUB(NOW(), INTERVAL 82 DAY));

INSERT IGNORE INTO `address` (id, user_id, fullname, phone, speaddress, ward, city) VALUES
    ('b7130000-0000-4000-8006-000000000001', 'b7130000-0000-4000-8005-000000000001', 'Nguyễn Minh An', '0901100001', '12 Nguyễn Huệ', 'Phường Sài Gòn', 'Thành phố Hồ Chí Minh'),
    ('b7130000-0000-4000-8006-000000000002', 'b7130000-0000-4000-8005-000000000002', 'Trần Quốc Bình', '0901100002', '45 Tràng Tiền', 'Phường Hoàn Kiếm', 'Hà Nội'),
    ('b7130000-0000-4000-8006-000000000003', 'b7130000-0000-4000-8005-000000000003', 'Lê Thảo Châu', '0901100003', '88 Bạch Đằng', 'Phường Hải Châu', 'Đà Nẵng'),
    ('b7130000-0000-4000-8006-000000000004', 'b7130000-0000-4000-8005-000000000004', 'Phạm Hoàng Dũng', '0901100004', '210 Điện Biên Phủ', 'Phường Xuân Hòa', 'Thành phố Hồ Chí Minh'),
    ('b7130000-0000-4000-8006-000000000005', 'b7130000-0000-4000-8005-000000000005', 'Hoàng Thu Giang', '0901100005', '19 Kim Mã', 'Phường Ba Đình', 'Hà Nội'),
    ('b7130000-0000-4000-8006-000000000006', 'b7130000-0000-4000-8005-000000000006', 'Vũ Gia Huy', '0901100006', '67 Hòa Bình', 'Phường Ninh Kiều', 'Cần Thơ'),
    ('b7130000-0000-4000-8006-000000000007', 'b7130000-0000-4000-8005-000000000007', 'Đỗ Bảo Khánh', '0901100007', '34 Lê Lợi', 'Phường Thuận Hóa', 'Huế'),
    ('b7130000-0000-4000-8006-000000000008', 'b7130000-0000-4000-8005-000000000008', 'Bùi Ngọc Linh', '0901100008', '105 Cầu Giấy', 'Phường Cầu Giấy', 'Hà Nội'),
    ('b7130000-0000-4000-8006-000000000009', 'b7130000-0000-4000-8005-000000000009', 'Ngô Hải Nam', '0901100009', '74 Võ Văn Ngân', 'Phường Thủ Đức', 'Thành phố Hồ Chí Minh'),
    ('b7130000-0000-4000-8006-000000000010', 'b7130000-0000-4000-8005-000000000010', 'Đặng Mai Phương', '0901100010', '52 Trần Phú', 'Phường Nha Trang', 'Khánh Hòa');

COMMIT;
