-- ============================================================
-- 青禾支付云 v1.2 认证种子（多租户 RBAC）
-- 库：qinghe_pay_cloud（61 表设计基线）
-- 依赖：docs/权限表结构.sql v1.2 先执行
-- 账号初始密码：123456（BCrypt hash 与旧库一致，便于平滑迁移）
--   admin          超级管理员   ADMIN  ALL_GROUP
--   13900001001    王店长       STORE  STORE(S001)
--   13900001002    小李         STORE  STORE(S001)
-- 说明：INSERT IGNORE 保证可重复执行；授权变更走 /org/role-grants，不直接改本文件。
-- ============================================================

SET NAMES utf8mb4;

-- 门店档案（v1.2 stores，status 为 OPEN/CLOSED/SUSPENDED）
INSERT IGNORE INTO stores (id, tenant_id, code, name, type, address, status) VALUES
  ('S001', 'T001', 'GM001', '青禾茶饮·人民路店', 'DIRECT', '北京市朝阳区建国路 1 号', 'OPEN');

-- 用户账号（username 支持账号或手机号；portal 由角色决定，不落在用户表）
INSERT IGNORE INTO sys_user
  (id, tenant_id, username, password_hash, real_name, phone, store_id, status, perm_version, created_at)
VALUES
  ('U001', 'T001', 'admin',        '$2a$10$p4EO6QFDtkI9dUojq5rgCe8lKIYvrB/dPDrtIfuhbFzpMTiVGkoHK', '系统管理员', NULL,          NULL,  1, 1, NOW(3)),
  ('U002', 'T001', '13900001001',  '$2a$10$p4EO6QFDtkI9dUojq5rgCe8lKIYvrB/dPDrtIfuhbFzpMTiVGkoHK', '王店长',     '13900001001', 'S001', 1, 1, NOW(3)),
  ('U003', 'T001', '13900001002',  '$2a$10$p4EO6QFDtkI9dUojq5rgCe8lKIYvrB/dPDrtIfuhbFzpMTiVGkoHK', '小李',       '13900001002', 'S001', 1, 1, NOW(3));

-- 用户角色授权（多对多 + 数据范围；兼任两端由超管额外授予）
INSERT IGNORE INTO sys_user_role
  (id, tenant_id, user_id, role_id, scope_type, scope_ids, granted_by, granted_at)
VALUES
  ('UR001', 'T001', 'U001', 'SUPER_ADMIN',   'ALL_GROUP', NULL,                  'U001', NOW(3)),
  ('UR002', 'T001', 'U002', 'STORE_MANAGER', 'STORE',     JSON_ARRAY('S001'),    'U001', NOW(3)),
  ('UR003', 'T001', 'U003', 'STORE_CLERK',   'STORE',     JSON_ARRAY('S001'),    'U002', NOW(3));

-- 门店成员绑定（v1.2 store_members，供本店店员模块使用）
INSERT IGNORE INTO store_members (id, tenant_id, store_id, user_id, in_store_role, on_duty, created_at) VALUES
  ('SM001', 'T001', 'S001', 'U002', 'MANAGER', 1, NOW(3)),
  ('SM002', 'T001', 'S001', 'U003', 'CLERK',   1, NOW(3));

