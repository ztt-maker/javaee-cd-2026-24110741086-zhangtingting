# AI 协作记录（AI_LOG）

本文件按《Java EE及高级开发课程设计》AI 使用分级规范（L1 自由使用 / L2 须声明 / L3 禁止）记录实质性 AI 协作。要求：条目与提交时间、内容匹配；写明提示要点、产出摘要与采纳/修改情况；答辩时须能解释核心实现与取舍理由。

> 填写纪律：只记录真实发生的协作，不得伪造时间、工具或产出；若使用了本表未列出的工具或由 AI 生成了核心代码，须及时补记并说明本人修改内容。下表为当前已发生协作的真实登记，本人可在此基础上补充历史条目。

| 序号 | 时间 | 工具 | 级别 | 目的 | 提示要点 | 产出摘要 | 采纳与修改情况 | 对应提交/文件 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | 2026-12-28 | CodeBuddy（Claude Opus 6） | L2 | 梳理仓库源码与业务规则，核对文档与代码一致性 | 阅读 `src/main/java`、`web.xml`、JSP 与 SQL，输出 Servlet 映射、Filter 鉴权、DAO SQL、业务规则及与 README 声称功能的差异 | 形成技术事实清单，指出 README 尾部 6 条"新增"与代码不符、无分类筛选/分页/收藏/个人中心、跨 DAO 无事务、评价唯一性仅应用层校验等 | 采纳：据此清理 README 中与实际实现不符的条目，改写为"已知限制"；所有功能声称均以源码为证据，未虚构能力 | `README.md` |
| 2 | 2026-12-28 | CodeBuddy（Claude Opus 6） | L2 | 撰写课程设计交付文档（需求规格说明书、架构设计说明书、数据库设计说明书、接口清单、测试报告） | 依据四份课程设计教学文件与仓库真实代码，按"边界/角色/流程/异常/非功能"维度编写需求，按 ADR 格式记录架构决策及备选方案取舍，按真实表结构写数据库设计，编写覆盖主流程与异常路径的测试用例集 | 生成 `docs/需求/需求规格说明书.md`、`docs/设计/架构设计说明书.md`、`docs/设计/数据库设计说明书.md`、`docs/设计/接口清单.md`、`docs/测试/测试报告.md` | 采纳并复核：全部需求、接口、表结构、业务规则逐项对应具体类名与方法名；未实现能力在"系统边界/已知限制"中如实披露；测试执行结果留空由本人实测填写；架构与需求评审记录、标签时间留待按平台真实记录补填 | `docs/` 目录下各文档 |
| 3 | 2026-12-28 | CodeBuddy（Claude Opus 6） | L2 | 编写 AI 工具使用声明与 AI 留痕模板 | 按课程 L1/L2/L3 分级与 AI_LOG 要素设计记录表 | `README.md`「AI 工具使用声明」章节与本文件 | 采纳：明确本版本 AI 仅用于代码梳理与文档撰写辅助，未生成核心业务代码；本人须补记后续实际 AI 协作 | `README.md`、`AI_LOG.md` |
| 4 | 2026-12-28 | CodeBuddy（Claude Opus 6） | L2 | 按考核评分要点改造为三层架构并引入事务 | 对照评分要点"控制/业务/数据三层职责清晰、无跨层调用""事务边界正确"，设计 Service 层与 ThreadLocal 事务模板，将业务规则从 Servlet 迁移至 Service | 新增 `com.campus.service`（4 个 Service + ServiceResult），改造 `DBUtil` 支持 `executeInTransaction`，重写 18 个 Servlet 使其只依赖 Service；`OrderService` 下单/取消订单与 `CommentService` 评价纳入事务；新增一次性下单令牌防重复提交 | 采纳并复核：编译通过；原有业务规则全部保留；Servlet 不再直连 DAO；事务模板保证跨 DAO 原子性；本人须在答辩中解释 ADR-06/07/08 与调用链 | `src/main/java/com/campus/service/`、`util/DBUtil.java`、`servlet/`、`webapp/bookDetail.jsp` |
| 5 | 2026-12-28 | CodeBuddy（Claude Opus 6） | L2 | 增强数据库约束与索引 | 为评价唯一性补数据库兜底，为高频查询补联合索引 | `sql/campus_book_trade.sql` 增加 `uk_user_book (user_id, book_id)`、`idx_buyer_book_status`、`idx_status_time`；`OrderDao` 增加条件状态更新；`CommentDao` 增加事务版 `addStrict` | 采纳：`CommentService` 捕获唯一约束冲突并返回"已评价过"；本人须按新脚本重建数据库后执行 TC-34 验证 | `sql/campus_book_trade.sql`、`dao/OrderDao.java`、`dao/CommentDao.java` |
| 6 | 2026-12-28 | CodeBuddy（Claude Opus 6） | L2 | 同步课程设计文档并补充答辩材料 | 依据改造后的真实代码更新架构、需求、数据库、接口、测试文档与 AI_LOG，并准备答辩演示脚本、AI 使用说明、PPT 大纲 | 更新 `README.md` 与 `docs/` 全部文档（新增用例图/模块图/时序图/部署图、ADR-07/08、事务与约束说明）；新增 `docs/答辩/` 材料 | 采纳并复核：文档与代码逐项对齐；评审记录、标签时间、测试执行结果仍留空由本人按真实情况补填 | `README.md`、`docs/`、`AI_LOG.md` |
| 7 | 2026-12-28 | CodeBuddy（Claude Opus 6） | L2 | 按第1版平台评审意见逐条整改 | 逐条核对平台评语：导出架构图 PNG、声明 Tomcat 版本、补全目录结构与索引创建说明、新增事务管理章节、核对 18 个 Servlet 与 HealthServlet 503 一致性、补充样例数据与核心规则测试用例 | 编写 Java Graphics2D 绘图程序生成 4 张 PNG 并嵌入架构设计说明书；`pom.xml` 增加 `<tomcat.version>`；补充索引 DDL 与高频字段依据、3.1 事务管理章节、18 个 Servlet 对照表、排除项代码核查说明、TC-36~42 测试 | 采纳并复核：全部评语项均有对应修改与源码举证；未改写历史提交（提交信息规范仅对新增提交生效）；本人须按真实环境执行测试并记录结果 | `pom.xml`、`README.md`、`docs/`、`docs/设计/images/`、`AI_LOG.md` |
| 8 | 2026-12-28 | CodeBuddy（Claude Opus 6） | L2 | 按第2版平台评审意见整改并增强健康检查 | 逐条核对第2版评语：SQL 脚本添加独立 CREATE INDEX、架构图 Mermaid 加分层配色、HealthServlet 增加系统监控指标、补充排除功能与业务规则边界测试、新增性能测试报告、演示脚本补并发/回滚/唯一性场景、建特性分支 | 重构 `sql/campus_book_trade.sql` 用 CREATE INDEX + 后置外键；Mermaid 加 classDef 配色；`HealthServlet` 增加 `dbCheckMs/jvmMemoryMb/jvmFreeMb/javaVersion/uptimeMs`；测试报告新增 TC-43~56；新增 `docs/测试/性能测试报告.md`；演示脚本新增场景 A/B/C | 采纳并复核：保持原有 `/health` 字段与 503 语义不变，仅追加指标；所有实测数值留空由本人填写；创建特性分支 `feat/health-metrics-and-boundary-tests` 并合并至 main | `sql/campus_book_trade.sql`、`HealthServlet.java`、`docs/`、`AI_LOG.md` |

## 未采纳的 AI 建议与原因

- 未采纳"为 README 6 条新增功能补写对应代码以匹配提交信息"的建议：该做法会凭空制造无依据的功能，且违反"文档与代码一致"及答辩需解释核心实现的要求；改为删除不实条目并在"已知限制"中如实说明。
- 未采纳"预填测试执行结果与缺陷修复率"的建议：测试结果与缺陷须来自真实执行，不得伪造（对应课程考核中"伪造运行结果/测试数据"一票否决条款）。
- 未采纳"引入 Spring 事务注解或 ORM"的建议：课程基线为 JDK 8 + Tomcat 9 + 原生 JDBC，引入会违背 ADR-01 且加大答辩解释成本；改用 `DBUtil` ThreadLocal 事务模板达成同样的事务一致性目标。

## 本人确认

- 本文所列 AI 产出均已由本人逐项复核，需求边界、架构决策、业务规则与实现细节由本人负责解释。
- 提交前须由本人补充：个人实际使用过的其他工具与时间、对应的提交号/标签、以及平台评审后的迭代回应记录。
