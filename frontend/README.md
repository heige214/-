# 青禾支付云

连锁零售场景的支付与收银云**真实项目**：官网入口、企业后台、门店终端三端 + Java 后端 + MySQL 8.0，服务端强制四层权限校验。

> **CP0 已验收通过（2026-12-16）**，业务表设计核对报告的 K1/K2 已落地为 DDL v1.2 与契约 v1.2.0；Java 后端按 WP1 于 12/21 启动。前端现有 Mock/本地状态为**过渡适配层**，最终将替换为真实 API。

---

## 一、环境要求

| 项 | 版本 |
| --- | --- |
| Node.js | 20+（Vite 8 要求） |
| npm | 随 Node |
| Java | 17 |
| Maven | 3.9.11，本地仓库 `D:\maven_repository` |
| MySQL | 8.0（已验证 8.0.37） |

前端技术栈：Vue 3.5 + TypeScript 6 + Vite 8 + Pinia + vue-router 4 + Element Plus + ECharts + GSAP。
后端技术栈（WP1）：Java 17 + Spring Boot 3.4.x + MyBatis-Plus 3.5.x + MySQL 8.0 + Spring Security。

---

## 二、前端启动

```bash
cd frontend            # 或在仓库的 frontend/ 目录
npm install
npm run dev            # http://localhost:5173
```

| 命令 | 作用 |
| --- | --- |
| `npm run dev` | 启动开发服务 |
| `npm run build` | `vue-tsc` 类型检查 + Vite 构建 |
| `npm run lint` | ESLint 检查 |
| `npm run format` | Prettier 格式化 `src/**/*.{ts,vue,css}` |

入口：`/` → 官网首页；点击「管理后台」「门店终端」跳登录页并带 `redirect` 回跳。

**过渡静态账号**（`src/api/auth.ts`，WP2 接入真实鉴权后移除，勿用于生产）：

| 账号 | 角色 | 密码 | 可见端 |
| --- | --- | --- | --- |
| `admin` | 超级管理员 | `123456` | 企业后台 |
| `manager` | 门店店长 | `123456` | 门店终端 |
| `shop` | 店员 | `123456` | 门店终端 |

门店页还可通过本店店员名单动态生成可登录店员账号，供联调演示。

---

## 三、建库

脚本：`frontend/docs/权限表结构.sql`（MySQL 8.0 / InnoDB / utf8mb4 / utf8mb4_0900_ai_ci）。

```bash
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS qinghe_pay_cloud DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"
mysql -u root -p qinghe_pay_cloud < frontend/docs/权限表结构.sql
```

- 脚本用 `CREATE TABLE IF NOT EXISTS` + `INSERT IGNORE`，**可重复执行**，不会覆盖已有数据。
- 已在本机 MySQL 8.0.37 实跑验证：**61 张表**（13 张 RBAC/审批/审计基础表 + 48 张统一复数命名的业务表）、100 个权限点、12 个角色、130 条角色授权、6 条 SoD 互斥、3 个审批组、2 条 CHECK 约束（`ck_step_not_creator`、`ck_reject_reason`）。
- 所有业务表带 `tenant_id`（即清单中的 `company_id`，K1 口径：禁止双隔离键），由 MyBatis-Plus `TenantLineInnerInterceptor` 强制注入；无需租户字段的 5 张表（`sys_tenant` 自身 + 4 张系统级/关联表）见脚本末尾「落地备注」。
- v1.2 拆明细表：`split_rule_items`、`approval_flow_steps`、`channel_route_rules`；`split_records.rule_snapshot` 为只读历史快照。

---

## 四、目录结构

```
qinghe-pay-cloud/                （仓库根）
├── frontend/                    （前端工程，本 README 所在目录）
│   ├── docs/
│   │   ├── openapi.yaml         CP0 契约冻结版 v1.1.0
│   │   ├── 权限模型设计.md       四层边界 / 12 角色 / R1–R11 红线
│   │   ├── 权限表结构.sql        61 张表 + 初始化数据（v1.2）
│   │   ├── 业务表设计核对报告.md  46 张清单 vs DDL vs 契约
│   │   └── 项目计划-v2.0.md      WP0–WP6 工作包与 Checkpoint
│   ├── public/                  标志 / 图标 / favicon
│   └── src/
│       ├── api/                  request.ts（请求层）、auth.ts（过渡静态鉴权）
│       ├── layouts/              WebsiteLayout / AdminLayout / StoreLayout
│       ├── views/
│       │   ├── website/          官网首页、登录页
│       │   ├── admin/            工作台、模块占位页（13 模块）
│       │   └── store/            门店六模块视图
│       ├── stores/               demo.ts、storeTerminal.ts（过渡本地状态）
│       ├── mock/                 Mock 数据与场景
│       ├── types/                类型定义
│       ├── styles/               设计系统与门店样式
│       ├── components/           通用组件
│       └── router/              路由与登录守卫
└── backend/                     （Java 后端，WP1 起）
```

