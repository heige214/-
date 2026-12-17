-- ============================================================
-- 青禾支付云 · 初始化数据（RBAC 系统种子 + 门店业务演示种子）
-- 执行顺序：先 schema.sql，再本文件；均幂等（INSERT IGNORE）。
-- 门店登录账号（初始密码 123456，BCrypt）：
--   店长 王店长 13900001001 / 店员 小李 13900001002 / 店员 小赵 13900001003 / 店员 小孙 13900001004（停用）
-- ============================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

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
  ('STORE_MANAGER',           'SYSTEM', '门店店长',       'STORE', 1, '收银、限额退款、本店流水、会员充值、交班记录查看（只读）、本店店员、商品新增、设备维护、今日售罄'),
  ('STORE_CLERK',             'SYSTEM', '门店店员',       'STORE', 1, '收银、会员查询与新建充值、查看当班汇总与交班记录、当班收银员本人确认交班');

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
  ('product:info:edit',            '商品',       '编辑商品',           0, 0, '后台运营使用'),
  ('product:info:create',          '商品',       '新建商品',           0, 0, '店长可新建本店商品并上架'),
  ('product:info:publish',         '商品',       '商品上下架',         0, 0, '店长无此权限'),
  ('product:soldout:toggle',       '商品',       '本店今日售罄',       0, 0, '仅店长，限本店'),
  ('channel:view',                 '渠道',       '查看渠道配置',       0, 0, ''),
  ('channel:fee:edit',             '渠道',       '修改费率与通道参数', 1, 0, '涉及资金参数，独立授权'),
  ('risk:rule:edit',               '风控',       '风控规则',           0, 0, ''),
  ('risk:alert:ack',               '风控',       '预警确认',           0, 0, '只标记告警，不动资金'),
  ('risk:account:freeze',          '风控',       '冻结与拦截',         1, 0, '需单独授权并强制审计'),
  ('cashier:order:create',         '收银',       '点单开单',           0, 0, ''),
  ('flow:view',                    '本店流水',   '查看流水',           0, 0, '仅店长'),
  ('flow:detail:view',             '本店流水',   '查看订单详情',       0, 0, '仅店长'),
  ('shift:summary:view',           '交接班',     '查看当班汇总',       0, 0, ''),
  ('shift:close:confirm',          '交接班',     '确认交班',           0, 0, '仅当班收银员本人（店员或店长当班时）；非当班的店长只读'),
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
  ('device:info:update',            '终端设备',   '登记与维护本店设备', 0, 1, '店长可登记本店设备、切换在线/离线；店员只读'),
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
  ('transfer:view',                 '转账',       '查看转账单',         0, 0, ''),
  ('org:store:member:view', '组织与系统', '查看门店成员', 0, 0, ''),
  ('org:store:member:edit', '组织与系统', '编辑门店成员', 0, 1, ''),
  ('system:invoice:view', '组织与系统', '查看开票设置', 0, 0, ''),
  ('system:invoice:edit', '组织与系统', '编辑开票设置', 0, 1, ''),
  ('system:notification:view', '组织与系统', '查看通知模板', 0, 0, ''),
  ('system:notification:edit', '组织与系统', '编辑通知模板', 0, 1, ''),
  ('system:compliance:view', '组织与系统', '查看合规资料', 0, 0, ''),
  ('system:compliance:edit', '组织与系统', '上传合规资料', 0, 1, ''),
  ('system:login:log:view', '组织与系统', '查看登录日志', 0, 0, ''),
  ('product:store:view', '商品', '查看商品适用门店', 0, 0, ''),
  ('product:store:edit', '商品', '编辑商品适用门店', 0, 1, ''),
  ('product:soldout:view', '商品', '查看今日售罄', 0, 0, ''),
  ('member:level:view', '会员', '查看会员等级', 0, 0, ''),
  ('channel:route:view', '渠道', '查看路由策略', 0, 0, ''),
  ('channel:route:edit', '渠道', '编辑路由策略', 0, 1, ''),
  ('channel:log:view', '渠道', '查看渠道日志', 0, 0, ''),
  ('refund:view', '退款', '查看退款单', 0, 0, ''),
  ('order:event:view', '交易', '查看订单事件', 0, 0, ''),
  ('account:view', '分账', '查看账户', 0, 0, ''),
  ('account:edit', '分账', '编辑账户', 1, 1, '资金类，强制审计'),
  ('account:ledger:view', '分账', '查看账户流水', 0, 0, ''),
  ('split:record:view', '分账', '查看分账记录', 0, 0, ''),
  ('sub:merchant:view', '分账', '查看子商户', 0, 0, ''),
  ('sub:merchant:edit', '分账', '编辑子商户', 0, 1, ''),
  ('settle:rule:view', '清结算', '查看结算规则', 0, 0, ''),
  ('settle:rule:edit', '清结算', '编辑结算规则', 0, 1, ''),
  ('settle:batch:view', '清结算', '查看结算批次', 0, 0, ''),
  ('settle:batch:run', '清结算', '生成结算批次', 1, 0, '资金类'),
  ('settle:item:view', '清结算', '查看结算明细', 0, 0, ''),
  ('reconcile:batch:view', '清结算', '查看对账批次', 0, 0, ''),
  ('reconcile:batch:create', '清结算', '发起对账', 0, 0, ''),
  ('reconcile:diff:view', '清结算', '查看对账差异', 0, 0, ''),
  ('reconcile:diff:handle', '清结算', '处理对账差异', 0, 1, ''),
  ('transfer:approval:view', '转账', '查看审批记录', 0, 0, ''),
  ('risk:list:view', '风控', '查看黑白名单', 0, 0, ''),
  ('risk:list:edit', '风控', '编辑黑白名单', 0, 1, ''),
  ('open:key:create', '开放平台', '创建密钥', 0, 1, ''),
  ('open:webhook:view', '开放平台', '查看回调地址', 0, 0, ''),
  ('open:webhook:edit', '开放平台', '编辑回调地址', 0, 1, ''),
  ('open:call:log:view', '开放平台', '查看调用日志', 0, 0, '');

