# 校园二手教材交易系统（campus-book-trade）

JavaEE 8 课程项目：面向校内学生的二手教材发布、浏览、下单与评价系统。

## 技术栈

| 层次 | 技术 | 说明 |
| --- | --- | --- |
| 运行环境 | JDK 8（Temurin 1.8.0_504） | 课程基线 JDK 8/11 |
| Web 容器 | **Tomcat 9.0.x** | 测试于 Tomcat 9.0.x（`Dockerfile` 固定 `tomcat:9.0-jdk8-temurin`，`pom.xml` 声明 `<tomcat.version>9.0.x</tomcat.version>`）；仅支持 `javax.servlet`，**不可使用 Tomcat 10/11** |
| 构建工具 | Maven 3.9.14 | 打包方式 `war`，`finalName=campus-book-trade` |
| Web 层 | Servlet 4.0（`javax.servlet.*`）+ JSP 2.3 + JSTL 1.2 | 注解式 `@WebServlet` / `@WebFilter`；控制层只依赖 Service |
| 业务层 | `com.campus.service` + `DBUtil` 事务模板 | 承载业务规则与事务，Servlet 不直连 DAO |
| 持久层 | 原生 JDBC + `PreparedStatement` | 无 ORM，`DBUtil` 统一取连接、关资源与事务连接复用 |
| 数据库 | MySQL 8.0（脚本兼容 5.7/9.0） | 库名 `campus_book_trade`，utf8mb4 |
| 文件上传 | commons-fileupload 1.5 + commons-io 2.11.0 | 封面图存 `webapps/<应用>/images` |

本项目使用 **JavaEE 8（`javax.*`）**，未引入 `jakarta.*`，未使用 Jakarta EE 9+/Tomcat 10+。

## 核心功能

- 游客：教材列表、按书名搜索、教材详情、注册 / 登录
- 学生：发布教材（含封面上传）、编辑 / 下架 / 删除自己的教材、下单、我的订单（确认完成 / 取消并回滚库存）、评价（须存在已完成订单且每书仅一次）、我的评价
- 管理员：教材管理 `/admin/book`、订单管理 `/admin/order`、用户管理 `/admin/user`

### 业务规则（非纯 CRUD）

| 规则 | 实现位置 |
| --- | --- |
| 不能购买自己发布的教材 | `OrderService.createOrder` |
| 下架教材不可下单、库存不足不可下单 | `OrderService.createOrder` + `BookDao.reduceStock` 条件更新防超卖 |
| 下单失败/取消订单事务回滚/恢复库存 | `OrderService.createOrder`、`OrderService.updateStatus`（`DBUtil.executeInTransaction`） |
| 只有买家本人、且订单为「待确认」才能改状态 | `OrderService.updateStatus` + `OrderDao.updateStatusFromPending` |
| 只有完成交易的教材才能评价，且每书仅能评价一次 | `CommentService.add` + `OrderDao.hasFinishedOrder` + `uk_user_book` 唯一索引 |
| 防重复提交订单 | `CreateOrderServlet` 一次性 `orderToken` |
| 普通用户不能访问 `/admin/*` | `AdminFilter` |

## 目录结构

```
campus-book-trade
├── pom.xml                      Maven 配置（war 打包）
├── Dockerfile                   Tomcat 9 运行镜像
├── docker-compose.yml           MySQL 8 + 应用一键启动
├── DEPLOY.md                    从零复现部署手册
├── docs/                        课程设计交付文档
│   ├── 需求/需求规格说明书.md     边界、角色、用例、功能与非功能需求、验收标准
│   ├── 设计/架构设计说明书.md     分层架构、模块图、ADR、事务管理、部署与 PNG 图片版
│   ├── 设计/数据库设计说明书.md   E-R、表结构、约束与索引设计
│   ├── 设计/接口清单.md           18 个 Servlet 路径、参数、鉴权与错误提示
│   ├── 设计/images/               架构图、模块图、时序图、部署图的 PNG 版本
│   ├── 测试/测试报告.md           测试用例集与执行结果、缺陷与回归记录
│   ├── 测试/性能测试报告.md       关键接口响应时间测量方法与记录表
│   └── 答辩/                      答辩 PPT 大纲、演示脚本、AI 使用说明、工程总结报告
├── sql/
│   ├── campus_book_trade.sql    建库建表 + 三条测试账号
│   └── add_sample_books.sql     可选：样例教材数据
├── AI_LOG.md                    AI 协作留痕
├── deploy/nginx.conf            可选：80 端口反向代理
└── src/main/
    ├── java/com/campus/
    │   ├── entity/              实体类
    │   ├── dao/                 JDBC 数据访问（只被 service 调用）
    │   ├── service/             业务层：规则校验与事务（User/Book/Order/CommentService）
    │   ├── servlet/             控制层（只调用 service，不直连 dao）
    │   ├── filter/              登录拦截、管理员鉴权
    │   └── util/                DBUtil（含事务模板）、MD5Util、UploadUtil
    ├── resources/db.properties  数据库连接配置（支持环境变量覆盖）
    └── webapp/                  JSP 页面、CSS、封面图
```