工作区根目录另有 `青禾支付云-项目规划.md`、`青禾支付云-项目计划-v2.0.md`、`青禾支付云-M0交付清单.md`。

---

## 五、接口契约

`docs/openapi.yaml`（OpenAPI 3.0.3，**v1.2.0，CP0 冻结版 v1.1.0 的迭代版**）：82 路径 / 116 方法 / 34 模型 / 6 个参数组件（含 `PageParam` / `PageSizeParam`）；89 个独立权限点、113 处 `x-required-permission` 标注，加上 `x-auth-only` / `x-public` 后覆盖全部 116 个操作。冻结后只允许追加，变更走契约版本。

| 约定 | 内容 |
| --- | --- |
| 路径 | RESTful，前缀 `/api/v1` |
| 响应 | 统一信封 `{ code, message, data, traceId }`，`code=0` 成功 |
| 金额 | 一律「分」为单位的 int64 整数，禁止浮点 |
| 时间 | ISO 8601（`yyyy-MM-ddTHH:mm:ss+08:00`） |
| 鉴权 | 除 `/auth/login` 外全局 Bearer JWT；`X-Portal: ADMIN \| STORE` 声明入口 |
| 幂等 | 所有写操作带 `Idempotency-Key`（无副作用试算与公开端点除外） |
| 权限 | 每个操作以 `x-required-permission` 标注，与 `sys_permission` seed 一一对应 |
| 错误码 | 0 成功；1xxxx 参数；2xxxx 认证授权；3xxxx 业务状态；4xxxx 支付资金；5xxxx 系统（完整表见契约 `info.description`） |

服务端按 **AND 链**逐层校验：端隔离 → 功能权限点 → 数据范围与租户隔离 → 业务规则 → 审计留痕；前端按权限点隐藏菜单/按钮仅作体验层。

---

## 六、权限体系速览

- **四层边界**：按端划分、按数据范围、钱和权分开、账号管理边界；由 RBAC 功能权限 + 数据域（ABAC 思路）+ 业务规则层三个独立维度承载。
- **角色**：12 个（含 `SUPER_ADMIN`、`FINANCE_DIRECTOR`、`CFO`、`STORE_MANAGER`、`STORE_CLERK` 等），User↔Role 多对多，角色带 `portal` 属性。
- **权限点**：100 个（89 个已用于契约端点，11 个为规则层/后续端点保留），资金类动作逐个独立授权。
- **红线**：R1–R11，含自审自批禁止、店长单笔退款 ≤ 50000 分、风控不能动钱、SoD 互斥权限对。
- 详见 `docs/权限模型设计.md` 与 `docs/权限表结构.sql`。

---

## 七、工程规范

- ESLint 9 flat config + Prettier + EditorConfig；`npm run lint` 与 `npm run build` 均应通过。
- 分支 `jin/w0`，远程 `https://github.com/heige214/qinghe-pay-cloud`。
- 提交规范：`feat(scope): ...` / `docs: ...` / `fix: ...`。
- 关键步骤先确认、验收通过后再进入下一阶段；工作日志见 `.workbuddy/memory/YYYY-MM-DD.md`。

---

## 八、当前边界

- 收银与支付为**业务模拟**，目标是真实落库（金额、状态、流水、审计），**不对接真实支付通道/清算机构**。
- 后台 13 模块中目前仅工作台为真实页面，其余 12 个仍是 `ModuleView` 占位，见 WP4。
- 前端鉴权仍为静态账号与本地状态，见 WP2；Java 后端尚未开工，见 WP1。
- `demo_bookings`（官网预约）按决策暂不建，避免与「预约演示已作废、改登录入口」冲突。
- 报表以实时汇总为准，`report_daily_summaries` 仅为可重算的预聚合缓存。
- 界面实现参考《清衡支付云 · 全站界面设计拆解》思维导图（WP4 逐模块替换时依据）。
