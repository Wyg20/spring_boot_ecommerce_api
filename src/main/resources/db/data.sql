-- 种子数据：4 个分类 + 10 个示例商品 + 管理员账号 admin/admin123
-- 管理员口令 BCrypt（strength=10，已校验可匹配明文 admin123）
USE ecommerce;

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