-- 资金类与授权类权限点批量授予超级管理员（示例，实际由初始化脚本全量授予）
INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT 'SUPER_ADMIN', id FROM sys_permission;

-- 门店店员：最小权限集（含当班收银员确认交班；不含本店流水）
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES
  ('STORE_CLERK', 'cashier:order:create'),
  ('STORE_CLERK', 'member:info:create'),
  ('STORE_CLERK', 'member:balance:recharge'),
  ('STORE_CLERK', 'shift:summary:view'),
  ('STORE_CLERK', 'shift:close:confirm'),
  ('STORE_CLERK', 'device:view'),
  ('STORE_CLERK', 'member:info:view'),
  ('STORE_CLERK', 'member:record:view'),
  ('STORE_CLERK', 'product:info:view'),
  ('STORE_CLERK', 'product:soldout:view'),
  ('STORE_CLERK', 'store:current:view');

-- 门店店长：继承店员权限（含收银与 shift:close:confirm，店长本人当班时可收款/交班；非当班时业务层按当班收银员校验仍是只读）+ 店长专属
INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT 'STORE_MANAGER', permission_id FROM sys_role_permission WHERE role_id='STORE_CLERK';
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES
  ('STORE_MANAGER', 'flow:view'),
  ('STORE_MANAGER', 'flow:detail:view'),
  ('STORE_MANAGER', 'refund:initiate'),
  ('STORE_MANAGER', 'member:info:delete'),
  ('STORE_MANAGER', 'member:level:discount:edit'),
  ('STORE_MANAGER', 'product:info:create'),
  ('STORE_MANAGER', 'product:soldout:toggle'),
  ('STORE_MANAGER', 'staff:account:create'),
  ('STORE_MANAGER', 'staff:account:disable'),
  ('STORE_MANAGER', 'staff:duty:assign'),
  ('STORE_MANAGER', 'staff:account:list'),
  ('STORE_MANAGER', 'staff:account:update'),
  ('STORE_MANAGER', 'device:info:update');
