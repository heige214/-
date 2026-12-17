-- ============================================================
-- 青禾支付云 · 门店终端种子数据（对应前端 mock/storeData.ts）
-- 登录账号（初始密码均为 123456，BCrypt 哈希）：
--   店长  王店长  13900001001
--   店员  小李    13900001002
--   店员  小赵    13900001003
--   店员  小孙    13900001004（已停用）
-- 仅用于空库初始化，重复执行会主键冲突，请勿重复跑。
-- ============================================================

SET NAMES utf8mb4;
START TRANSACTION;

-- 门店
INSERT INTO store (id, code, name, status) VALUES
  ('S001', 'GM001', '青禾茶饮·人民路店', 1);

-- 店员（password_hash 对应明文 123456）
INSERT INTO store_staff (id, store_id, name, phone, password_hash, role, shift_name, status, created_at) VALUES
  ('st1', 'S001', '王店长', '13900001001', '$2a$10$p4EO6QFDtkI9dUojq5rgCe8lKIYvrB/dPDrtIfuhbFzpMTiVGkoHK', 'manager', '早班', 1, DATE_SUB(NOW(3), INTERVAL 300 DAY)),
  ('st2', 'S001', '小李',   '13900001002', '$2a$10$p4EO6QFDtkI9dUojq5rgCe8lKIYvrB/dPDrtIfuhbFzpMTiVGkoHK', 'clerk',   '早班', 1, DATE_SUB(NOW(3), INTERVAL 180 DAY)),
  ('st3', 'S001', '小赵',   '13900001003', '$2a$10$p4EO6QFDtkI9dUojq5rgCe8lKIYvrB/dPDrtIfuhbFzpMTiVGkoHK', 'clerk',   '晚班', 1, DATE_SUB(NOW(3), INTERVAL 90 DAY)),
  ('st4', 'S001', '小孙',   '13900001004', '$2a$10$p4EO6QFDtkI9dUojq5rgCe8lKIYvrB/dPDrtIfuhbFzpMTiVGkoHK', 'clerk',   '晚班', 0, DATE_SUB(NOW(3), INTERVAL 220 DAY));

-- 商品
INSERT INTO product (id, store_id, name, price, color, status, sold_out, sort_no) VALUES
  ('p1', 'S001', '茉莉奶绿', 1800, '#cfe0c3', 1, 0, 1),
  ('p2', 'S001', '乌龙拿铁', 2200, '#e2cfb8', 1, 0, 2),
  ('p3', 'S001', '杨枝甘露', 2600, '#f2d9a8', 1, 0, 3),
  ('p4', 'S001', '柠檬红茶', 1600, '#e8dda6', 1, 0, 4),
  ('p5', 'S001', '桂花乌龙', 2000, '#d8d2b0', 1, 0, 5),
  ('p6', 'S001', '生椰拿铁', 2400, '#e6dcc8', 1, 0, 6);

-- 会员
INSERT INTO member (id, store_id, name, phone, level, balance, created_at) VALUES
  ('m1', 'S001', '陈女士', '13800001001', 'SILVER', 16010, DATE_SUB(NOW(3), INTERVAL 120 DAY)),
  ('m2', 'S001', '林先生', '13800001002', 'GOLD',   32600, DATE_SUB(NOW(3), INTERVAL 96 DAY)),
  ('m3', 'S001', '周小姐', '13800001003', 'NORMAL',  7660, DATE_SUB(NOW(3), INTERVAL 42 DAY)),
  ('m4', 'S001', '吴女士', '13800001004', 'SILVER', 10000, DATE_SUB(NOW(3), INTERVAL 30 DAY)),
  ('m5', 'S001', '郑先生', '13800001005', 'NORMAL',     0, DATE_SUB(NOW(3), INTERVAL 8 DAY));

