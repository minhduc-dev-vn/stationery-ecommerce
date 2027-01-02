-- T14.1 Migration: Quản lý và sử dụng mã giảm giá (Voucher) cho Góc Bút.
-- Chạy an toàn trên MySQL 8 cho cả database mới (qua Docker init) và database T03/T13 đã có dữ liệu.
-- Có thể chạy lại nhiều lần (idempotent): không tạo trùng bảng, cột, chỉ mục hay ràng buộc, không làm mất dữ liệu cũ.
-- Không sửa schema hoặc dữ liệu database Fahasa T01.

SET NAMES utf8mb4;

-- 1. Tạo bảng vouchers
CREATE TABLE IF NOT EXISTS `vouchers` (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    description TEXT NULL,
    discount_type VARCHAR(20) NOT NULL,
    discount_value BIGINT NOT NULL,
    min_order_amount BIGINT NOT NULL DEFAULT 0,
    max_discount_amount BIGINT NULL,
    usage_limit INT NOT NULL,
    per_user_limit INT NOT NULL DEFAULT 1,
    used_count INT NOT NULL DEFAULT 0,
    start_at DATETIME(6) NOT NULL,
    end_at DATETIME(6) NOT NULL,
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT chk_vouchers_type CHECK (discount_type IN ('PERCENTAGE', 'FIXED_AMOUNT')),
    CONSTRAINT chk_vouchers_value CHECK (discount_value > 0),
    CONSTRAINT chk_vouchers_pct CHECK (discount_type <> 'PERCENTAGE' OR (discount_value BETWEEN 1 AND 100)),
    CONSTRAINT chk_vouchers_min_order CHECK (min_order_amount >= 0),
    CONSTRAINT chk_vouchers_max_disc CHECK (max_discount_amount IS NULL OR max_discount_amount > 0),
    CONSTRAINT chk_vouchers_limits CHECK (usage_limit >= 1 AND per_user_limit >= 1 AND per_user_limit <= usage_limit),
    CONSTRAINT chk_vouchers_used_count CHECK (used_count >= 0 AND used_count <= usage_limit),
    CONSTRAINT chk_vouchers_dates CHECK (end_at > start_at),
    INDEX idx_vouchers_active_dates (active, start_at, end_at)
) ENGINE=InnoDB DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

-- 2. Tạo bảng voucher_usages (lịch sử giữ / sử dụng / giải phóng / hoàn lượt theo khách hàng và đơn hàng)
CREATE TABLE IF NOT EXISTS `voucher_usages` (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    voucher_id VARCHAR(255) NOT NULL,
    user_id VARCHAR(255) NOT NULL,
    order_id VARCHAR(255) NOT NULL UNIQUE,
    voucher_code VARCHAR(50) NOT NULL,
    discount_amount BIGINT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT chk_vu_status CHECK (status IN ('RESERVED', 'USED', 'RELEASED', 'REFUNDED')),
    CONSTRAINT chk_vu_discount CHECK (discount_amount >= 0),
    INDEX idx_vu_voucher_user_status (voucher_id, user_id, status),
    INDEX idx_vu_voucher_status (voucher_id, status),
    INDEX idx_vu_user_created (user_id, created_at),
    CONSTRAINT fk_vu_voucher FOREIGN KEY (voucher_id) REFERENCES `vouchers` (id),
    CONSTRAINT fk_vu_user FOREIGN KEY (user_id) REFERENCES `user` (id),
    CONSTRAINT fk_vu_order FOREIGN KEY (order_id) REFERENCES `orders` (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

-- 3. Bổ sung cột snapshot voucher vào bảng orders một cách idempotent (không ảnh hưởng đơn hàng cũ)
DROP PROCEDURE IF EXISTS `sp_t14_1_migrate_orders`;

DELIMITER //
CREATE PROCEDURE `sp_t14_1_migrate_orders`()
BEGIN
    DECLARE v_db VARCHAR(64);
    SET v_db = DATABASE();

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = v_db AND TABLE_NAME = 'orders' AND COLUMN_NAME = 'voucher_id'
    ) THEN
        ALTER TABLE `orders` ADD COLUMN `voucher_id` VARCHAR(255) NULL AFTER `total`;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = v_db AND TABLE_NAME = 'orders' AND COLUMN_NAME = 'voucher_code'
    ) THEN
        ALTER TABLE `orders` ADD COLUMN `voucher_code` VARCHAR(50) NULL AFTER `voucher_id`;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = v_db AND TABLE_NAME = 'orders' AND COLUMN_NAME = 'subtotal'
    ) THEN
        ALTER TABLE `orders` ADD COLUMN `subtotal` BIGINT NOT NULL DEFAULT 0 AFTER `voucher_code`;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = v_db AND TABLE_NAME = 'orders' AND COLUMN_NAME = 'voucher_discount'
    ) THEN
        ALTER TABLE `orders` ADD COLUMN `voucher_discount` BIGINT NOT NULL DEFAULT 0 AFTER `subtotal`;
    END IF;

    -- Đồng bộ subtotal = total cho các đơn hàng lịch sử trước T14.1 (không có voucher, không đổi total)
    UPDATE `orders`
    SET `subtotal` = `total`, `voucher_discount` = 0
    WHERE `subtotal` = 0 AND `total` > 0 AND `voucher_id` IS NULL;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.STATISTICS
        WHERE TABLE_SCHEMA = v_db AND TABLE_NAME = 'orders' AND INDEX_NAME = 'idx_orders_voucher'
    ) THEN
        ALTER TABLE `orders` ADD INDEX `idx_orders_voucher` (`voucher_id`);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.TABLE_CONSTRAINTS
        WHERE TABLE_SCHEMA = v_db AND TABLE_NAME = 'orders' AND CONSTRAINT_NAME = 'fk_orders_voucher'
    ) THEN
        ALTER TABLE `orders`
            ADD CONSTRAINT `fk_orders_voucher` FOREIGN KEY (`voucher_id`) REFERENCES `vouchers` (`id`);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.TABLE_CONSTRAINTS
        WHERE TABLE_SCHEMA = v_db AND TABLE_NAME = 'orders' AND CONSTRAINT_NAME = 'chk_orders_subtotal'
    ) THEN
        ALTER TABLE `orders` ADD CONSTRAINT `chk_orders_subtotal` CHECK (`subtotal` >= 0);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.TABLE_CONSTRAINTS
        WHERE TABLE_SCHEMA = v_db AND TABLE_NAME = 'orders' AND CONSTRAINT_NAME = 'chk_orders_voucher_discount'
    ) THEN
        ALTER TABLE `orders` ADD CONSTRAINT `chk_orders_voucher_discount` CHECK (`voucher_discount` >= 0);
    END IF;
END //
DELIMITER ;

CALL `sp_t14_1_migrate_orders`();
DROP PROCEDURE IF EXISTS `sp_t14_1_migrate_orders`;