-- 注意：R7 店长退款单笔 ≤ 500 元由业务规则层按金额判定：
--       ≤ 50000 分用 refund:initiate 直退；> 50000 分必须走 refund:approve 复核。
-- 注意：按门店终端实际页面规则，店长可删除会员、修改会员等级折扣，特授予
--       member:info:delete / member:level:discount:edit；商品上下架 product:info:publish 仍仅后台。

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

-- ============================================================
-- 8. 门店终端业务种子（T001 青禾茶饮集团 / S001 人民路店）
-- ============================================================

INSERT IGNORE INTO stores (id, tenant_id, code, name, type, region_id, address, status, sold_out_date, today_amount, created_at) VALUES
  ('S001', 'T001', 'GM001', '青禾茶饮·人民路店', 'DIRECT', NULL, '人民路 88 号', 'OPEN', NULL, 9790, DATE_SUB(NOW(3), INTERVAL 360 DAY));

-- 账号：STORE 端 username = 手机号；密码明文均为 123456
INSERT IGNORE INTO sys_user (id, tenant_id, username, password_hash, real_name, phone, store_id, status, perm_version, last_login_at, created_at) VALUES
  ('st1', 'T001', '13900001001', '$2a$10$p4EO6QFDtkI9dUojq5rgCe8lKIYvrB/dPDrtIfuhbFzpMTiVGkoHK', '王店长', '13900001001', 'S001', 1, 1, NULL, DATE_SUB(NOW(3), INTERVAL 300 DAY)),
  ('st2', 'T001', '13900001002', '$2a$10$p4EO6QFDtkI9dUojq5rgCe8lKIYvrB/dPDrtIfuhbFzpMTiVGkoHK', '小李',   '13900001002', 'S001', 1, 1, NULL, DATE_SUB(NOW(3), INTERVAL 180 DAY)),
  ('st3', 'T001', '13900001003', '$2a$10$p4EO6QFDtkI9dUojq5rgCe8lKIYvrB/dPDrtIfuhbFzpMTiVGkoHK', '小赵',   '13900001003', 'S001', 1, 1, NULL, DATE_SUB(NOW(3), INTERVAL 90 DAY)),
  ('st4', 'T001', '13900001004', '$2a$10$p4EO6QFDtkI9dUojq5rgCe8lKIYvrB/dPDrtIfuhbFzpMTiVGkoHK', '小孙',   '13900001004', 'S001', 0, 1, NULL, DATE_SUB(NOW(3), INTERVAL 220 DAY));

-- 用户角色授权（portal=STORE，scope=STORE 且 scope_ids 指向 S001）
INSERT IGNORE INTO sys_user_role (id, tenant_id, user_id, role_id, scope_type, scope_ids, granted_by, granted_at) VALUES
  ('ur1', 'T001', 'st1', 'STORE_MANAGER', 'STORE', JSON_ARRAY('S001'), 'SYSTEM', DATE_SUB(NOW(3), INTERVAL 300 DAY)),
  ('ur2', 'T001', 'st2', 'STORE_CLERK',   'STORE', JSON_ARRAY('S001'), 'SYSTEM', DATE_SUB(NOW(3), INTERVAL 180 DAY)),
  ('ur3', 'T001', 'st3', 'STORE_CLERK',   'STORE', JSON_ARRAY('S001'), 'SYSTEM', DATE_SUB(NOW(3), INTERVAL 90 DAY)),
  ('ur4', 'T001', 'st4', 'STORE_CLERK',   'STORE', JSON_ARRAY('S001'), 'SYSTEM', DATE_SUB(NOW(3), INTERVAL 220 DAY));

-- 门店成员：in_store_role 与 sys_user_role 对应；不存 on_duty（由 OPEN 班次推导）
INSERT IGNORE INTO store_members (id, tenant_id, store_id, user_id, in_store_role, created_at) VALUES
  ('sm1', 'T001', 'S001', 'st1', 'MANAGER', DATE_SUB(NOW(3), INTERVAL 300 DAY)),
  ('sm2', 'T001', 'S001', 'st2', 'CLERK',   DATE_SUB(NOW(3), INTERVAL 180 DAY)),
  ('sm3', 'T001', 'S001', 'st3', 'CLERK',   DATE_SUB(NOW(3), INTERVAL 90 DAY)),
  ('sm4', 'T001', 'S001', 'st4', 'CLERK',   DATE_SUB(NOW(3), INTERVAL 220 DAY));

