-- ============================================================
-- 青禾支付云 · 门店终端数据库表结构（精简版 v1.0）
-- 范围：门店终端 6 模块（收银 / 本店流水 / 本店会员 / 交接班与日结 / 本店店员 / 终端设备）
-- 角色：店长 manager、店员 clerk（仅两种，权限在后端按 role 判定，不建 RBAC 表）
-- 约定：
--   1. 金额一律 BIGINT 存「分」；时间 DATETIME(3)；
--   2. 主键 VARCHAR(32)，与前端 id:string 一致；
--   3. 单门店场景先不引入 tenant_id（后续要多租户再统一加列）；
--   4. 不建外键，引用完整性由后端事务保证（与旧版权限 DDL 风格一致）。
-- MySQL 8.0 / InnoDB / utf8mb4
-- ============================================================

SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 1. 门店
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS store (
  id          VARCHAR(32) NOT NULL COMMENT '门店ID',
  code        VARCHAR(32) NOT NULL COMMENT '门店编码，如 GM001',
  name        VARCHAR(64) NOT NULL COMMENT '门店名称',
  status      TINYINT     NOT NULL DEFAULT 1 COMMENT '1营业 0停业',
  sold_out_date DATE      DEFAULT NULL COMMENT '本店今日售罄日期，等于当天则全店暂停开单，隔天自动失效',
  created_at  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_store_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='门店';

-- ------------------------------------------------------------
-- 2. 店员账号（店长 / 店员共用，手机号即登录账号）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS store_staff (
  id            VARCHAR(32)  NOT NULL COMMENT '员工ID',
  store_id      VARCHAR(32)  NOT NULL COMMENT '所属门店 store.id',
  name          VARCHAR(32)  NOT NULL COMMENT '姓名',
  phone         VARCHAR(20)  NOT NULL COMMENT '手机号，同时是登录账号',
  password_hash VARCHAR(128) NOT NULL COMMENT 'BCrypt 哈希，禁止明文',
  role          VARCHAR(16)  NOT NULL DEFAULT 'clerk' COMMENT 'manager 店长 / clerk 店员',
  shift_name    VARCHAR(16)  NOT NULL DEFAULT '早班' COMMENT '班次名称：早班 / 晚班',
  status        TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0停用（停用后禁止登录）',
  last_login_at DATETIME(3)  DEFAULT NULL COMMENT '最近登录时间',
  pwd_updated_at DATETIME(3) DEFAULT NULL COMMENT '最近改密时间',
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_staff_phone (phone),
  KEY idx_staff_store (store_id, status),
  CONSTRAINT ck_staff_role CHECK (role IN ('manager', 'clerk'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='门店店员账号';

-- ------------------------------------------------------------
-- 3. 商品（本店在售商品 + 今日售罄标记）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS product (
  id            VARCHAR(32) NOT NULL COMMENT '商品ID',
  store_id      VARCHAR(32) NOT NULL COMMENT '所属门店',
  name          VARCHAR(64) NOT NULL COMMENT '商品名称',
  price         BIGINT      NOT NULL COMMENT '单价（分）',
  color         VARCHAR(16) DEFAULT NULL COMMENT '收银台色块，如 #cfe0c3',
  status        TINYINT     NOT NULL DEFAULT 1 COMMENT '1上架 0下架',
  sold_out      TINYINT     NOT NULL DEFAULT 0 COMMENT '本店今日售罄：1已售罄',
  sold_out_date DATE        DEFAULT NULL COMMENT '售罄标记日期，仅当天有效；隔天自动失效',
  sort_no       INT         NOT NULL DEFAULT 0 COMMENT '排序',
  created_at    DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_product_store_name (store_id, name),
  KEY idx_product_store (store_id, status, sort_no),
  CONSTRAINT ck_product_price CHECK (price >= 0),
  CONSTRAINT ck_product_soldout CHECK (sold_out IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品';

-- ------------------------------------------------------------
-- 4. 会员
--    等级折扣：NORMAL 普通=1，SILVER 银卡=0.95，GOLD 金卡=0.9（折扣率在后端常量配置）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS member (
  id         VARCHAR(32) NOT NULL COMMENT '会员ID',
  store_id   VARCHAR(32) NOT NULL COMMENT '所属门店',
  name       VARCHAR(32) NOT NULL COMMENT '姓名',
  phone      VARCHAR(20) NOT NULL COMMENT '手机号',
  level      VARCHAR(16) NOT NULL DEFAULT 'NORMAL' COMMENT 'NORMAL 普通 / SILVER 银卡 / GOLD 金卡',
  balance    BIGINT      NOT NULL DEFAULT 0 COMMENT '储值余额（分）',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_member_store_phone (store_id, phone),
  KEY idx_member_phone (phone),
  CONSTRAINT ck_member_level CHECK (level IN ('NORMAL', 'SILVER', 'GOLD')),
  CONSTRAINT ck_member_balance CHECK (balance >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员';

-- ------------------------------------------------------------
-- 5. 会员储值流水（充值 / 消费 / 退款退回）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS member_log (
  id            VARCHAR(32)  NOT NULL COMMENT '流水ID',
  store_id      VARCHAR(32)  NOT NULL COMMENT '所属门店',
  member_id     VARCHAR(32)  NOT NULL COMMENT '会员 member.id',
  type          VARCHAR(16)  NOT NULL COMMENT 'recharge 充值 / consume 消费 / refund 退款退回',
  amount        BIGINT       NOT NULL COMMENT '发生金额（分），恒为正数',
  balance_after BIGINT       NOT NULL COMMENT '本次变动后余额（分）',
  order_id      VARCHAR(32)  DEFAULT NULL COMMENT '消费/退款关联订单 store_order.id',
  note          VARCHAR(128) NOT NULL DEFAULT '' COMMENT '说明，如「门店充值 · 扫码」',
  created_by    VARCHAR(32)  NOT NULL COMMENT '操作人 store_staff.id',
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_mlog_member_time (member_id, created_at),
  KEY idx_mlog_order (order_id),
  CONSTRAINT ck_mlog_type CHECK (type IN ('recharge', 'consume', 'refund')),
  CONSTRAINT ck_mlog_amount CHECK (amount > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员储值流水';

-- ------------------------------------------------------------
-- 6. 班次（当前班次 + 日结历史）
--    当班进行中：订单数/实收/退款按 store_order.shift_id 实时汇总；
--    交班确认时把汇总结果写入下方快照列，此后订单再退款也不影响历史日结。
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS shift (
  id                VARCHAR(32) NOT NULL COMMENT '班次ID',
  store_id          VARCHAR(32) NOT NULL COMMENT '所属门店',
  cashier_id        VARCHAR(32) NOT NULL COMMENT '当班收银员 store_staff.id',
  started_at        DATETIME(3) NOT NULL COMMENT '开班时间',
  ended_at          DATETIME(3) DEFAULT NULL COMMENT '交班时间',
  status            VARCHAR(16) NOT NULL DEFAULT 'active' COMMENT 'active 当班中 / closed 已交班',
  order_count       INT         NOT NULL DEFAULT 0 COMMENT '交班快照：当班订单数',
  received_amount   BIGINT      NOT NULL DEFAULT 0 COMMENT '交班快照：当班实收（分）',
  refund_amount     BIGINT      NOT NULL DEFAULT 0 COMMENT '交班快照：当班退款（分）',
  counted_amount    BIGINT      DEFAULT NULL COMMENT '交班实点金额（分）',
  difference_amount BIGINT      DEFAULT NULL COMMENT '差异 = 实点 − (实收 − 退款)',
  confirmed_by      VARCHAR(32) DEFAULT NULL COMMENT '确认交班的店长 store_staff.id',
  confirmed_at      DATETIME(3) DEFAULT NULL COMMENT '确认时间',
  PRIMARY KEY (id),
  KEY idx_shift_store_time (store_id, started_at),
  KEY idx_shift_status (store_id, status),
  CONSTRAINT ck_shift_status CHECK (status IN ('active', 'closed'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='班次与日结';

-- ------------------------------------------------------------
-- 7. 订单
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS store_order (
  id            VARCHAR(32)  NOT NULL COMMENT '订单ID',
  store_id      VARCHAR(32)  NOT NULL COMMENT '所属门店',
  order_no      VARCHAR(32)  NOT NULL COMMENT '订单号，如 QH202612160100',
  shift_id      VARCHAR(32)  NOT NULL COMMENT '所属班次 shift.id',
  member_id     VARCHAR(32)  DEFAULT NULL COMMENT '会员ID，散客为 NULL',
  subtotal      BIGINT       NOT NULL COMMENT '原价合计（分）',
  discount      BIGINT       NOT NULL DEFAULT 0 COMMENT '会员折扣优惠（分）',
  amount        BIGINT       NOT NULL COMMENT '实收（分）= subtotal - discount',
  pay_method    VARCHAR(16)  NOT NULL COMMENT 'scan 扫码 / card 银行卡 / balance 会员储值',
  status        VARCHAR(16)  NOT NULL DEFAULT 'paid' COMMENT 'paid 已支付 / refunded 已退款',
  cashier_id    VARCHAR(32)  NOT NULL COMMENT '收银员 store_staff.id',
  refund_at     DATETIME(3)  DEFAULT NULL COMMENT '退款时间',
  refund_by     VARCHAR(32)  DEFAULT NULL COMMENT '退款操作店长 store_staff.id',
  refund_reason VARCHAR(255) DEFAULT NULL COMMENT '退款原因',
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '下单时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_order_no (order_no),
  KEY idx_order_store_time (store_id, created_at),
  KEY idx_order_shift (shift_id),
  KEY idx_order_member (member_id),
  KEY idx_order_cashier (store_id, cashier_id),
  CONSTRAINT ck_order_method CHECK (pay_method IN ('scan', 'card', 'balance')),
  CONSTRAINT ck_order_status CHECK (status IN ('paid', 'refunded')),
  CONSTRAINT ck_order_amount CHECK (subtotal >= 0 AND discount >= 0 AND amount >= 0 AND amount = subtotal - discount)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='门店订单';

-- ------------------------------------------------------------
-- 8. 订单明细（下单时商品名/单价快照）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS order_item (
  id           VARCHAR(32) NOT NULL COMMENT '明细ID',
  order_id     VARCHAR(32) NOT NULL COMMENT '订单 store_order.id',
  product_id   VARCHAR(32) DEFAULT NULL COMMENT '商品 product.id（商品被删时仍可保留快照）',
  product_name VARCHAR(64) NOT NULL COMMENT '下单时商品名称',
  price        BIGINT      NOT NULL COMMENT '下单时单价（分）',
  qty          INT         NOT NULL DEFAULT 1 COMMENT '数量',
  PRIMARY KEY (id),
  KEY idx_item_order (order_id),
  CONSTRAINT ck_item_price CHECK (price >= 0),
  CONSTRAINT ck_item_qty CHECK (qty > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单明细';

-- ------------------------------------------------------------
-- 9. 终端设备
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS device (
  id          VARCHAR(32) NOT NULL COMMENT '设备ID',
  store_id    VARCHAR(32) NOT NULL COMMENT '所属门店',
  name        VARCHAR(64) NOT NULL COMMENT '设备名称',
  type        VARCHAR(16) NOT NULL COMMENT 'POS 收银主机 / QR 收款码 / PAD 点单平板 / PRINTER 小票打印机',
  code        VARCHAR(32) NOT NULL COMMENT '设备编号，如 POS-GM-001',
  online      TINYINT     NOT NULL DEFAULT 1 COMMENT '1在线 0离线（心跳维护）',
  last_active DATETIME(3) DEFAULT NULL COMMENT '最近活跃时间',
  created_at  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_device_code (code),
  KEY idx_device_store (store_id, type),
  CONSTRAINT ck_device_type CHECK (type IN ('POS', 'QR', 'PAD', 'PRINTER')),
  CONSTRAINT ck_device_online CHECK (online IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='终端设备';

-- ------------------------------------------------------------
-- 10. 操作审计（可选但建议：退款、停用店员、确认交班、切换售罄等敏感操作留痕）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS audit_log (
  id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  store_id    VARCHAR(32) NOT NULL COMMENT '所属门店',
  staff_id    VARCHAR(32) NOT NULL COMMENT '操作人 store_staff.id',
  staff_role  VARCHAR(16) NOT NULL COMMENT '操作时身份 manager / clerk',
  action      VARCHAR(48) NOT NULL COMMENT 'REFUND / SOLD_OUT_TOGGLE / SHIFT_CLOSE / STAFF_CREATE / STAFF_DISABLE / STAFF_SET_ON_DUTY / MEMBER_LEVEL_EDIT / MEMBER_DELETE',
  target_type VARCHAR(24) DEFAULT NULL COMMENT '目标类型：order / member / staff / shift / product',
  target_id   VARCHAR(64) DEFAULT NULL COMMENT '目标ID',
  detail      JSON        DEFAULT NULL COMMENT '变更详情快照',
  created_at  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_audit_store_time (store_id, created_at),
  KEY idx_audit_staff (staff_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='门店操作审计日志';

-- ------------------------------------------------------------
-- 11. 登录日志（每次登录成功/失败都记一条；注册即店长开通店员账号，见 store_staff）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS login_log (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  store_id    VARCHAR(32)  DEFAULT NULL COMMENT '门店ID，账号不存在时为空',
  staff_id    VARCHAR(32)  DEFAULT NULL COMMENT '员工ID，账号不存在/密码错误时为空',
  account     VARCHAR(64)  NOT NULL COMMENT '登录输入的账号（手机号）',
  result      TINYINT      NOT NULL COMMENT '1成功 0失败',
  fail_reason VARCHAR(64)  DEFAULT NULL COMMENT '失败原因：ACCOUNT_NOT_FOUND / WRONG_PASSWORD / ACCOUNT_DISABLED',
  ip          VARCHAR(64)  DEFAULT NULL COMMENT '登录IP',
  user_agent  VARCHAR(255) DEFAULT NULL COMMENT '客户端UA',
  created_at  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_login_account_time (account, created_at),
  KEY idx_login_staff_time (staff_id, created_at),
  CONSTRAINT ck_login_result CHECK (result IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='登录日志';
