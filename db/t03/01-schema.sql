-- T03: run only on the new stationery_dev schema. MySQL 8 enforces CHECK constraints.
USE stationery_dev;
SET NAMES utf8mb4;

CREATE TABLE `category` (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    slug VARCHAR(50) NOT NULL UNIQUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    status INT NOT NULL DEFAULT 1,
    CONSTRAINT chk_category_status CHECK (status IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE TABLE `brand` (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    slug VARCHAR(50) NOT NULL UNIQUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
) ENGINE=InnoDB DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE TABLE `user` (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    email VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    fullname VARCHAR(50) NOT NULL,
    role INT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    status INT NOT NULL DEFAULT 1,
    CONSTRAINT chk_user_status CHECK (status IN (0, 1)),
    CONSTRAINT chk_user_role CHECK (role BETWEEN 0 AND 3)
) ENGINE=InnoDB DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE TABLE `product` (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    slug VARCHAR(255) NOT NULL UNIQUE,
    category_id VARCHAR(255) NOT NULL,
    brand_id VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    sale_unit VARCHAR(20) COLLATE utf8mb4_0900_as_cs NOT NULL,
    specification VARCHAR(255) NOT NULL,
    price BIGINT NOT NULL,
    discount BIGINT NOT NULL DEFAULT 0,
    stock INT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    status INT NOT NULL DEFAULT 1,
    CONSTRAINT chk_product_status CHECK (status IN (0, 1)),
    CONSTRAINT chk_product_price CHECK (price > 0),
    CONSTRAINT chk_product_discount CHECK (discount BETWEEN 0 AND price),
    CONSTRAINT chk_product_unit CHECK (sale_unit IN ('cây', 'bộ', 'quyển', 'xấp', 'ram', 'cái', 'hộp', 'chiếc')),
    CONSTRAINT chk_product_spec CHECK (CHAR_LENGTH(TRIM(specification)) > 0),
    CONSTRAINT chk_product_stock CHECK (stock >= 0),
    INDEX idx_product_category_status (category_id, status),
    INDEX idx_product_brand (brand_id),
    INDEX idx_product_status_created (status, created_at),
    CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES `category` (id),
    CONSTRAINT fk_product_brand FOREIGN KEY (brand_id) REFERENCES `brand` (id)
) ENGINE=InnoDB DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE TABLE `product_image` (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    product_id VARCHAR(255) NOT NULL,
    image VARCHAR(250) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX idx_image_gallery (product_id, created_at, id),
    CONSTRAINT fk_product_image_product FOREIGN KEY (product_id) REFERENCES `product` (id)
) ENGINE=InnoDB DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE TABLE `address` (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    user_id VARCHAR(255) NOT NULL,
    fullname VARCHAR(50) NOT NULL,
    phone VARCHAR(15) NOT NULL,
    speaddress VARCHAR(70) NOT NULL,
    ward VARCHAR(70) NOT NULL,
    city VARCHAR(70) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX idx_address_user (user_id),
    CONSTRAINT fk_address_user FOREIGN KEY (user_id) REFERENCES `user` (id)
) ENGINE=InnoDB DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE TABLE `cart` (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    user_id VARCHAR(255) NOT NULL UNIQUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_cart_user FOREIGN KEY (user_id) REFERENCES `user` (id)
) ENGINE=InnoDB DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE TABLE `cartitem` (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    cart_id VARCHAR(255) NOT NULL,
    product_id VARCHAR(255) NOT NULL,
    quantity INT NOT NULL,
    CONSTRAINT chk_cartitem_quantity CHECK (quantity BETWEEN 1 AND 15),
    UNIQUE KEY uq_cartitem_product (cart_id, product_id),
    INDEX idx_cartitem_product (product_id),
    CONSTRAINT fk_cartitem_cart FOREIGN KEY (cart_id) REFERENCES `cart` (id),
    CONSTRAINT fk_cartitem_product FOREIGN KEY (product_id) REFERENCES `product` (id)
) ENGINE=InnoDB DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE TABLE `orders` (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    user_id VARCHAR(255) NOT NULL,
    order_code VARCHAR(15) NOT NULL UNIQUE,
    fullname VARCHAR(50) NOT NULL,
    phone VARCHAR(15) NOT NULL,
    speaddress VARCHAR(70) NOT NULL,
    ward VARCHAR(70) NOT NULL,
    city VARCHAR(70) NOT NULL,
    paymethod VARCHAR(15) NOT NULL,
    status INT NOT NULL,
    total BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT chk_orders_method CHECK (paymethod IN ('cod', 'momo')),
    CONSTRAINT chk_orders_status CHECK (status BETWEEN -1 AND 5),
    CONSTRAINT chk_orders_total CHECK (total >= 0),
    INDEX idx_orders_user_created (user_id, created_at),
    INDEX idx_orders_status_created (status, created_at),
    CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES `user` (id)
) ENGINE=InnoDB DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE TABLE `orderdetail` (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    order_id VARCHAR(255) NOT NULL,
    product_id VARCHAR(255) NOT NULL,
    product_name VARCHAR(100) NOT NULL,
    sale_unit VARCHAR(20) COLLATE utf8mb4_0900_as_cs NOT NULL,
    specification VARCHAR(255) NOT NULL,
    quantity INT NOT NULL,
    price BIGINT NOT NULL,
    discount BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_detail_quantity CHECK (quantity > 0),
    CONSTRAINT chk_detail_price CHECK (price > 0),
    CONSTRAINT chk_detail_discount CHECK (discount BETWEEN 0 AND price),
    CONSTRAINT chk_detail_unit CHECK (sale_unit IN ('cây', 'bộ', 'quyển', 'xấp', 'ram', 'cái', 'hộp', 'chiếc')),
    CONSTRAINT chk_detail_spec CHECK (CHAR_LENGTH(TRIM(specification)) > 0),
    INDEX idx_detail_order (order_id),
    INDEX idx_detail_product_order (product_id, order_id),
    CONSTRAINT fk_orderdetail_order FOREIGN KEY (order_id) REFERENCES `orders` (id),
    CONSTRAINT fk_orderdetail_product FOREIGN KEY (product_id) REFERENCES `product` (id)
) ENGINE=InnoDB DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE TABLE `payment` (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    order_id VARCHAR(255) NOT NULL,
    paymethod VARCHAR(20) NOT NULL,
    amount BIGINT NOT NULL,
    transaction_id VARCHAR(100) NULL,
    status INT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT chk_payment_amount CHECK (amount >= 0),
    CONSTRAINT chk_payment_method CHECK (paymethod IN ('cod', 'momo')),
    CONSTRAINT chk_payment_status CHECK (status IN (0, 1)),
    INDEX idx_payment_order (order_id),
    CONSTRAINT fk_payment_order FOREIGN KEY (order_id) REFERENCES `orders` (id)
) ENGINE=InnoDB DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