-- 商品（租户内名称唯一；适用门店经 product_stores 关联）
INSERT IGNORE INTO products (id, tenant_id, name, category, price, color, sort_no, spec, image_url, status, created_at) VALUES
  ('p1', 'T001', '茉莉奶绿', '茶饮', 1800, '#cfe0c3', 1, NULL, NULL, 'ON', DATE_SUB(NOW(3), INTERVAL 300 DAY)),
  ('p2', 'T001', '乌龙拿铁', '茶饮', 2200, '#e2cfb8', 2, NULL, NULL, 'ON', DATE_SUB(NOW(3), INTERVAL 300 DAY)),
  ('p3', 'T001', '杨枝甘露', '茶饮', 2600, '#f2d9a8', 3, NULL, NULL, 'ON', DATE_SUB(NOW(3), INTERVAL 300 DAY)),
  ('p4', 'T001', '柠檬红茶', '茶饮', 1600, '#e8dda6', 4, NULL, NULL, 'ON', DATE_SUB(NOW(3), INTERVAL 300 DAY)),
  ('p5', 'T001', '桂花乌龙', '茶饮', 2000, '#d8d2b0', 5, NULL, NULL, 'ON', DATE_SUB(NOW(3), INTERVAL 300 DAY)),
  ('p6', 'T001', '生椰拿铁', '茶饮', 2400, '#e6dcc8', 6, NULL, NULL, 'ON', DATE_SUB(NOW(3), INTERVAL 300 DAY));

INSERT IGNORE INTO product_stores (id, tenant_id, product_id, store_id, status) VALUES
  ('ps1', 'T001', 'p1', 'S001', 1),
  ('ps2', 'T001', 'p2', 'S001', 1),
  ('ps3', 'T001', 'p3', 'S001', 1),
  ('ps4', 'T001', 'p4', 'S001', 1),
  ('ps5', 'T001', 'p5', 'S001', 1),
  ('ps6', 'T001', 'p6', 'S001', 1);

-- 会员等级与会员（会员按租户唯一手机号；归属门店存 store_id）
INSERT IGNORE INTO member_levels (id, tenant_id, name, discount_rate, upgrade_condition) VALUES
  ('ML_NORMAL', 'T001', '普通', 100, NULL),
  ('ML_SILVER', 'T001', '银卡',  95, '累计消费满 500 元'),
  ('ML_GOLD',   'T001', '金卡',  90, '累计消费满 2000 元');

INSERT IGNORE INTO members (id, tenant_id, member_no, name, phone, level_id, store_id, balance, total_consumed, status, created_at) VALUES
  ('m1', 'T001', 'M0001', '陈女士', '13800001001', 'ML_SILVER', 'S001', 16010, 3990, 1, DATE_SUB(NOW(3), INTERVAL 120 DAY)),
  ('m2', 'T001', 'M0002', '林先生', '13800001002', 'ML_GOLD',   'S001', 32600, 4320, 1, DATE_SUB(NOW(3), INTERVAL 96 DAY)),
  ('m3', 'T001', 'M0003', '周小姐', '13800001003', 'ML_NORMAL', 'S001',  7660, 2340, 1, DATE_SUB(NOW(3), INTERVAL 42 DAY)),
  ('m4', 'T001', 'M0004', '吴女士', '13800001004', 'ML_SILVER', 'S001', 10000, 0,    1, DATE_SUB(NOW(3), INTERVAL 30 DAY)),
  ('m5', 'T001', 'M0005', '郑先生', '13800001005', 'ML_NORMAL', 'S001',     0, 0,    1, DATE_SUB(NOW(3), INTERVAL 8 DAY));

