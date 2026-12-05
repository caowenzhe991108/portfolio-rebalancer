# 投资组合再平衡工具

基于 **Spring Boot 3 + MySQL 8 + Vue 3** 的组合再平衡工具：设定各股票目标仓位，录入当前市值，一键算出每只股票该买/卖多少钱，并完整保留每次计算记录。
前端、后端、数据库全部容器化，在装了 **Docker Desktop** 的机器上双击 `start.bat` 即可启动，无需本机安装 JDK、Maven、Node 或 MySQL。

- 访问地址：<http://localhost:8080>
- 前端：Vue 3 + Vite + TypeScript + Vue Router + Element Plus + Axios
- 后端：Spring Boot 3.3 + Spring Web / Data JPA / Validation / Actuator + Flyway
- 数据库：MySQL 8.0（utf8mb4，数据卷持久化，带健康检查）

![概览页](docs/screenshots/overview.png)

📖 **[图文简介：五张界面截图与完整使用说明 →](docs/项目简介.md)**

---

## 1. 功能

| 页面 | 能力 |
| --- | --- |
| 概览 | 目标仓位分布、最近一次计算结果、本月额度状态、服务健康状态 |
| 目标持仓 | 维护股票代号、目标仓位占比、备注；实时校验合计必须为 100% |
| 计算再平衡 | 先核对/调整月度交易总额与提醒阈值（计算时自动保存），再输入各股票当前市值，算出每只股票应买入/卖出的金额；月度交易总额高于阈值时先弹窗确认 |
| 历史记录 | 查看最近 50 次计算及其明细（调前市值、调前仓位、调仓金额、调后市值），可删除 |

## 2. 环境要求

| 项目 | 要求 |
| --- | --- |
| Docker Desktop | 4.x 及以上（内置 Compose v2），Windows 需开启 WSL2 后端 |
| 内存 | 建议给 Docker Desktop 分配 **≥ 4 GB** |
| 网络 | 首次构建需要联网拉取基础镜像和依赖（Maven / npm） |
| 端口 | 默认占用 `8080`（页面）和 `3306`（MySQL），被占用时改 `.env` |

## 3. 快速开始

1. 双击 **`start.bat`**（或在本目录执行 `docker compose up -d --build`）。
2. 脚本会依次：检查 Docker → 构建镜像 → 启动容器 → 轮询健康检查 → 自动打开浏览器。
3. 打开 <http://localhost:8080>，概览页底部显示「服务运行正常，数据库已连接」即全部链路正常。
4. 停止环境：双击 **`stop.bat`**（等价于 `docker compose down`，数据保留）。

> PowerShell 用户可执行 `.\start.ps1`，效果相同。

首次启动时 Flyway 会自动建表，并写入一份示例目标持仓（600519 / 000858 / 300750 / 510300，合计 100%）与默认设置（月度交易总额 0、提醒阈值 1000），可直接体验，也可以在页面上改成自己的组合。

> **首次启动需要多久？** 需要拉取基础镜像并下载 Maven / npm 依赖，网络正常时约 5–10 分钟，网络较慢时可能 20 分钟以上；此外 MySQL 第一次初始化数据目录需要 2–3 分钟。期间页面可能短暂 502，属于正常现象，`start.bat` 会自动等待并打开浏览器。
>
> 想加快首次构建：在 `.env` 中启用 `NPM_REGISTRY` 与 `MAVEN_MIRROR` 镜像源；构建完成后再次启动只需十几秒。

## 4. 再平衡计算规则

1. 目标市值 = 当前总账户市值 × 目标仓位占比。
2. 调仓金额 = 目标市值 − 调前市值，保留两位小数：**正数买入、负数卖出、0 不动**。
3. 逐只四舍五入会产生分位误差，系统把残差补到最后一只股票，保证「买入合计 = 卖出合计」，总市值不变。
4. 调前仓位按 4 位小数记录，便于回看当时的真实占比。
5. 每次成功计算都会新增一条记录（包含各股票调前市值、调前仓位、调仓金额、调后市值，以及当时的总市值与额度快照）。
6. 额度提醒：计算页顶部可以直接调整月度交易总额与提醒阈值（点击「计算再平衡」时自动保存为全局配置）。当 **月度交易总额 > 提醒阈值** 时，先返回提醒
   `当前额度已达 xx，需避免超额扣费，是否继续计算？`；
   用户确认后才真正计算并落库（记录标记为「提醒后确认」），取消则不产生任何记录。

## 5. 服务与端口