-- ============================================================
-- 12 角色演示账号（每个角色一个真实用户，统一密码 123456）
-- 说明：仅供调试观察权限差异；生产环境按企业实际员工开通。
-- ============================================================
INSERT IGNORE INTO sys_user (id,tenant_id,username,password_hash,real_name,phone,store_id,status,perm_version,created_at) VALUES
  ('U004','T001','finance_director',   '$2a$10$p4EO6QFDtkI9dUojq5rgCe8lKIYvrB/dPDrtIfuhbFzpMTiVGkoHK','财务总监',      NULL,NULL,1,1,NOW(3)),
  ('U005','T001','cfo',                 '$2a$10$p4EO6QFDtkI9dUojq5rgCe8lKIYvrB/dPDrtIfuhbFzpMTiVGkoHK','首席财务官',    NULL,NULL,1,1,NOW(3)),
  ('U006','T001','finance_specialist',  '$2a$10$p4EO6QFDtkI9dUojq5rgCe8lKIYvrB/dPDrtIfuhbFzpMTiVGkoHK','财务专员',      NULL,NULL,1,1,NOW(3)),
  ('U007','T001','dept_supervisor',     '$2a$10$p4EO6QFDtkI9dUojq5rgCe8lKIYvrB/dPDrtIfuhbFzpMTiVGkoHK','部门主管',      NULL,NULL,1,1,NOW(3)),
  ('U008','T001','approver',            '$2a$10$p4EO6QFDtkI9dUojq5rgCe8lKIYvrB/dPDrtIfuhbFzpMTiVGkoHK','审批人',        NULL,NULL,1,1,NOW(3)),
  ('U009','T001','operations',          '$2a$10$p4EO6QFDtkI9dUojq5rgCe8lKIYvrB/dPDrtIfuhbFzpMTiVGkoHK','运营经理',      NULL,NULL,1,1,NOW(3)),
  ('U010','T001','risk',                '$2a$10$p4EO6QFDtkI9dUojq5rgCe8lKIYvrB/dPDrtIfuhbFzpMTiVGkoHK','风控专员',      NULL,NULL,1,1,NOW(3)),
  ('U011','T001','merchant_admin',      '$2a$10$p4EO6QFDtkI9dUojq5rgCe8lKIYvrB/dPDrtIfuhbFzpMTiVGkoHK','平台商户管理员',NULL,NULL,1,1,NOW(3)),
  ('U012','T001','viewer',              '$2a$10$p4EO6QFDtkI9dUojq5rgCe8lKIYvrB/dPDrtIfuhbFzpMTiVGkoHK','查看者',        NULL,NULL,1,1,NOW(3));
INSERT IGNORE INTO sys_user_role (id,tenant_id,user_id,role_id,scope_type,scope_ids,granted_by,granted_at) VALUES
  ('URU004','T001','U004','FINANCE_DIRECTOR','ALL_GROUP',NULL,'U001',NOW(3)),
  ('URU005','T001','U005','CFO','ALL_GROUP',NULL,'U001',NOW(3)),
  ('URU006','T001','U006','FINANCE_SPECIALIST','ALL_GROUP',NULL,'U001',NOW(3)),
  ('URU007','T001','U007','DEPT_SUPERVISOR','REGION','["R001"]','U001',NOW(3)),
  ('URU008','T001','U008','APPROVER','ALL_GROUP',NULL,'U001',NOW(3)),
  ('URU009','T001','U009','OPERATIONS_MANAGER','REGION','["R001"]','U001',NOW(3)),
  ('URU010','T001','U010','RISK_SPECIALIST','ALL_GROUP',NULL,'U001',NOW(3)),
  ('URU011','T001','U011','PLATFORM_MERCHANT_ADMIN','PLATFORM_ENTITY','["PE001"]','U001',NOW(3)),
  ('URU012','T001','U012','VIEWER','ALL_GROUP',NULL,'U001',NOW(3));

