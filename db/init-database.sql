-- ============================================================
-- 电商平台数据库初始化脚本（MySQL 8）
-- 用法：IDEA 中连接 MySQL 后，打开本文件，全选执行即可（建库 + 建表 + 种子数据）
-- 说明：脚本可重复执行，不会破坏已有数据（IF NOT EXISTS / INSERT IGNORE）
-- 应用对应配置：spring.datasource.url 中的数据库名为 ecommerce
-- ============================================================

-- 1. 创建数据库（若不存在）
CREATE DATABASE IF NOT EXISTS ecommerce
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

-- 2. 切换到该数据库
USE ecommerce;

-- 3. 建表
CREATE TABLE IF NOT EXISTS t_user (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户 ID',
    username VARCHAR(50) NOT NULL COMMENT '登录名',
    password VARCHAR(100) NOT NULL COMMENT 'BCrypt 密文',
    role VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT 'USER / ADMIN',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1 启用 / 0 禁用',
    create_time DATETIME NOT NULL COMMENT '创建时间',
    update_time DATETIME NOT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

CREATE TABLE IF NOT EXISTS t_category (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '分类 ID',
    name VARCHAR(50) NOT NULL COMMENT '分类名称',
    parent_id BIGINT NOT NULL DEFAULT 0 COMMENT '父分类 ID，0 为顶级',
    sort INT NOT NULL DEFAULT 0 COMMENT '排序值，升序',
    create_time DATETIME NOT NULL COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_category_parent (parent_id),
    KEY idx_category_sort (sort)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品分类表';

CREATE TABLE IF NOT EXISTS t_product (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '商品 ID',
    name VARCHAR(100) NOT NULL COMMENT '商品名称',
    description VARCHAR(500) DEFAULT NULL COMMENT '商品描述',
    price DECIMAL(10,2) NOT NULL COMMENT '售价',
    stock INT NOT NULL DEFAULT 0 COMMENT '库存',
    category_id BIGINT NOT NULL COMMENT '分类 ID',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1 上架 / 0 下架',
    image VARCHAR(255) DEFAULT NULL COMMENT '图片 URL',
    create_time DATETIME NOT NULL COMMENT '创建时间',
    update_time DATETIME NOT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_product_category (category_id),
    KEY idx_product_status (status),
    KEY idx_product_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品表';

CREATE TABLE IF NOT EXISTS t_order (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '订单 ID',
    order_no VARCHAR(32) NOT NULL COMMENT '业务订单号',
    user_id BIGINT NOT NULL COMMENT '下单用户 ID',
    total_amount DECIMAL(10,2) NOT NULL COMMENT '订单总额',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING_PAY' COMMENT '订单状态',
    pay_time DATETIME DEFAULT NULL COMMENT '支付时间',
    create_time DATETIME NOT NULL COMMENT '创建时间',
    update_time DATETIME NOT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_order_user (user_id),
    KEY idx_order_status (status),
    KEY idx_order_user_status (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单表';

CREATE TABLE IF NOT EXISTS t_order_item (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '明细 ID',
    order_id BIGINT NOT NULL COMMENT '订单 ID',
    product_id BIGINT NOT NULL COMMENT '商品 ID',
    product_name VARCHAR(100) NOT NULL COMMENT '下单时商品名称快照',
    price DECIMAL(10,2) NOT NULL COMMENT '下单时单价快照',
    quantity INT NOT NULL COMMENT '购买数量',
    PRIMARY KEY (id),
    KEY idx_item_order (order_id),
    KEY idx_item_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单明细表';

-- 4. 种子数据：管理员账号 + 4 个分类 + 10 个示例商品
-- 管理员口令 BCrypt（strength=10，已校验可匹配明文 admin123）
INSERT IGNORE INTO t_user (id, username, password, role, status, create_time, update_time)
VALUES (1, 'admin', '$2a$10$gAHV6ldFqu0Bqy2VmjQfiu4GP16JBkDaat32gWUnsYbOkJu5v.b32', 'ADMIN', 1, NOW(), NOW());

INSERT IGNORE INTO t_category (id, name, parent_id, sort, create_time) VALUES
    (1, '数码电子', 0, 1, NOW()),
    (2, '家居生活', 0, 2, NOW()),
    (3, '服饰鞋包', 0, 3, NOW()),
    (4, '图书文娱', 0, 4, NOW());

INSERT IGNORE INTO t_product (id, name, description, price, stock, category_id, status, image, create_time, update_time) VALUES
    (1, '无线蓝牙耳机 Pro', '主动降噪，续航 30 小时', 299.00, 100, 1, 1, 'https://example.com/images/earphone.png', NOW(), NOW()),
    (2, '智能手表 S2', '心率血氧监测，50 米防水', 899.00, 50, 1, 1, 'https://example.com/images/watch.png', NOW(), NOW()),
    (3, '便携蓝牙音箱', '360 度环绕音效，IPX7 防水', 199.00, 80, 1, 1, 'https://example.com/images/speaker.png', NOW(), NOW()),
    (4, '北欧简约台灯', '三档色温，护眼柔光', 129.00, 120, 2, 1, 'https://example.com/images/lamp.png', NOW(), NOW()),
    (5, '记忆棉护颈枕', '慢回弹记忆棉，缓解颈部压力', 89.00, 200, 2, 1, 'https://example.com/images/pillow.png', NOW(), NOW()),
    (6, '纯棉宽松 T 恤', '亲肤透气，四季百搭', 79.00, 150, 3, 1, 'https://example.com/images/tshirt.png', NOW(), NOW()),
    (7, '轻量运动双肩包', '大容量防泼水，通勤运动两用', 159.00, 60, 3, 1, 'https://example.com/images/backpack.png', NOW(), NOW()),
    (8, '《 lightweight Java 实战》', 'Java 后端开发入门到进阶', 68.00, 300, 4, 1, 'https://example.com/images/book-java.png', NOW(), NOW()),
    (9, '创意手账本套装', '含贴纸与彩色胶带，记录生活', 39.90, 250, 4, 1, 'https://example.com/images/notebook.png', NOW(), NOW()),
    (10, '桌面机械键盘', '青轴手感，全键无冲', 359.00, 40, 1, 1, 'https://example.com/images/keyboard.png', NOW(), NOW());

-- 5. 验证
 SELECT COUNT(*) AS user_count FROM t_user;      -- 应为 1
-- SELECT COUNT(*) AS category_count FROM t_category; -- 应为 4
-- SELECT COUNT(*) AS product_count FROM t_product;   -- 应为 10