| 服务 | 容器名 | 宿主机端口 | 说明 |
| --- | --- | --- | --- |
| frontend | portfolio-frontend | `8080` → 80 | Nginx 托管 Vue 静态资源，并把 `/api` 反代到后端 |
| backend | portfolio-backend | 不对外暴露 | Spring Boot，仅在同一 Docker 网络内被 Nginx 访问 |
| mysql | portfolio-mysql | `3306` → 3306 | 数据存于命名卷 `portfolio-mysql-data` |

前端统一走相对路径 `/api/**`，生产环境由 Nginx 反代，无跨域问题；本地 `npm run dev` 时由 Vite 代理到 `localhost:8080`。

## 6. 接口一览

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/health` | 应用 + 数据库连通性 |
| GET | `/api/positions` | 查询目标持仓 |
| PUT | `/api/positions` | 整体替换目标持仓，body：`{"positions":[{"stockCode":"600519","weight":30,"note":"白酒龙头"}]}` |
| GET | `/api/settings` | 查询全局设置（含 `warningActive`） |
| PUT | `/api/settings` | 更新全局设置，body：`{"monthlyTradeTotal":0,"reminderThreshold":1000}` |
| POST | `/api/rebalance/calculate` | 计算再平衡，body：`{"holdings":[{"stockCode":"600519","marketValue":30000}],"confirm":false}` |
| GET | `/api/rebalance/records` | 最近 50 条计算记录（含明细） |
| GET | `/api/rebalance/records/{id}` | 单条记录 |
| DELETE | `/api/rebalance/records/{id}` | 删除记录，返回 204 |
| GET | `/actuator/health` | 容器健康检查端点 |

`/api/rebalance/calculate` 的响应有两种：

```json
// 触发额度提醒（尚未计算，未落库）
{
  "requiresConfirmation": true,
  "confirmMessage": "当前额度已达 2000.00，需避免超额扣费，是否继续计算？",
  "monthlyTradeTotal": 0.00,
  "reminderThreshold": 1000.00,
  "record": null
}

// 计算成功并已保存
{
  "requiresConfirmation": false,
  "confirmMessage": null,
  "monthlyTradeTotal": 0.00,
  "reminderThreshold": 1000.00,
  "record": { "id": 1, "totalMarketValue": 100000.00, "items": [] }
}
```

校验失败时错误响应统一为：

```json
{
  "code": 400,
  "message": "目标仓位合计必须为 100%，当前为 90.00%",
  "path": "/api/positions",
  "details": [],
  "timestamp": "2026-11-28T11:00:00+08:00"
}
```

## 7. 数据表

| 表 | 说明 |
| --- | --- |
| `target_position` | 目标持仓：股票代号（唯一）、目标仓位、备注、排序 |
| `account_setting` | 全局设置：单行表（id=1），月度交易总额、提醒阈值 |
| `rebalance_record` | 一次计算：总市值、买入合计、卖出合计、额度快照、是否确认 |
| `rebalance_item` | 计算明细：调前市值、调前仓位、目标仓位、调仓金额、调后市值、动作 |

建表与种子数据由 `backend/src/main/resources/db/migration/V1__init_schema.sql` 管理；后续改表请新增 `V2__xxx.sql`，不要修改 V1。

## 8. 目录结构

```text
.
├── docker-compose.yml          # 三个服务的编排定义
├── .env                        # 端口、数据库账号密码等可调参数
├── start.bat / start.ps1       # 一键启动（构建 + 启动 + 健康检查 + 打开浏览器）
├── stop.bat                    # 停止容器（保留数据）
├── backend/
│   ├── Dockerfile              # 多阶段构建：Maven 打包 → JRE 运行
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/example/portfolio/
│       │   ├── PortfolioApplication.java
│       │   ├── common/         # 统一错误响应、全局异常处理
│       │   ├── config/         # 开发模式 CORS
│       │   ├── health/         # /api/health
│       │   ├── position/       # 目标持仓
│       │   ├── setting/        # 全局设置
│       │   └── rebalance/      # 再平衡计算与记录
│       └── resources/
│           ├── application.yml
│           └── db/migration/V1__init_schema.sql
└── frontend/
    ├── Dockerfile              # Node 构建 → Nginx 运行
    ├── nginx.conf              # 静态托管 + /api 反向代理 + history 回退
    ├── package.json
    └── src/
        ├── App.vue             # 顶栏 / 导航 / 页脚
        ├── router/index.ts
        ├── api/                # axios 实例与接口封装
        ├── utils/format.ts     # 金额 / 百分比 / 时间格式化
        └── views/              # 概览、目标持仓、计算再平衡（含额度设置）、记录
