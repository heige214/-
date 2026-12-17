# qinghe-pay-cloud

## 后端本地环境变量

1. 复制环境变量模板并填入本机数据库密码：`cp backend/.env.example backend/.env`（`.env` 不入库）。
   - 本机已生成 `.env`（MySQL `root` / 已写入密码，库 `qinghe_pay_cloud`）。
   - 同时也已写入 Windows 当前用户的持久化环境变量（`DB_HOST/DB_PORT/DB_NAME/DB_USERNAME/DB_PASSWORD` 等），新开的终端或 IDE 进程可直接读取。
2. Spring Boot 中用占位符读取，不要硬编码密码：

   ```yaml
   spring:
     datasource:
       url: jdbc:mysql://${DB_HOST:localhost}:${DB_PORT:3306}/${DB_NAME:qinghe_pay_cloud}?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
       username: ${DB_USERNAME:root}
       password: ${DB_PASSWORD}
     profiles:
       active: ${SPRING_PROFILES_ACTIVE:dev}
   server:
     port: ${APP_PORT:8080}
   ```

3. IDE 里运行 Spring Boot 时，确保环境变量已注入：
   - IntelliJ IDEA：`Run/Debug Configurations → Environment variables` 填入上述变量，或安装 EnvFile 插件加载 `backend/.env`。
   - VS Code：在 `launch.json` 里用 `"envFile": "${workspaceFolder}/backend/.env"`。
   - 命令行：先 `set DB_PASSWORD=...`（或 `source` 环境脚本）再运行。
4. 当前默认库连接串拼装后为 `jdbc:mysql://localhost:3306/qinghe_pay_cloud`，MySQL 8.0.46、端口 3306、字符集 utf8mb4。

> 注意：环境变量已写入「用户级」持久变量，已打开的终端/IDE 需重启后才可见；设置页/系统「高级系统设置」里也能看到。密码只应存在于 `backend/.env` 与系统环境变量中，不要提交到 Git。
>
> ⚠️ `backend/.env` 当前已被 git 跟踪（初始提交遗留），`.gitignore` 对它不生效；在提交任何内容前请执行 `git rm --cached backend/.env` 将其从版本库移除（本地文件会保留），否则密码会被推送到远端。

## 门店终端 · 登录注册模块（已接入真实后端）

**启动步骤**

1. 建表 + 种子（空库时执行一次）：

   ```bash
   mysql -u root -p111111 --default-character-set=utf8mb4 qinghe_pay_cloud < backend/sql/schema.sql
   mysql -u root -p111111 --default-character-set=utf8mb4 qinghe_pay_cloud < backend/sql/seed.sql
   ```

2. 启动后端（端口 8080）：

   ```bash
   cd backend
   mvn -o -DskipTests package
   java -jar target/qinghe-pay-cloud-backend-0.1.0.jar
   ```

3. 启动前端（端口 5173，`/api` 由 Vite 代理到 8080）：

   ```bash
   cd frontend
   npm run dev
   ```

4. 访问 `http://localhost:5173/login?role=store`，可用种子账号：王店长 `13900001001 / 123456`、小李 `13900001002 / 123456`。

**接口**

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/v1/auth/login` | 手机号 + 密码登录，返回 JWT（accessToken / expiresIn），写 `login_log`、更新 `last_login_at` |
| GET | `/api/v1/auth/me` | 当前登录员工信息（需 `Authorization: Bearer <token>`） |
| POST | `/api/v1/auth/logout` | 退出（JWT 无状态，前端丢弃令牌） |
| POST | `/api/v1/staff/register` | 店长开通店员账号（门店终端的「注册」入口，仅店长可调），初始密码 `123456` |

**约定**：门店端不开放自助注册；新店员账号由店长在「本店店员」页开通，写入 `store_staff`（`role=clerk`），同时记一条 `audit_log`（`STAFF_CREATE`）。错误码见 `backend/src/main/java/com/qinghe/paycloud/common/ErrorCode.java`。