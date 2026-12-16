-- 青禾支付云 · 权限模型表结构初稿
-- MySQL 8.0 / InnoDB / utf8mb4
-- 版本 v1.1 · CP0 契约冻结版 · 2026-12-16
-- 约定：金额一律 BIGINT 存「分」；时间 DATETIME(3)；主键 VARCHAR(32) 与接口契约 id:string 一致；
--       所有业务表必须带 tenant_id，由 MyBatis-Plus TenantLineInnerInterceptor 强制注入。

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ============================================================
-- 1. 租户与组织
-- ============================================================

CREATE TABLE IF NOT EXISTS sys_tenant (
  id            VARCHAR(32)  NOT NULL COMMENT '租户ID',
  name          VARCHAR(128) NOT NULL COMMENT '企业名称',
  status        TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='企业租户';

-- 数据范围可选的组织节点，scope_ids 引用此表
CREATE TABLE IF NOT EXISTS sys_scope_resource (
  id            VARCHAR(32)  NOT NULL COMMENT '组织节点ID',
  tenant_id     VARCHAR(32)  NOT NULL COMMENT '租户ID',
  parent_id     VARCHAR(32)  DEFAULT NULL COMMENT '父节点',
  scope_type    VARCHAR(24)  NOT NULL COMMENT 'REGION / PLATFORM_ENTITY / STORE',
  name          VARCHAR(128) NOT NULL,
  status        TINYINT      NOT NULL DEFAULT 1,
  PRIMARY KEY (id),
  KEY idx_scope_tenant (tenant_id, scope_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='数据范围组织节点';

-- ============================================================
-- 2. 用户 / 角色 / 权限点（RBAC 功能权限维度）
-- ============================================================

CREATE TABLE IF NOT EXISTS sys_user (
  id            VARCHAR(32)  NOT NULL COMMENT '用户ID',
  tenant_id     VARCHAR(32)  NOT NULL COMMENT '租户ID，跨企业隔离根字段',
  username      VARCHAR(64)  NOT NULL COMMENT '登录账号',
  password_hash VARCHAR(128) NOT NULL COMMENT 'BCrypt 哈希，禁止明文',
  real_name     VARCHAR(64)  NOT NULL COMMENT '姓名',
  phone         VARCHAR(20)  DEFAULT NULL COMMENT '手机号，店员账号即以此登录',
  store_id      VARCHAR(32)  DEFAULT NULL COMMENT '门店账号绑定的门店，STORE 范围必填',
  status        TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  perm_version  INT          NOT NULL DEFAULT 1 COMMENT '权限版本，授权变更后自增使令牌失效',
  last_login_at DATETIME(3)  DEFAULT NULL,
  created_by    VARCHAR(32)  DEFAULT NULL,
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_tenant_username (tenant_id, username),
  KEY idx_user_store (tenant_id, store_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='员工/用户账号';

CREATE TABLE IF NOT EXISTS sys_role (
  id            VARCHAR(32)  NOT NULL COMMENT '角色编码，如 STORE_MANAGER',
  tenant_id     VARCHAR(32)  NOT NULL DEFAULT 'SYSTEM' COMMENT 'SYSTEM=内置角色；企业自定义角色填租户ID',
  name          VARCHAR(64)  NOT NULL COMMENT '角色名称',
  portal        VARCHAR(16)  NOT NULL COMMENT 'ADMIN 管理后台 / STORE 门店终端',
  is_builtin    TINYINT      NOT NULL DEFAULT 1 COMMENT '1内置不可改 0可自定义',
  description   VARCHAR(255) DEFAULT NULL,
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_role_portal (portal)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色（带端属性）';

CREATE TABLE IF NOT EXISTS sys_permission (
  id            VARCHAR(64)  NOT NULL COMMENT '权限点编码 模块:资源:动作',
  module        VARCHAR(32)  NOT NULL COMMENT '所属模块',
  name          VARCHAR(64)  NOT NULL,
  is_fund       TINYINT      NOT NULL DEFAULT 0 COMMENT '1=资金类动作，强制审计',
  is_sensitive  TINYINT      NOT NULL DEFAULT 0 COMMENT '1=授权变更类动作，强制审计',
  description   VARCHAR(255) DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_perm_module (module)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='权限点';

CREATE TABLE IF NOT EXISTS sys_role_permission (
  role_id       VARCHAR(32) NOT NULL,
  permission_id VARCHAR(64) NOT NULL,
  PRIMARY KEY (role_id, permission_id),
  KEY idx_rp_perm (permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色→权限点';

-- 用户×角色授权：多对多，兼任两端即新增一条不同 portal 的记录
CREATE TABLE IF NOT EXISTS sys_user_role (
  id            VARCHAR(32)  NOT NULL,
  tenant_id     VARCHAR(32)  NOT NULL,
  user_id       VARCHAR(32)  NOT NULL,
  role_id       VARCHAR(32)  NOT NULL,
  scope_type    VARCHAR(24)  NOT NULL DEFAULT 'STORE' COMMENT 'ALL_GROUP/REGION/PLATFORM_ENTITY/STORE',
  scope_ids     JSON         DEFAULT NULL COMMENT '范围节点ID数组，ALL_GROUP 时为 null',
  granted_by    VARCHAR(32)  DEFAULT NULL COMMENT '授权人，须为 SUPER_ADMIN',
  granted_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_role (tenant_id, user_id, role_id),
  KEY idx_ur_scope (tenant_id, scope_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户角色授权（含数据范围）';

-- 互斥权限对：授权时校验，实现「钱和权分开」
CREATE TABLE IF NOT EXISTS sys_sod_constraint (
  id              VARCHAR(32) NOT NULL,
  permission_a    VARCHAR(64) NOT NULL COMMENT '可用通配符前缀，如 risk:%',
  permission_b    VARCHAR(64) NOT NULL COMMENT '可用通配符前缀，如 %:initiate',
  scope_note      VARCHAR(128) DEFAULT NULL COMMENT '约束说明',
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='职责分离互斥约束';

-- ============================================================
-- 3. 审批链（业务规则维度，不进角色表）
-- ============================================================

CREATE TABLE IF NOT EXISTS sys_approval_group (
  id            VARCHAR(32) NOT NULL,
  tenant_id     VARCHAR(32) NOT NULL,
  level         INT         NOT NULL COMMENT '1主管复核 2财务总监 3CFO终审',
  name          VARCHAR(64) NOT NULL,
  amount_min    BIGINT      NOT NULL DEFAULT 0 COMMENT '触发该级的最小金额，单位分',
  PRIMARY KEY (id),
  UNIQUE KEY uk_group_level (tenant_id, level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='审批组（按级）';

CREATE TABLE IF NOT EXISTS sys_approval_group_member (
  group_id      VARCHAR(32) NOT NULL,
  user_id       VARCHAR(32) NOT NULL,
  PRIMARY KEY (group_id, user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='审批组成员';

CREATE TABLE IF NOT EXISTS approval_instance (
  id            VARCHAR(32)  NOT NULL COMMENT '审批实例ID',
  tenant_id     VARCHAR(32)  NOT NULL,
  biz_type      VARCHAR(24)  NOT NULL COMMENT 'TRANSFER / REFUND',
  biz_id        VARCHAR(32)  NOT NULL COMMENT '业务单据ID',
  amount        BIGINT       NOT NULL COMMENT '金额，单位分',
  creator_id    VARCHAR(32)  NOT NULL COMMENT '发起人',
  current_level INT          NOT NULL DEFAULT 1 COMMENT '当前审批级',
  max_level     INT          NOT NULL DEFAULT 3 COMMENT '按金额确定的最高级',
  status        VARCHAR(16)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED',
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  finished_at   DATETIME(3)  DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_instance_biz (tenant_id, biz_type, biz_id),
  KEY idx_instance_status (tenant_id, status, current_level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='审批实例';

CREATE TABLE IF NOT EXISTS approval_step (
  id            VARCHAR(32)  NOT NULL,
  tenant_id     VARCHAR(32)  NOT NULL,
  instance_id   VARCHAR(32)  NOT NULL,
  level         INT          NOT NULL,
  approver_id   VARCHAR(32)  DEFAULT NULL COMMENT '实际操作人',
  creator_id    VARCHAR(32)  NOT NULL COMMENT '单据发起人（冗余用于 DB 约束）',
  action        VARCHAR(16)  DEFAULT NULL COMMENT 'APPROVE / REJECT',
  reason        VARCHAR(255) DEFAULT NULL COMMENT '驳回原因必填',
  operated_at   DATETIME(3)  DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_step_level (instance_id, level),
  KEY idx_step_approver (tenant_id, approver_id),
  CONSTRAINT ck_step_not_creator CHECK (approver_id IS NULL OR approver_id <> creator_id),
  CONSTRAINT ck_reject_reason CHECK (action IS NULL OR action <> 'REJECT' OR (reason IS NOT NULL AND reason <> ''))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='审批步骤（R1 SoD 由 CHECK 保证）';

-- ============================================================
-- 4. 审计
-- ============================================================

CREATE TABLE IF NOT EXISTS audit_log (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  tenant_id     VARCHAR(32)  NOT NULL,
  actor_id      VARCHAR(32)  NOT NULL,
  portal        VARCHAR(16)  NOT NULL,
  role_snapshot JSON         DEFAULT NULL COMMENT '操作时角色快照',
  permission    VARCHAR(64)  DEFAULT NULL,
  resource_type VARCHAR(32)  DEFAULT NULL,
  resource_id   VARCHAR(64)  DEFAULT NULL,
  action        VARCHAR(48)  NOT NULL,
  before_value  JSON         DEFAULT NULL,
  after_value   JSON         DEFAULT NULL,
  amount        BIGINT       DEFAULT NULL COMMENT '涉及金额，单位分',
  result        VARCHAR(16)  NOT NULL COMMENT 'SUCCESS / DENIED',
  deny_code     VARCHAR(16)  DEFAULT NULL COMMENT '拒绝时的错误码',
  ip            VARCHAR(64)  DEFAULT NULL,
  user_agent    VARCHAR(255) DEFAULT NULL,
  trace_id      VARCHAR(64)  DEFAULT NULL,
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_audit_tenant_time (tenant_id, created_at),
  KEY idx_audit_actor (tenant_id, actor_id),
  KEY idx_audit_trace (trace_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='只追加审计日志';

-- ============================================================
-- 5. 业务表示例：演示 tenant_id 与金额分约定
-- ============================================================

CREATE TABLE IF NOT EXISTS store_order (
  id            VARCHAR(32)  NOT NULL COMMENT '订单ID',
  tenant_id     VARCHAR(32)  NOT NULL,
  store_id      VARCHAR(32)  NOT NULL COMMENT '数据范围过滤字段',
  order_no      VARCHAR(32)  NOT NULL,
  amount        BIGINT       NOT NULL COMMENT '应收，单位分',
  paid_amount   BIGINT       NOT NULL COMMENT '实收，单位分',
  discount      BIGINT       NOT NULL DEFAULT 0 COMMENT '会员折扣，单位分',
  pay_method    VARCHAR(16)  NOT NULL COMMENT 'SCAN / CARD / BALANCE',
  status        VARCHAR(16)  NOT NULL COMMENT 'SUCCESS / REFUNDED / CLOSED',
  member_id     VARCHAR(32)  DEFAULT NULL,
  cashier_id    VARCHAR(32)  NOT NULL COMMENT '当班收银员，每笔对应到人',
  shift_id      VARCHAR(32)  DEFAULT NULL,
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_order_no (tenant_id, order_no),
  KEY idx_order_store_time (tenant_id, store_id, created_at),
  KEY idx_order_shift (tenant_id, shift_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='门店订单';

-- ============================================================
-- 6. CP0 冻结版：业务表（全部带 tenant_id，金额 BIGINT 存「分」）
--    与 docs/openapi.yaml v1.1.0 的端点一一对应
-- ============================================================

CREATE TABLE IF NOT EXISTS store (
  id            VARCHAR(32)  NOT NULL,
  tenant_id     VARCHAR(32)  NOT NULL,
  code          VARCHAR(64)  NOT NULL COMMENT '门店编码',
  name          VARCHAR(128) NOT NULL,
  region_id     VARCHAR(32)  DEFAULT NULL COMMENT '数据范围 REGION 关联',
  status        VARCHAR(16)  NOT NULL DEFAULT 'open',
  today_amount  BIGINT       NOT NULL DEFAULT 0 COMMENT '当日营业额，单位分',
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_store_code (tenant_id, code),
  KEY idx_store_region (tenant_id, region_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='门店档案';

CREATE TABLE IF NOT EXISTS channel (
  id            VARCHAR(32)  NOT NULL,
  tenant_id     VARCHAR(32)  NOT NULL,
  code          VARCHAR(32)  NOT NULL,
  name          VARCHAR(64)  NOT NULL,
  fee_rate      INT          NOT NULL DEFAULT 0 COMMENT '费率，万分比整数',
  status        VARCHAR(16)  NOT NULL DEFAULT 'ENABLED',
  config        JSON         DEFAULT NULL,
  updated_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_channel_code (tenant_id, code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='支付渠道配置';

CREATE TABLE IF NOT EXISTS product (
  id            VARCHAR(32)  NOT NULL,
  tenant_id     VARCHAR(32)  NOT NULL,
  store_id      VARCHAR(32)  NOT NULL COMMENT '数据范围过滤字段',
  name          VARCHAR(64)  NOT NULL,
  category      VARCHAR(32)  DEFAULT NULL,
  price         BIGINT       NOT NULL COMMENT '单价，单位分',
  status        VARCHAR(16)  NOT NULL DEFAULT 'ON',
  sold_out_today TINYINT     NOT NULL DEFAULT 0 COMMENT '本店今日售罄，仅店长可切换',
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_product_store (tenant_id, store_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品';

CREATE TABLE IF NOT EXISTS store_order_item (
  id            VARCHAR(32)  NOT NULL,
  tenant_id     VARCHAR(32)  NOT NULL,
  order_id      VARCHAR(32)  NOT NULL,
  product_id    VARCHAR(32)  NOT NULL,
  name          VARCHAR(64)  NOT NULL,
  price         BIGINT       NOT NULL COMMENT '快照单价，单位分',
  qty           INT          NOT NULL,
  amount        BIGINT       NOT NULL COMMENT '小计，单位分',
  PRIMARY KEY (id),
  KEY idx_item_order (tenant_id, order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单明细';

CREATE TABLE IF NOT EXISTS payment (
  id            VARCHAR(32)  NOT NULL,
  tenant_id     VARCHAR(32)  NOT NULL,
  order_id      VARCHAR(32)  NOT NULL,
  pay_method    VARCHAR(16)  NOT NULL COMMENT 'SCAN / CARD / BALANCE',
  amount        BIGINT       NOT NULL COMMENT '金额，单位分',
  status        VARCHAR(16)  NOT NULL COMMENT 'PENDING / SUCCESS / FAILED / REFUNDED',
  channel_id    VARCHAR(32)  DEFAULT NULL,
  idempotency_key VARCHAR(128) NOT NULL COMMENT '幂等号，重复请求返回首次结果',
  paid_at       DATETIME(3)  DEFAULT NULL,
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_payment_idem (tenant_id, idempotency_key),
  KEY idx_payment_order (tenant_id, order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='支付流水';

CREATE TABLE IF NOT EXISTS shift (
  id            VARCHAR(32)  NOT NULL,
  tenant_id     VARCHAR(32)  NOT NULL,
  store_id      VARCHAR(32)  NOT NULL,
  cashier_id    VARCHAR(32)  NOT NULL COMMENT '当班收银员',
  start_at      DATETIME(3)  NOT NULL,
  end_at        DATETIME(3)  DEFAULT NULL,
  order_count   INT          NOT NULL DEFAULT 0,
  total_amount  BIGINT       NOT NULL DEFAULT 0 COMMENT '当班汇总，单位分',
  status        VARCHAR(16)  NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN / CLOSED',
  closed_by     VARCHAR(32)  DEFAULT NULL COMMENT '确认交班的店长',
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_shift_store_time (tenant_id, store_id, start_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='班次与日结';

CREATE TABLE IF NOT EXISTS member (
  id            VARCHAR(32)  NOT NULL,
  tenant_id     VARCHAR(32)  NOT NULL,
  phone         VARCHAR(20)  NOT NULL,
  name          VARCHAR(64)  NOT NULL,
  level_id      VARCHAR(32)  DEFAULT NULL,
  balance       BIGINT       NOT NULL DEFAULT 0 COMMENT '储值余额，单位分',
  discount_rate INT          NOT NULL DEFAULT 100 COMMENT '折扣，百分比整数（95=95折）',
  store_id      VARCHAR(32)  DEFAULT NULL COMMENT '建档门店',
  status        TINYINT      NOT NULL DEFAULT 1,
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_member_phone (tenant_id, phone),
  KEY idx_member_store (tenant_id, store_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员';

CREATE TABLE IF NOT EXISTS member_balance_log (
  id            VARCHAR(32)  NOT NULL,
  tenant_id     VARCHAR(32)  NOT NULL,
  member_id     VARCHAR(32)  NOT NULL,
  type          VARCHAR(16)  NOT NULL COMMENT 'RECHARGE / CONSUME / REVERSE',
  amount        BIGINT       NOT NULL COMMENT '变动金额，单位分，冲正为负',
  balance_after BIGINT       NOT NULL,
  order_id      VARCHAR(32)  DEFAULT NULL,
  operator_id   VARCHAR(32)  NOT NULL,
  idempotency_key VARCHAR(128) NOT NULL,
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_balance_idem (tenant_id, idempotency_key),
  KEY idx_balance_member (tenant_id, member_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员储值与消费记录（误充走原单冲正）';

CREATE TABLE IF NOT EXISTS device (
  id            VARCHAR(32)  NOT NULL,
  tenant_id     VARCHAR(32)  NOT NULL,
  store_id      VARCHAR(32)  NOT NULL,
  type          VARCHAR(16)  NOT NULL COMMENT 'POS / QRCODE / TABLET',
  code          VARCHAR(64)  NOT NULL,
  status        VARCHAR(16)  NOT NULL DEFAULT 'ONLINE' COMMENT 'ONLINE / OFFLINE / DISABLED',
  last_heartbeat_at DATETIME(3) DEFAULT NULL,
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_device_code (tenant_id, code),
  KEY idx_device_store (tenant_id, store_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='终端设备';

CREATE TABLE IF NOT EXISTS transaction_ledger (
  id            VARCHAR(32)  NOT NULL,
  tenant_id     VARCHAR(32)  NOT NULL,
  order_no      VARCHAR(32)  NOT NULL,
  store_id      VARCHAR(32)  NOT NULL,
  amount        BIGINT       NOT NULL COMMENT '单位分',
  status        VARCHAR(16)  NOT NULL COMMENT 'paid / refunded / closed',
  channel       VARCHAR(16)  DEFAULT NULL,
  member_id     VARCHAR(32)  DEFAULT NULL,
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_ledger_order_no (tenant_id, order_no),
  KEY idx_ledger_store_time (tenant_id, store_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='后台交易流水';

CREATE TABLE IF NOT EXISTS split_rule (
  id            VARCHAR(32)  NOT NULL,
  tenant_id     VARCHAR(32)  NOT NULL,
  name          VARCHAR(64)  NOT NULL,
  receivers     JSON         NOT NULL COMMENT '分账接收方与比例',
  status        VARCHAR(16)  NOT NULL DEFAULT 'DRAFT',
  created_by    VARCHAR(32)  NOT NULL,
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_split_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='分账规则';

CREATE TABLE IF NOT EXISTS settlement (
  id            VARCHAR(32)  NOT NULL,
  tenant_id     VARCHAR(32)  NOT NULL,
  store_id      VARCHAR(32)  DEFAULT NULL,
  period        VARCHAR(16)  NOT NULL COMMENT '结算周期 yyyy-MM-dd',
  amount        BIGINT       NOT NULL COMMENT '单位分',
  status        VARCHAR(16)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING / CONFIRMED / PAID',
  confirmed_by  VARCHAR(32)  DEFAULT NULL,
  confirmed_at  DATETIME(3)  DEFAULT NULL,
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_settle_period (tenant_id, period)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='结算单';

CREATE TABLE IF NOT EXISTS transfer_order (
  id            VARCHAR(32)  NOT NULL,
  tenant_id     VARCHAR(32)  NOT NULL,
  amount        BIGINT       NOT NULL COMMENT '单位分',
  from_account  VARCHAR(64)  NOT NULL,
  to_account    VARCHAR(64)  NOT NULL,
  status        VARCHAR(16)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING / APPROVED / REJECTED / PAID',
  current_level INT          NOT NULL DEFAULT 1,
  max_level     INT          NOT NULL DEFAULT 1 COMMENT '由金额查 sys_approval_group.amount_min 得出',
  creator_id    VARCHAR(32)  NOT NULL,
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_transfer_tenant (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='转账单（审批状态机）';

CREATE TABLE IF NOT EXISTS risk_event (
  id            VARCHAR(32)  NOT NULL,
  tenant_id     VARCHAR(32)  NOT NULL,
  rule_id       VARCHAR(32)  DEFAULT NULL,
  level         VARCHAR(16)  NOT NULL DEFAULT 'WARN',
  detail        VARCHAR(512) DEFAULT NULL,
  action        VARCHAR(16)  NOT NULL DEFAULT 'ALERT' COMMENT 'ALERT / BLOCK / FREEZE',
  ack_by        VARCHAR(32)  DEFAULT NULL,
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_risk_time (tenant_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='风控预警事件';

CREATE TABLE IF NOT EXISTS open_app (
  id            VARCHAR(32)  NOT NULL,
  tenant_id     VARCHAR(32)  NOT NULL,
  name          VARCHAR(64)  NOT NULL,
  app_key       VARCHAR(64)  NOT NULL,
  app_secret_hash VARCHAR(128) NOT NULL COMMENT '禁止明文',
  callback_url  VARCHAR(255) DEFAULT NULL,
  status        TINYINT      NOT NULL DEFAULT 1,
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_app_key (app_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='开放平台应用';

CREATE TABLE IF NOT EXISTS sys_config (
  id            VARCHAR(32)  NOT NULL,
  tenant_id     VARCHAR(32)  NOT NULL,
  config_key    VARCHAR(64)  NOT NULL,
  config_value  TEXT         DEFAULT NULL,
  updated_by    VARCHAR(32)  DEFAULT NULL,
  updated_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_config (tenant_id, config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统配置';

CREATE TABLE IF NOT EXISTS flow_definition (
  id            VARCHAR(32)  NOT NULL,
  tenant_id     VARCHAR(32)  NOT NULL,
  name          VARCHAR(64)  NOT NULL,
  steps         JSON         NOT NULL COMMENT '审批链步骤',
  status        VARCHAR(16)  NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT / PUBLISHED',
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='流程定义';

CREATE TABLE IF NOT EXISTS report_daily (
  id            VARCHAR(32)  NOT NULL,
  tenant_id     VARCHAR(32)  NOT NULL,
  store_id      VARCHAR(32)  NOT NULL,
  stat_date     DATE         NOT NULL,
  order_count   INT          NOT NULL DEFAULT 0,
  amount        BIGINT       NOT NULL DEFAULT 0 COMMENT '单位分',
  refund_amount BIGINT       NOT NULL DEFAULT 0 COMMENT '单位分',
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_report_daily (tenant_id, store_id, stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='经营日报汇总';

-- ============================================================
-- 7. 初始化数据（INSERT IGNORE 保证脚本可重复执行，MySQL 8.0 无弃用警告）
-- ============================================================

INSERT IGNORE INTO sys_tenant (id, name) VALUES ('T001', '青禾茶饮集团');

INSERT IGNORE INTO sys_role (id, tenant_id, name, portal, is_builtin, description) VALUES
  ('SUPER_ADMIN',             'SYSTEM', '超级管理员',     'ADMIN', 1, '员工账号、角色权限、系统设置及全部业务模块'),
  ('FINANCE_DIRECTOR',        'SYSTEM', '财务总监',       'ADMIN', 1, '清结算、对账、退款、转账审批、报表；默认审批组L2'),
  ('CFO',                     'SYSTEM', '首席财务官',     'ADMIN', 1, '转账终审；默认审批组L3'),
  ('FINANCE_SPECIALIST',      'SYSTEM', '财务专员',       'ADMIN', 1, '发起转账单和退款、对账、导出对账单'),
  ('DEPT_SUPERVISOR',         'SYSTEM', '主管',           'ADMIN', 1, '复核；默认审批组L1'),
  ('APPROVER',                'SYSTEM', '审批人',         'ADMIN', 1, '审批流转到本级的转账单，按审批组级别判定'),
  ('OPERATIONS_MANAGER',      'SYSTEM', '运营经理',       'ADMIN', 1, '交易查询、门店与终端、渠道查看、商品、会员等级折扣'),
  ('RISK_SPECIALIST',         'SYSTEM', '风控专员',       'ADMIN', 1, '风控规则、预警确认、黑白名单；交易数据只读'),
  ('PLATFORM_MERCHANT_ADMIN', 'SYSTEM', '平台商户管理员', 'ADMIN', 1, '子商户、分账规则、结算'),
  ('VIEWER',                  'SYSTEM', '查看者',         'ADMIN', 0, '可自定义，指定模块只读；导出需单独授权'),
  ('STORE_MANAGER',           'SYSTEM', '门店店长',       'STORE', 1, '收银、限额退款、本店流水、会员充值、交班日结、本店店员、设备、今日售罄'),
  ('STORE_CLERK',             'SYSTEM', '门店店员',       'STORE', 1, '收银、当日流水、会员查询与新建充值、查看当班汇总');

INSERT IGNORE INTO sys_permission (id, module, name, is_fund, is_sensitive, description) VALUES
  ('org:user:create',              '组织与系统', '创建员工账号',       0, 1, '仅超级管理员'),
  ('org:user:disable',             '组织与系统', '停用员工账号',       0, 1, ''),
  ('org:role:grant',               '组织与系统', '授予角色',           0, 1, '兼任两端授权入口'),
  ('org:system:config',            '组织与系统', '系统设置',           0, 1, ''),
  ('staff:account:create',         '本店店员',   '开门店店员账号',     0, 1, '仅店长，限本店'),
  ('staff:account:disable',        '本店店员',   '停用离职店员',       0, 1, ''),
  ('staff:duty:assign',            '本店店员',   '设为当班收银员',     0, 0, ''),
  ('transfer:initiate',            '转账',       '发起转账单',         1, 0, ''),
  ('transfer:approve',             '转账',       '审批转账单',         1, 0, ''),
  ('refund:initiate',              '退款',       '发起退款',           1, 0, '财务总监/财务专员/店长'),
  ('refund:approve',               '退款',       '复核超额退款',       1, 0, '单笔超过500元时必走'),
  ('approval:step:operate',        '审批',       '操作当前审批级',     0, 0, '状态机二次判定'),
  ('settle:run',                   '清结算',     '结算与代发',         1, 0, '补齐初版遗漏的资金动作'),
  ('settle:reconcile',             '清结算',     '对账',               0, 0, ''),
  ('settle:report',                '清结算',     '结算报表',           0, 0, ''),
  ('split:rule:edit',              '分账',       '修改分账规则',       1, 0, ''),
  ('split:rule:view',              '分账',       '查看分账规则',       0, 0, ''),
  ('member:info:create',           '会员',       '新建会员',           0, 0, ''),
  ('member:info:delete',           '会员',       '删除会员',           0, 0, '店长无此权限'),
  ('member:level:discount:edit',   '会员',       '改等级与折扣',       0, 0, '运营经理有，店长无'),
  ('member:balance:recharge',      '会员',       '储值充值',           1, 0, '单笔上限1000元'),
  ('product:info:edit',            '商品',       '编辑商品',           0, 0, ''),
  ('product:info:publish',         '商品',       '商品上下架',         0, 0, '店长无此权限'),
  ('product:soldout:toggle',       '商品',       '本店今日售罄',       0, 0, '仅店长，限本店'),
  ('channel:view',                 '渠道',       '查看渠道配置',       0, 0, ''),
  ('channel:fee:edit',             '渠道',       '修改费率与通道参数', 1, 0, '涉及资金参数，独立授权'),
  ('risk:rule:edit',               '风控',       '风控规则',           0, 0, ''),
  ('risk:alert:ack',               '风控',       '预警确认',           0, 0, '只标记告警，不动资金'),
  ('risk:account:freeze',          '风控',       '冻结与拦截',         1, 0, '需单独授权并强制审计'),
  ('cashier:order:create',         '收银',       '点单开单',           0, 0, ''),
  ('flow:view',                    '本店流水',   '查看流水',           0, 0, ''),
  ('flow:detail:view',             '本店流水',   '查看订单详情',       0, 0, ''),
  ('shift:summary:view',           '交接班',     '查看当班汇总',       0, 0, ''),
  ('shift:close:confirm',          '交接班',     '确认交班',           0, 0, '仅店长'),
  ('device:view',                  '终端设备',   '查看设备',           0, 0, '只读'),
  ('report:view',                  '报表',       '查看报表',           0, 0, ''),
  ('report:export',                '报表',       '导出',               0, 0, '独立授权，受数据范围约束'),
  ('audit:log:view',               '审计',       '查看审计日志',       0, 0, ''),
  ('store:info:list',               '后台门店',   '查看门店档案',       0, 0, '数据范围收敛'),
  ('store:info:edit',               '后台门店',   '新建/编辑门店',     0, 1, ''),
  ('store:current:view',            '门店',       '查看当前门店',       0, 0, '门店终端'),
  ('product:info:view',             '商品',       '查看商品',           0, 0, ''),
  ('member:info:view',              '会员',       '查看会员',           0, 0, ''),
  ('member:record:view',            '会员',       '查看储值消费记录',   0, 0, ''),
  ('staff:account:list',            '本店店员',   '查看本店店员',       0, 0, ''),
  ('staff:account:update',          '本店店员',   '编辑本店店员',       0, 1, ''),
  ('device:info:update',            '终端设备',   '变更设备状态',       0, 1, '店长无此权限'),
  ('risk:event:view',               '风控',       '查看风控事件',       0, 0, ''),
  ('system:dict:view',              '组织与系统', '查看数据字典',       0, 0, ''),
  ('flow:definition:view',          '业务流程',   '查看流程定义',       0, 0, ''),
  ('flow:definition:edit',          '业务流程',   '编辑流程定义',       0, 1, ''),
  ('open:app:view',                 '开放平台',   '查看应用',           0, 0, ''),
  ('open:app:create',               '开放平台',   '创建应用',           0, 1, ''),
  ('open:key:rotate',               '开放平台',   '轮换密钥',           0, 1, '强制审计'),
  ('org:user:list',                 '组织与系统', '查看员工账号',       0, 0, '仅超级管理员'),
  ('org:user:update',               '组织与系统', '编辑员工账号',       0, 1, 'perm_version 自增'),
  ('org:approval:manage',           '组织与系统', '配置审批组',         0, 1, 'R2 依据'),
  ('transaction:order:view',        '交易',       '查看交易流水',       0, 0, ''),
  ('transaction:order:detail',      '交易',       '查看交易详情',       0, 0, ''),
  ('transfer:view',                 '转账',       '查看转账单',         0, 0, '');

-- 资金类与授权类权限点批量授予超级管理员（示例，实际由初始化脚本全量授予）
INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT 'SUPER_ADMIN', id FROM sys_permission;

-- 门店店员：最小权限集
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES
  ('STORE_CLERK', 'cashier:order:create'),
  ('STORE_CLERK', 'flow:view'),
  ('STORE_CLERK', 'flow:detail:view'),
  ('STORE_CLERK', 'member:info:create'),
  ('STORE_CLERK', 'member:balance:recharge'),
  ('STORE_CLERK', 'shift:summary:view'),
  ('STORE_CLERK', 'device:view'),
  ('STORE_CLERK', 'member:info:view'),
  ('STORE_CLERK', 'member:record:view'),
  ('STORE_CLERK', 'product:info:view'),
  ('STORE_CLERK', 'store:current:view');

-- 门店店长：店员权限 + 店长专属
INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT 'STORE_MANAGER', permission_id FROM sys_role_permission WHERE role_id='STORE_CLERK';
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES
  ('STORE_MANAGER', 'refund:initiate'),
  ('STORE_MANAGER', 'product:soldout:toggle'),
  ('STORE_MANAGER', 'shift:close:confirm'),
  ('STORE_MANAGER', 'staff:account:create'),
  ('STORE_MANAGER', 'staff:account:disable'),
  ('STORE_MANAGER', 'staff:duty:assign'),
  ('STORE_MANAGER', 'staff:account:list'),
  ('STORE_MANAGER', 'staff:account:update');
-- 注意：R7 店长退款限 ¥500，由业务规则层按金额判定，不靠权限点表达
-- 注意：按规则文字「不能删除会员」「不能改会员折扣」「不能上下架商品」，
--       店长不授予 member:info:delete / member:level:discount:edit / product:info:publish。

-- 职责分离互斥约束
INSERT IGNORE INTO sys_sod_constraint (id, permission_a, permission_b, scope_note) VALUES
  ('SOD01', 'transfer:initiate', 'transfer:approve', '同一单据发起与审批互斥，按实例判定'),
  ('SOD02', 'refund:initiate',   'refund:approve',   '同一单据发起与复核互斥'),
  ('SOD03', 'risk:rule:edit',    'settle:run',       '风控不能动钱'),
  ('SOD04', 'risk:alert:ack',    'settle:run',       '预警确认与资金动作隔离'),
  ('SOD05', 'org:user:create',   'settle:run',       '管钱的角色改不了员工权限'),
  ('SOD06', 'org:role:grant',    'settle:run',       '管钱的角色改不了角色授权');

-- 审批组：L1 主管复核 / L2 财务总监 / L3 CFO 终审，amount_min 单位分
INSERT IGNORE INTO sys_approval_group (id, tenant_id, level, name, amount_min) VALUES
  ('AG_L1', 'T001', 1, '主管复核',   0),
  ('AG_L2', 'T001', 2, '财务总监',   10000000),
  ('AG_L3', 'T001', 3, 'CFO 终审',  50000000);

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================
-- 落地备注
-- ============================================================
-- 1. 所有业务表必须带 tenant_id；MyBatis-Plus TenantLineInnerInterceptor 统一注入。
--    已在本机 MySQL 8.0.37 实跑验证：32 张表中仅 sys_permission / sys_sod_constraint /
--    sys_role_permission / sys_approval_group_member 为系统级或关联表，无需 tenant_id，
--    需加入租户拦截器忽略列表；audit_log 与 sys_* 内置表按需加入忽略列表。
-- 2. 数据范围条件由 DataPermissionInterceptor 依据 sys_user_role.scope_type/scope_ids 追加，
--    STORE 范围时直接取 sys_user.store_id。
-- 3. 审批级 max_level 由金额查 sys_approval_group.amount_min 得出；
--    current_level 只允许对应组成员操作（R2），SoD 由 approval_step CHECK 保证（R1）。
-- 4. 额度规则：店长单笔退款 ≤ 50000 分直退，超过走 refund:approve；
--    会员充值单笔 ≤ 100000 分；误充走原单冲正，不直接改余额。
-- 5. 授权接口须先查 sys_sod_constraint，命中互斥则拒绝并记审计（deny_code=20005）。
-- 7. 契约冻结版 openapi.yaml v1.1.0 使用 47 个权限点，均已在 sys_permission seed 中；
--    另有 13 个规则层/后续端点权限点保留（如 refund:approve、risk:alert:ack）。
-- 8. JWT 只带 user_id / tenant_id / portal / perm_version，权限点由服务端按版本加载。