-- 会员储值流水（金额带符号：充值/退回为正，消费为负；idempotency_key 告必填）
INSERT IGNORE INTO member_wallet_transactions (id, tenant_id, member_id, store_id, type, amount, balance_after, order_id, operator_id, idempotency_key, created_at) VALUES
  ('ml1', 'T001', 'm1', 'S001', 'RECHARGE',  20000, 20000, NULL, 'st1', 'seed-ml1', DATE_SUB(NOW(3), INTERVAL 2 DAY)),
  ('ml2', 'T001', 'm1', 'S001', 'CONSUME',   -3990, 16010, 'o2', 'st2', 'seed-ml2', DATE_SUB(NOW(3), INTERVAL 1 HOUR)),
  ('ml3', 'T001', 'm2', 'S001', 'RECHARGE',  32600, 32600, NULL, 'st1', 'seed-ml3', DATE_SUB(NOW(3), INTERVAL 10 DAY)),
  ('ml4', 'T001', 'm3', 'S001', 'RECHARGE',  10000, 10000, NULL, 'st2', 'seed-ml4', DATE_SUB(NOW(3), INTERVAL 14 DAY)),
  ('ml5', 'T001', 'm3', 'S001', 'CONSUME',   -2340,  7660, NULL, 'st2', 'seed-ml5', DATE_SUB(NOW(3), INTERVAL 5 DAY)),
  ('ml6', 'T001', 'm4', 'S001', 'RECHARGE',  10000, 10000, NULL, 'st1', 'seed-ml6', DATE_SUB(NOW(3), INTERVAL 20 DAY));

-- 终端设备（6 台：备用 POS 离线，其余在线；小票打印机为 PRINTER）
INSERT IGNORE INTO terminals (id, tenant_id, store_id, name, type, code, status, last_heartbeat_at, created_at) VALUES
  ('d1', 'T001', 'S001', 'POS 一体机 #1', 'POS',     'POS-GM-001',  'ONLINE',  DATE_SUB(NOW(3), INTERVAL 1 MINUTE), DATE_SUB(NOW(3), INTERVAL 300 DAY)),
  ('d2', 'T001', 'S001', 'POS 一体机 #2', 'POS',     'POS-GM-002',  'ONLINE',  DATE_SUB(NOW(3), INTERVAL 2 MINUTE), DATE_SUB(NOW(3), INTERVAL 300 DAY)),
  ('d3', 'T001', 'S001', '吧台扫码盒',    'QRCODE',  'SCAN-GM-001', 'ONLINE',  DATE_SUB(NOW(3), INTERVAL 5 MINUTE), DATE_SUB(NOW(3), INTERVAL 300 DAY)),
  ('d4', 'T001', 'S001', '小票打印机',    'PRINTER', 'PRT-GM-001',  'ONLINE',  DATE_SUB(NOW(3), INTERVAL 3 MINUTE), DATE_SUB(NOW(3), INTERVAL 300 DAY)),
  ('d5', 'T001', 'S001', '门口收款立牌',  'QRCODE',  'QR-GM-002',   'ONLINE',  DATE_SUB(NOW(3), INTERVAL 6 MINUTE), DATE_SUB(NOW(3), INTERVAL 300 DAY)),
  ('d6', 'T001', 'S001', '备用 POS',      'POS',     'POS-GM-003',  'OFFLINE', DATE_SUB(NOW(3), INTERVAL 8 HOUR),   DATE_SUB(NOW(3), INTERVAL 300 DAY));