-- ============================================================
-- 9 个后台角色的权限授权（按权限模型 §3.1/§3.3/§5，SoD 已自检）
-- ============================================================
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('APPROVER','approval:step:operate');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('APPROVER','audit:log:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('APPROVER','report:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('APPROVER','transfer:approval:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('APPROVER','transfer:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('CFO','approval:step:operate');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('CFO','audit:log:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('CFO','refund:approve');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('CFO','report:export');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('CFO','report:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('CFO','settle:report');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('CFO','transaction:order:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('CFO','transfer:approval:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('CFO','transfer:approve');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('CFO','transfer:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('DEPT_SUPERVISOR','approval:step:operate');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('DEPT_SUPERVISOR','flow:definition:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('DEPT_SUPERVISOR','member:info:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('DEPT_SUPERVISOR','order:event:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('DEPT_SUPERVISOR','report:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('DEPT_SUPERVISOR','store:info:list');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('DEPT_SUPERVISOR','transaction:order:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('DEPT_SUPERVISOR','transfer:approval:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_DIRECTOR','account:ledger:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_DIRECTOR','account:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_DIRECTOR','approval:step:operate');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_DIRECTOR','audit:log:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_DIRECTOR','reconcile:batch:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_DIRECTOR','reconcile:diff:handle');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_DIRECTOR','reconcile:diff:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_DIRECTOR','refund:approve');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_DIRECTOR','refund:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_DIRECTOR','report:export');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_DIRECTOR','report:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_DIRECTOR','settle:batch:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_DIRECTOR','settle:item:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_DIRECTOR','settle:reconcile');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_DIRECTOR','settle:report');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_DIRECTOR','settle:rule:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_DIRECTOR','settle:run');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_DIRECTOR','split:record:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_DIRECTOR','transaction:order:detail');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_DIRECTOR','transaction:order:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_DIRECTOR','transfer:approval:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_DIRECTOR','transfer:approve');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_DIRECTOR','transfer:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_SPECIALIST','reconcile:batch:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_SPECIALIST','reconcile:diff:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_SPECIALIST','refund:initiate');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_SPECIALIST','refund:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_SPECIALIST','report:export');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_SPECIALIST','report:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_SPECIALIST','settle:batch:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_SPECIALIST','settle:report');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_SPECIALIST','transaction:order:detail');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_SPECIALIST','transaction:order:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_SPECIALIST','transfer:initiate');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('FINANCE_SPECIALIST','transfer:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('OPERATIONS_MANAGER','channel:route:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('OPERATIONS_MANAGER','channel:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('OPERATIONS_MANAGER','device:info:update');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('OPERATIONS_MANAGER','device:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('OPERATIONS_MANAGER','flow:definition:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('OPERATIONS_MANAGER','member:info:create');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('OPERATIONS_MANAGER','member:info:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('OPERATIONS_MANAGER','member:level:discount:edit');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('OPERATIONS_MANAGER','member:level:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('OPERATIONS_MANAGER','product:info:edit');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('OPERATIONS_MANAGER','product:info:publish');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('OPERATIONS_MANAGER','product:info:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('OPERATIONS_MANAGER','product:soldout:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('OPERATIONS_MANAGER','product:store:edit');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('OPERATIONS_MANAGER','product:store:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('OPERATIONS_MANAGER','report:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('OPERATIONS_MANAGER','store:current:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('OPERATIONS_MANAGER','store:info:edit');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('OPERATIONS_MANAGER','store:info:list');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('OPERATIONS_MANAGER','transaction:order:detail');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('OPERATIONS_MANAGER','transaction:order:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('PLATFORM_MERCHANT_ADMIN','account:ledger:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('PLATFORM_MERCHANT_ADMIN','account:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('PLATFORM_MERCHANT_ADMIN','report:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('PLATFORM_MERCHANT_ADMIN','settle:batch:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('PLATFORM_MERCHANT_ADMIN','settle:item:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('PLATFORM_MERCHANT_ADMIN','settle:report');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('PLATFORM_MERCHANT_ADMIN','split:record:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('PLATFORM_MERCHANT_ADMIN','split:rule:edit');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('PLATFORM_MERCHANT_ADMIN','split:rule:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('PLATFORM_MERCHANT_ADMIN','sub:merchant:edit');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('PLATFORM_MERCHANT_ADMIN','sub:merchant:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('PLATFORM_MERCHANT_ADMIN','transaction:order:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('RISK_SPECIALIST','audit:log:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('RISK_SPECIALIST','order:event:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('RISK_SPECIALIST','refund:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('RISK_SPECIALIST','report:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('RISK_SPECIALIST','risk:alert:ack');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('RISK_SPECIALIST','risk:event:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('RISK_SPECIALIST','risk:list:edit');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('RISK_SPECIALIST','risk:list:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('RISK_SPECIALIST','risk:rule:edit');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('RISK_SPECIALIST','transaction:order:detail');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('RISK_SPECIALIST','transaction:order:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('VIEWER','flow:definition:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('VIEWER','member:info:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('VIEWER','product:info:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('VIEWER','report:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('VIEWER','settle:report');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('VIEWER','split:record:view');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('VIEWER','store:info:list');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('VIEWER','transaction:order:detail');
INSERT IGNORE INTO sys_role_permission (role_id,permission_id) VALUES ('VIEWER','transaction:order:view');
