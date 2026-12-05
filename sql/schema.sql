CREATE DATABASE IF NOT EXISTS campus_market CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE campus_market;
CREATE TABLE IF NOT EXISTS fee_level (id INT PRIMARY KEY, basis_points INT NOT NULL CHECK (basis_points BETWEEN 0 AND 10000)) ENGINE=InnoDB;
INSERT IGNORE INTO fee_level VALUES (1,10),(2,20),(3,50),(4,75),(5,100),(6,110),(7,120),(8,130),(9,140),(10,150),(11,160),(12,170),(13,180),(14,190),(15,200);
CREATE TABLE IF NOT EXISTS member (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, login_id VARCHAR(32) NOT NULL UNIQUE, password_hash VARCHAR(100) NOT NULL,
 role VARCHAR(12) NOT NULL, status VARCHAR(12) NOT NULL, name VARCHAR(60) NOT NULL, phone VARCHAR(20) NOT NULL,
 email VARCHAR(120), city VARCHAR(60), gender VARCHAR(12) NOT NULL, bank_account CHAR(16),
 license_key VARCHAR(100), identity_key VARCHAR(100), merchant_level INT, balance BIGINT NOT NULL DEFAULT 0 CHECK (balance>=0),
 points BIGINT NOT NULL DEFAULT 0 CHECK (points>=0), banned_until DATETIME(6), shop_closed BOOLEAN NOT NULL DEFAULT FALSE,
 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), FOREIGN KEY (merchant_level) REFERENCES fee_level(id), INDEX (status,role)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS login_session (
 id CHAR(64) PRIMARY KEY, member_id BIGINT NOT NULL, expires_at DATETIME(6) NOT NULL,
 FOREIGN KEY (member_id) REFERENCES member(id), INDEX (expires_at)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS market_account (id INT PRIMARY KEY, escrow BIGINT NOT NULL CHECK(escrow>=0), fees BIGINT NOT NULL CHECK(fees>=0)) ENGINE=InnoDB;
INSERT IGNORE INTO market_account VALUES (1,0,0);
CREATE TABLE IF NOT EXISTS media_file (id CHAR(36) PRIMARY KEY, owner_id BIGINT NOT NULL, FOREIGN KEY(owner_id) REFERENCES member(id)) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS product (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, merchant_id BIGINT NOT NULL, name VARCHAR(100) NOT NULL, category VARCHAR(60) NOT NULL,
 original_price BIGINT NOT NULL CHECK(original_price>0), price BIGINT NOT NULL CHECK(price>0),
 dimensions VARCHAR(80) NOT NULL, instructions VARCHAR(2200) NOT NULL, negotiable BOOLEAN NOT NULL,
 condition_grade VARCHAR(16) NOT NULL, stock INT NOT NULL CHECK(stock>=0), sales INT NOT NULL DEFAULT 0 CHECK(sales>=0),
 status VARCHAR(16) NOT NULL, images TEXT NOT NULL, created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 CHECK(price<=original_price), FOREIGN KEY(merchant_id) REFERENCES member(id), INDEX(merchant_id,status), INDEX(status,price,id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS cart_item (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, buyer_id BIGINT NOT NULL, product_id BIGINT NOT NULL, quantity INT NOT NULL CHECK(quantity>0),
 UNIQUE KEY (buyer_id,product_id), FOREIGN KEY(buyer_id) REFERENCES member(id), FOREIGN KEY(product_id) REFERENCES product(id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS market_order (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, batch_id CHAR(36) NOT NULL, buyer_id BIGINT NOT NULL, merchant_id BIGINT NOT NULL,
 product_id BIGINT NOT NULL, product_name VARCHAR(100) NOT NULL, quantity INT NOT NULL CHECK(quantity>0), gross BIGINT NOT NULL,
 cash BIGINT NOT NULL CHECK(cash>=0), spent_points BIGINT NOT NULL, earned_points BIGINT NOT NULL,
 points_released BOOLEAN NOT NULL DEFAULT FALSE, fee_bps INT NOT NULL, fee BIGINT NOT NULL,
 status VARCHAR(24) NOT NULL, return_reason VARCHAR(500), shipping_ref VARCHAR(100), return_ref VARCHAR(100),
 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), shipped_at DATETIME(6), completed_at DATETIME(6),
 FOREIGN KEY(buyer_id) REFERENCES member(id), FOREIGN KEY(merchant_id) REFERENCES member(id), FOREIGN KEY(product_id) REFERENCES product(id),
 INDEX(buyer_id,id), INDEX(merchant_id,id), INDEX(status,shipped_at), INDEX(status,points_released,completed_at), INDEX(batch_id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS review (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, order_id BIGINT NOT NULL, product_id BIGINT NOT NULL,
 author_id BIGINT NOT NULL, subject_id BIGINT NOT NULL, kind VARCHAR(16) NOT NULL, stars INT NOT NULL CHECK(stars BETWEEN 1 AND 5),
 service_stars INT CHECK(service_stars BETWEEN 1 AND 5), content VARCHAR(1000) NOT NULL, created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 UNIQUE KEY(order_id,kind), FOREIGN KEY(order_id) REFERENCES market_order(id), FOREIGN KEY(product_id) REFERENCES product(id),
 FOREIGN KEY(author_id) REFERENCES member(id), FOREIGN KEY(subject_id) REFERENCES member(id), INDEX(product_id,kind), INDEX(subject_id,kind)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS buyer_block (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, owner_id BIGINT NOT NULL, buyer_id BIGINT NOT NULL, reason VARCHAR(500) NOT NULL,
 UNIQUE KEY(owner_id,buyer_id), FOREIGN KEY(buyer_id) REFERENCES member(id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS banner (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, title VARCHAR(100) NOT NULL, image_path VARCHAR(150) NOT NULL,
 product_id BIGINT, merchant_id BIGINT, sort_order INT NOT NULL, enabled BOOLEAN NOT NULL,
 FOREIGN KEY(product_id) REFERENCES product(id), FOREIGN KEY(merchant_id) REFERENCES member(id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS ledger_entry (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, member_id BIGINT, order_id BIGINT, kind VARCHAR(24) NOT NULL,
 cash_delta BIGINT NOT NULL, points_delta BIGINT NOT NULL, escrow_delta BIGINT NOT NULL, fee_delta BIGINT NOT NULL,
 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), FOREIGN KEY(member_id) REFERENCES member(id),
 FOREIGN KEY(order_id) REFERENCES market_order(id), INDEX(member_id,id)
) ENGINE=InnoDB;