-- 班次：sh_cur 当前 OPEN（当班收银员小李 st2），sh1~sh3 历史 CLOSED（确认人均为当班收银员本人）
INSERT IGNORE INTO shifts (id, tenant_id, store_id, cashier_id, start_at, end_at, order_count, received_amount, refund_amount, counted_amount, difference_amount, status, confirmed_by, confirmed_at, created_at) VALUES
  ('sh_cur', 'T001', 'S001', 'st2', DATE_SUB(NOW(3), INTERVAL 3 HOUR), NULL, 0, 0, 0, NULL, NULL, 'OPEN', NULL, NULL, DATE_SUB(NOW(3), INTERVAL 3 HOUR)),
  ('sh1', 'T001', 'S001', 'st3', CONCAT(DATE_SUB(CURDATE(), INTERVAL 1 DAY), ' 08:00:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 1 DAY), ' 22:06:00'), 42, 128600, 2200, 126400, 0,    'CLOSED', 'st3', CONCAT(DATE_SUB(CURDATE(), INTERVAL 1 DAY), ' 22:06:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 1 DAY), ' 08:00:00')),
  ('sh2', 'T001', 'S001', 'st2', CONCAT(DATE_SUB(CURDATE(), INTERVAL 2 DAY), ' 08:00:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 2 DAY), ' 21:48:00'), 38, 113200, 0,    113000, -200, 'CLOSED', 'st2', CONCAT(DATE_SUB(CURDATE(), INTERVAL 2 DAY), ' 21:48:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 2 DAY), ' 08:00:00')),
  ('sh3', 'T001', 'S001', 'st3', CONCAT(DATE_SUB(CURDATE(), INTERVAL 3 DAY), ' 08:00:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 3 DAY), ' 22:15:00'), 51, 154800, 3600, 151200, 0,    'CLOSED', 'st3', CONCAT(DATE_SUB(CURDATE(), INTERVAL 3 DAY), ' 22:15:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 3 DAY), ' 08:00:00'));

-- 订单（示例：4 笔挂在当前班次 sh_cur，其中 1 笔已退款并写 refunds；1 笔挂历史班次 sh1）
INSERT IGNORE INTO orders (id, tenant_id, order_no, trade_no, store_id, channel_id, pay_method, item_summary, original_amount, discount_amount, receivable_amount, fee_amount, paid_amount, status, member_id, member_level_name, member_discount_rate, cashier_id, shift_id, created_at) VALUES
  ('o1', 'T001', CONCAT('QH', DATE_FORMAT(CURDATE(), '%Y%m%d'), '0001'), NULL, 'S001', NULL, 'SCAN',    '茉莉奶绿×2',               3600, 0,   3600, 0, 3600, 'SUCCESS',  NULL, NULL,   NULL, 'st2', 'sh_cur', DATE_SUB(NOW(3), INTERVAL 2 HOUR)),
  ('o2', 'T001', CONCAT('QH', DATE_FORMAT(CURDATE(), '%Y%m%d'), '0002'), NULL, 'S001', NULL, 'BALANCE', '杨枝甘露×1、柠檬红茶×1',   4200, 210, 3990, 0, 3990, 'SUCCESS',  'm1', '银卡', 95,   'st2', 'sh_cur', DATE_SUB(NOW(3), INTERVAL 1 HOUR)),
  ('o3', 'T001', CONCAT('QH', DATE_FORMAT(CURDATE(), '%Y%m%d'), '0003'), NULL, 'S001', NULL, 'CARD',    '乌龙拿铁×1',               2200, 0,   2200, 0, 2200, 'SUCCESS',  NULL, NULL,   NULL, 'st2', 'sh_cur', DATE_SUB(NOW(3), INTERVAL 30 MINUTE)),
  ('o4', 'T001', CONCAT('QH', DATE_FORMAT(CURDATE(), '%Y%m%d'), '0004'), NULL, 'S001', NULL, 'SCAN',    '生椰拿铁×2',               4800, 480, 4320, 0, 4320, 'REFUNDED', 'm2', '金卡', 90,   'st2', 'sh_cur', DATE_SUB(NOW(3), INTERVAL 1 HOUR)),
  ('o5', 'T001', CONCAT('QH', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '%Y%m%d'), '0001'), NULL, 'S001', NULL, 'CARD', '柠檬红茶×2', 3200, 0, 3200, 0, 3200, 'SUCCESS', NULL, NULL, NULL, 'st3', 'sh1', CONCAT(DATE_SUB(CURDATE(), INTERVAL 1 DAY), ' 17:42:10'));