-- 班次：当前班次 + 历史日结
INSERT INTO shift (id, store_id, cashier_id, started_at, ended_at, status, order_count, received_amount, refund_amount, counted_amount, difference_amount, confirmed_by, confirmed_at) VALUES
  ('sh_cur', 'S001', 'st2', DATE_SUB(NOW(3), INTERVAL 3 HOUR), NULL, 'active', 0, 0, 0, NULL, NULL, NULL, NULL),
  ('sh1', 'S001', 'st3', CONCAT(DATE_SUB(CURDATE(), INTERVAL 1 DAY), ' 08:00:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 1 DAY), ' 22:06:00'), 'closed', 42, 128600, 2200, 126400, 0,    'st1', CONCAT(DATE_SUB(CURDATE(), INTERVAL 1 DAY), ' 22:06:00')),
  ('sh2', 'S001', 'st2', CONCAT(DATE_SUB(CURDATE(), INTERVAL 2 DAY), ' 08:00:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 2 DAY), ' 21:48:00'), 'closed', 38, 113200, 0,    113000, -200, 'st1', CONCAT(DATE_SUB(CURDATE(), INTERVAL 2 DAY), ' 21:48:00')),
  ('sh3', 'S001', 'st1', CONCAT(DATE_SUB(CURDATE(), INTERVAL 3 DAY), ' 08:00:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 3 DAY), ' 22:15:00'), 'closed', 51, 154800, 3600, 151200, 0,    'st1', CONCAT(DATE_SUB(CURDATE(), INTERVAL 3 DAY), ' 22:15:00'));

-- 订单
INSERT INTO store_order (id, store_id, order_no, shift_id, member_id, subtotal, discount, amount, pay_method, status, cashier_id, refund_at, refund_by, refund_reason, created_at) VALUES
  ('o1', 'S001', 'QH202612160001', 'sh_cur', NULL, 3600, 0,   3600, 'scan',    'paid',     'st2', NULL, NULL, NULL, DATE_SUB(NOW(3), INTERVAL 2 HOUR)),
  ('o2', 'S001', 'QH202612160002', 'sh_cur', 'm1', 4200, 210, 3990, 'balance', 'paid',     'st2', NULL, NULL, NULL, DATE_SUB(NOW(3), INTERVAL 1 HOUR)),
  ('o3', 'S001', 'QH202612160003', 'sh_cur', NULL, 2200, 0,   2200, 'card',    'paid',     'st1', NULL, NULL, NULL, DATE_SUB(NOW(3), INTERVAL 30 MINUTE)),
  ('o4', 'S001', 'QH202612160004', 'sh_cur', 'm2', 4800, 480, 4320, 'scan',    'refunded', 'st2', DATE_SUB(NOW(3), INTERVAL 10 MINUTE), 'st1', '顾客取消订单', DATE_SUB(NOW(3), INTERVAL 1 HOUR)),
  ('o5', 'S001', 'QH202612150001', 'sh1',    NULL, 3200, 0,   3200, 'card',    'paid',     'st3', NULL, NULL, NULL, CONCAT(DATE_SUB(CURDATE(), INTERVAL 1 DAY), ' 17:42:10'));

-- 订单明细
INSERT INTO order_item (id, order_id, product_id, product_name, price, qty) VALUES
  ('oi1', 'o1', 'p1', '茉莉奶绿', 1800, 2),
  ('oi2', 'o2', 'p3', '杨枝甘露', 2600, 1),
  ('oi3', 'o2', 'p4', '柠檬红茶', 1600, 1),
  ('oi4', 'o3', 'p2', '乌龙拿铁', 2200, 1),
  ('oi5', 'o4', 'p6', '生椰拿铁', 2400, 2),
  ('oi6', 'o5', 'p4', '柠檬红茶', 1600, 2);

-- 会员储值流水
INSERT INTO member_log (id, store_id, member_id, type, amount, balance_after, order_id, note, created_by, created_at) VALUES
  ('ml1', 'S001', 'm1', 'recharge', 20000, 20000, NULL, '门店充值 · 扫码', 'st1', DATE_SUB(NOW(3), INTERVAL 2 DAY)),
  ('ml2', 'S001', 'm1', 'consume',   3990, 16010, 'o2', '消费 · QH202612160002', 'st2', DATE_SUB(NOW(3), INTERVAL 1 HOUR)),
  ('ml3', 'S001', 'm2', 'recharge', 32600, 32600, NULL, '门店充值 · 扫码', 'st1', DATE_SUB(NOW(3), INTERVAL 10 DAY)),
  ('ml4', 'S001', 'm3', 'recharge', 10000, 10000, NULL, '门店充值 · 扫码', 'st2', DATE_SUB(NOW(3), INTERVAL 14 DAY)),
  ('ml5', 'S001', 'm3', 'consume',   2340,  7660, NULL, '消费', 'st2', DATE_SUB(NOW(3), INTERVAL 5 DAY)),
  ('ml6', 'S001', 'm4', 'recharge', 10000, 10000, NULL, '门店充值 · 扫码', 'st1', DATE_SUB(NOW(3), INTERVAL 20 DAY));

-- 终端设备（备用 POS 离线，其余在线）
INSERT INTO device (id, store_id, name, type, code, online, last_active) VALUES
  ('d1', 'S001', 'POS 一体机 #1', 'POS',     'POS-GM-001',  1, DATE_SUB(NOW(3), INTERVAL 1 MINUTE)),
  ('d2', 'S001', 'POS 一体机 #2', 'POS',     'POS-GM-002',  1, DATE_SUB(NOW(3), INTERVAL 2 MINUTE)),
  ('d3', 'S001', '吧台扫码盒',    'QR',      'SCAN-GM-001', 1, DATE_SUB(NOW(3), INTERVAL 5 MINUTE)),
  ('d4', 'S001', '小票打印机',    'PRINTER', 'PRT-GM-001',  1, DATE_SUB(NOW(3), INTERVAL 3 MINUTE)),
  ('d5', 'S001', '门口收款立牌',  'QR',      'QR-GM-002',   1, DATE_SUB(NOW(3), INTERVAL 6 MINUTE)),
  ('d6', 'S001', '备用 POS',      'POS',     'POS-GM-003',  0, DATE_SUB(NOW(3), INTERVAL 8 HOUR));

COMMIT;
