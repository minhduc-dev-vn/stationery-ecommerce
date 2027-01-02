-- T14.1: Bộ 6 mã giảm giá (voucher) mẫu phục vụ demo và kiểm thử.
-- Sử dụng thời gian tương đối theo thời điểm nạp dữ liệu; chạy lại an toàn (INSERT IGNORE):
-- không tạo trùng, không reset lượt đã dùng và không ghi đè voucher đã được admin chỉnh sửa.
-- Không sửa 40 đơn hàng demo T13 và không tự động áp dụng voucher vào đơn cũ.

SET NAMES utf8mb4;
START TRANSACTION;

INSERT IGNORE INTO `vouchers` (
    id, code, name, description,
    discount_type, discount_value, min_order_amount, max_discount_amount,
    usage_limit, per_user_limit, used_count,
    start_at, end_at, active
) VALUES
    (
        'b7140000-0000-4000-8009-000000000001',
        'GOCBUT10',
        'Ưu đãi Góc Bút 10%',
        'Giảm 10% tối đa 50.000đ cho đơn hàng văn phòng phẩm từ 100.000đ.',
        'PERCENTAGE', 10, 100000, 50000,
        100, 1, 0,
        DATE_SUB(NOW(), INTERVAL 1 DAY),
        DATE_ADD(NOW(), INTERVAL 180 DAY),
        1
    ),
    (
        'b7140000-0000-4000-8009-000000000002',
        'TUUTRUONG20',
        'Chào mùa tựu trường',
        'Ưu đãi chiến dịch mùa tựu trường: giảm 20% tối đa 100.000đ cho đơn từ 200.000đ.',
        'PERCENTAGE', 20, 200000, 100000,
        100, 1, 0,
        DATE_SUB(NOW(), INTERVAL 1 DAY),
        DATE_ADD(NOW(), INTERVAL 180 DAY),
        1
    ),
    (
        'b7140000-0000-4000-8009-000000000003',
        'TIETKIEM30',
        'Tiết kiệm 30.000đ',
        'Giảm trực tiếp 30.000đ cho đơn hàng văn phòng phẩm từ 250.000đ.',
        'FIXED_AMOUNT', 30000, 250000, NULL,
        50, 2, 0,
        DATE_SUB(NOW(), INTERVAL 1 DAY),
        DATE_ADD(NOW(), INTERVAL 180 DAY),
        1
    ),
    (
        'b7140000-0000-4000-8009-000000000004',
        'GOCBUT5K',
        'Ưu đãi đơn nhỏ',
        'Giảm trực tiếp 5.000đ cho đơn hàng từ 20.000đ, áp dụng tối đa 2 lần mỗi tài khoản.',
        'FIXED_AMOUNT', 5000, 20000, NULL,
        200, 2, 0,
        DATE_SUB(NOW(), INTERVAL 1 DAY),
        DATE_ADD(NOW(), INTERVAL 180 DAY),
        1
    ),
    (
        'b7140000-0000-4000-8009-000000000005',
        'HETHAN10',
        'Ưu đãi đã kết thúc 10%',
        'Mã giảm giá đã hết hạn dùng để kiểm thử trường hợp từ chối áp dụng.',
        'PERCENTAGE', 10, 50000, 30000,
        50, 1, 0,
        DATE_SUB(NOW(), INTERVAL 60 DAY),
        DATE_SUB(NOW(), INTERVAL 2 DAY),
        1
    ),
    (
        'b7140000-0000-4000-8009-000000000006',
        'TAMDUNG15',
        'Ưu đãi đang tạm dừng 15%',
        'Mã giảm giá còn thời hạn nhưng đã bị quản trị viên tạm dừng để kiểm thử.',
        'PERCENTAGE', 15, 100000, 50000,
        50, 1, 0,
        DATE_SUB(NOW(), INTERVAL 1 DAY),
        DATE_ADD(NOW(), INTERVAL 180 DAY),
        0
    );

COMMIT;