INSERT IGNORE INTO order_items (id, tenant_id, order_id, product_id, name, price, spec, qty, amount) VALUES
  ('oi1', 'T001', 'o1', 'p1', '茉莉奶绿', 1800, NULL, 2, 3600),
  ('oi2', 'T001', 'o2', 'p3', '杨枝甘露', 2600, NULL, 1, 2600),
  ('oi3', 'T001', 'o2', 'p4', '柠檬红茶', 1600, NULL, 1, 1600),
  ('oi4', 'T001', 'o3', 'p2', '乌龙拿铁', 2200, NULL, 1, 2200),
  ('oi5', 'T001', 'o4', 'p6', '生椰拿铁', 2400, NULL, 2, 4800),
  ('oi6', 'T001', 'o5', 'p4', '柠檬红茶', 1600, NULL, 2, 3200);

-- 退款单：o4 为 SCAN 支付、金额 43.20 元（≤500 元）由店长直退，DONE
INSERT IGNORE INTO refunds (id, tenant_id, order_id, store_id, amount, reason, status, operator_id, approver_id, created_at) VALUES
  ('rf1', 'T001', 'o4', 'S001', 4320, '顾客取消订单', 'DONE', 'st1', NULL, DATE_SUB(NOW(3), INTERVAL 10 MINUTE));

-- 模拟支付流水（种子订单均已支付成功；o4 已退款故支付单为 REFUNDED）
INSERT IGNORE INTO payments (id, tenant_id, order_id, pay_method, amount, status, idempotency_key, paid_at, created_at) VALUES
  ('pay1', 'T001', 'o1', 'SCAN',    3600, 'SUCCESS',  'ORDER:o1', DATE_SUB(NOW(3), INTERVAL 2 HOUR), DATE_SUB(NOW(3), INTERVAL 2 HOUR)),
  ('pay2', 'T001', 'o2', 'BALANCE', 3990, 'SUCCESS',  'ORDER:o2', DATE_SUB(NOW(3), INTERVAL 1 HOUR), DATE_SUB(NOW(3), INTERVAL 1 HOUR)),
  ('pay3', 'T001', 'o3', 'CARD',    2200, 'SUCCESS',  'ORDER:o3', DATE_SUB(NOW(3), INTERVAL 30 MINUTE), DATE_SUB(NOW(3), INTERVAL 30 MINUTE)),
  ('pay4', 'T001', 'o4', 'SCAN',    4320, 'REFUNDED', 'ORDER:o4', DATE_SUB(NOW(3), INTERVAL 1 HOUR), DATE_SUB(NOW(3), INTERVAL 1 HOUR)),
  ('pay5', 'T001', 'o5', 'CARD',    3200, 'SUCCESS',  'ORDER:o5', CONCAT(DATE_SUB(CURDATE(), INTERVAL 1 DAY), ' 17:42:10'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 1 DAY), ' 17:42:10'));

-- 订单事件（创建/支付回调/退款留痕）
INSERT IGNORE INTO order_events (id, tenant_id, order_id, event_type, status_code, description, created_at) VALUES
  ('oe1', 'T001', 'o1', 'PAY_CALLBACK',  'SUCCESS',  '模拟支付成功（SCAN）',    DATE_SUB(NOW(3), INTERVAL 2 HOUR)),
  ('oe2', 'T001', 'o2', 'PAY_CALLBACK',  'SUCCESS',  '模拟支付成功（BALANCE）', DATE_SUB(NOW(3), INTERVAL 1 HOUR)),
  ('oe3', 'T001', 'o3', 'PAY_CALLBACK',  'SUCCESS',  '模拟支付成功（CARD）',    DATE_SUB(NOW(3), INTERVAL 30 MINUTE)),
  ('oe4', 'T001', 'o4', 'PAY_CALLBACK',  'SUCCESS',  '模拟支付成功（SCAN）',    DATE_SUB(NOW(3), INTERVAL 1 HOUR) + INTERVAL 2 SECOND),
  ('oe5', 'T001', 'o4', 'STATUS_CHANGE', 'REFUNDED', '退款完成：顾客取消订单',  DATE_SUB(NOW(3), INTERVAL 10 MINUTE)),
  ('oe6', 'T001', 'o5', 'PAY_CALLBACK',  'SUCCESS',  '模拟支付成功（CARD）',    CONCAT(DATE_SUB(CURDATE(), INTERVAL 1 DAY), ' 17:42:10'));

SET FOREIGN_KEY_CHECKS = 1;