## 本地开发启动

1. 建库（脚本内含 `CREATE DATABASE` 与测试账号）：

   ```bash
   mysql -uroot -p < sql/campus_book_trade.sql
   mysql -uroot -p < sql/add_sample_books.sql   # 可选，样例教材
   ```

2. 修改 `src/main/resources/db.properties` 中的 `username` / `password`。
3. 构建并部署到 **Tomcat 9**：

   ```bash
   mvn clean package -DskipTests
   # 将 target/campus-book-trade.war 复制到 Tomcat 9 的 webapps 目录，启动 Tomcat
   ```

4. 访问 `http://localhost:8080/campus-book-trade/`

测试账号（密码均为 `123456`）：管理员 `admin`，学生 `student1`、`student2`。

## 部署

完整步骤、环境变量说明、外部访问验证方法与故障排查见 **[DEPLOY.md](DEPLOY.md)**。

- 容器方式：`docker compose up -d --build` → `http://<服务器IP>:8080/campus-book-trade/`
- 云服务器方式：JDK 8 + Tomcat 9 + MySQL 8，安全组放行 8080
- 健康检查：`GET /campus-book-trade/health`，正常返回 `{"status":"UP","db":"UP","dbCheckMs":...,"jvmMemoryMb":...,"uptimeMs":...}`（含数据库检测耗时与 JVM 系统指标），数据库异常返回 HTTP 503 与 `dbError`

## 课程设计交付文档

本仓库同时作为《Java EE及高级开发课程设计》的交付载体，仓库内文档按下列结构组织，便于平台采集与教师核查：

| 文件 / 目录 | 说明 |
| --- | --- |
| `README.md` | 项目概览、技术栈、运行与部署入口、AI 工具使用声明 |
| `sql/campus_book_trade.sql` | 建库建表与测试账号脚本（`sql/add_sample_books.sql` 为可选样例数据） |
| `docs/需求/需求规格说明书.md` | 系统边界、角色、用例、功能与非功能需求、验收标准 |
| `docs/设计/架构设计说明书.md` | 分层架构、模块划分、ADR 技术选型决策、部署与安全设计 |
| `docs/设计/数据库设计说明书.md` | E-R 模型、表结构、约束与索引设计 |
| `docs/设计/接口清单.md` | Servlet/HTTP 接口路径、参数、返回与错误码 |
| `docs/测试/测试报告.md` | 测试用例集与执行结果、缺陷与回归记录 |
| `docs/答辩/` | 答辩演示脚本、AI 使用说明、答辩 PPT 大纲 |
| `AI_LOG.md` | AI 协作留痕（时间、工具、目的、提示要点、采纳与修改情况） |
| `DEPLOY.md` | 从零复现部署手册 |

## AI 工具使用声明

本项目允许使用 AI 编程工具辅助开发，所用工具与实质性协作均须在 `AI_LOG.md` 中逐条留痕。当前已登记的 AI 协作用途为：代码与文档一致性梳理、课程设计交付文档（需求、架构与数据库、接口清单、测试报告、答辩材料）撰写辅助、三层架构与事务改造辅助；所有需求取舍、架构决策与最终代码由本人复核确认。若后续使用其他工具或生成核心代码，须同步补记 `AI_LOG.md`，并能在答辩中说明实现细节与修改理由。

## 配对部署验证

> 本项目已由【搭档姓名】在【操作系统 / JDK / Tomcat / MySQL 版本】环境中，依据 `DEPLOY.md` 独立部署成功。
> 证据：【搭档仓库中的部署记录 / issue 链接 / 截图文件名】。

（提交前请替换方括号内信息，并附真实证据。）

## 已知限制

- 封面图保存在 `webapps/campus-book-trade/images`，重新部署 WAR 会丢失（`UploadUtil` 使用 `ServletContext.getRealPath`）。生产环境应改为外部上传目录 + Nginx 静态映射。
- 会话存储在单机 Tomcat 内存中，多实例部署需引入 session 共享。
- 数据库连接未使用连接池，演示规模下可接受。
- 下单、取消订单、发布评价已由 Service 层在数据库事务内执行，库存与订单一致性由事务保障；`comment` 表建 `(user_id, book_id)` 唯一索引，防并发重复评价；下单表单使用一次性令牌防重复提交。
- 尚未实现按分类筛选、分页、个人中心聚合页与收藏功能；搜索仅支持按书名模糊匹配，列表一次性返回全部结果。
- 未引入 CSRF Token、验证码与登录失败次数限制，密码使用无盐 MD5。