```

## 9. 配置项（`.env`）

| 变量 | 默认值 | 说明 |
| --- | --- | --- |
| `APP_PORT` | `8080` | 页面访问端口 |
| `MYSQL_PORT` | `3306` | MySQL 映射到宿主机的端口，被占用时改成 3307 等 |
| `MYSQL_DATABASE` | `portfolio` | 数据库名 |
| `MYSQL_USER` / `MYSQL_PASSWORD` | `app` / `app123456` | 应用使用的账号 |
| `MYSQL_ROOT_PASSWORD` | `root123456` | root 密码 |
| `TZ` | `Asia/Shanghai` | 容器时区 |
| `NPM_REGISTRY` | 官方源 | 国内可设为 `https://registry.npmmirror.com` |
| `MAVEN_MIRROR` | 空 | 国内可设为 `https://maven.aliyun.com/repository/public` |

> 数据库账号密码只在**首次初始化数据卷时**生效。修改后必须执行 `docker compose down -v` 再启动（会清空数据）。

## 10. 本地开发（热更新）

只在 Docker 里跑 MySQL，前后端在宿主机跑：

```bash
# 1. 只启动数据库
docker compose up -d mysql

# 2. 后端（需要 JDK 17 + Maven）
cd backend
mvn spring-boot:run          # http://localhost:8080

# 3. 前端（需要 Node 18+）
cd frontend
npm install
npm run dev                  # http://localhost:5173，/api 已代理到 8080
```

注意：本地开发时不要再执行 `docker compose up -d`，否则容器会占用 `8080` 端口。

## 11. 常用命令

```bash
docker compose ps                    # 查看三个容器状态与健康
docker compose logs -f backend       # 跟踪后端日志
docker compose restart backend       # 重启后端
docker compose up -d --build         # 改代码后重建并启动
docker compose stop                  # 停止（保留容器与数据）
docker compose down                  # 删除容器（保留数据卷）
docker compose down -v               # 删除容器 + 数据卷（彻底重置）
```

备份数据：

```bash
docker exec portfolio-mysql mysqldump -uroot -proot123456 portfolio > backup.sql
```

## 12. 排错

| 现象 | 处理 |
| --- | --- |
| `docker` 不是命令 / 引擎未运行 | 启动 Docker Desktop，等状态变成 Engine running |
| 端口被占用（Bind for 0.0.0.0:8080 failed） | 改 `.env` 里的 `APP_PORT` / `MYSQL_PORT` 后重新 `start.bat` |
| 页面能打开但提示数据库未连接 | `docker compose logs -f backend` 看是否仍在启动，或 MySQL 初始化失败 |
| 502 Bad Gateway | 后端尚未就绪；等 20–60 秒刷新，或看 backend 日志 |
| 首次构建很慢 / 拉依赖超时 | 在 `.env` 打开 `NPM_REGISTRY`、`MAVEN_MIRROR` 镜像源，再执行 `docker compose build --no-cache` |
| 改了密码但连不上数据库 | 账号密码只在首次初始化生效，`docker compose down -v` 后重启 |
| 保存目标持仓报「合计必须为 100%」 | 页面底部会显示当前合计，调整到正好 100.00% |
| 中文乱码 | 已统一 utf8mb4；若自建表请显式指定 `CHARSET=utf8mb4` |
| 时间差 8 小时 | 检查 `.env` 的 `TZ` 与 JDBC 参数 `serverTimezone=Asia/Shanghai` |

## 13. 验收清单

- [ ] `docker compose ps` 中三个容器均为 `running`，mysql 与 backend 显示 `healthy`
- [ ] `curl http://localhost:8080/api/health` 返回 `"database":"UP"`
- [ ] 概览页显示目标仓位、服务健康状态与最近一次计算
- [ ] 目标持仓页可增删改，合计不等于 100% 时无法保存
- [ ] 计算页输入市值后得到买卖金额，买入合计 = 卖出合计
- [ ] 月度交易总额高于阈值时先弹窗提醒，确认后才生成记录，取消则不生成
- [ ] 历史记录可查看每次明细，刷新后数据仍在
- [ ] `docker compose down` 后重新启动，之前的数据仍在（数据卷持久化）

## 14. 版本

| 组件 | 版本 |
| --- | --- |
| Java | 17 |
| Spring Boot | 3.3.5 |
| MySQL | 8.0 |
| Maven（构建镜像） | 3.9 |
| Node（构建镜像） | 20 |
| Vue | 3.5 |
| Vite | 5.4 |
| Element Plus | 2.8 |
| Nginx | 1.27 |
