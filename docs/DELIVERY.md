# SDLC 与验收

| 阶段 | 工程输出 | 建议负责人 / 工时 |
| --- | --- | --- |
| 需求 | README 定义验收路径、权限、时间窗口与补充费率 | 项目负责人 / 3h |
| 设计 | SQL 建模、API 契约、状态机、账本设计 | 项目负责人 + 后端 / 5h |
| 开发 | Java 分层、权限切面、模拟账本、Vue 角色页面 | 后端 / 14h；前端 / 12h |
| 验收 | 隔离 MySQL 集成测试、前端构建、三角色手动验收 | 全组 / 5h |
| 交付 | 环境变量、启动说明、Git 忽略表 | 项目负责人 / 2h |

建议按账户、目录、交易、运营拆分分支；变更 API 或状态枚举前先同步契约。不要提交 `target`、`dist`、`node_modules`、`uploads`、密码和个人资料。工时为实验排期估算，不是实测记录。

可用于实验报告的代码：`MarketApplication` 展示自动配置与容器 Bean；`AccessAspect` 执行角色权限检查；`TradeService` 的构造器展示 IoC/DI，结算和退款展示事务；`AccountMapper` 结合 MyBatis-Plus 通用 CRUD 与行锁 SQL；`Sweeper` 跨 Bean 调用以保留事务代理。

**回归测试。** `MarketFlowTest` 使用 MockMvc 与真实 MySQL，覆盖验证码、审核、权限、整批回滚、积分抵扣、手动/定时收货、退款、超时、评价、处罚、拉黑和轮播。只对隔离测试库运行：把脚本开头的库名换为 `campus_market_qa` 后导入，并根据本机配置设置 `MARKET_DB_USER` 和 `MARKET_DB_PASSWORD`。测试库不能已有与测试默认密码不同的 admin 账号。

~~~powershell
cd backend
$env:MARKET_QA_DB_URL='jdbc:mysql://127.0.0.1:3306/campus_market_qa?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true'
mvn test
~~~

未设置 `MARKET_QA_DB_URL` 时跳过此集成测试。测试会保留测试数据，不要指向日常使用的数据库。前端构建验收：`npm.cmd ci`、`npm.cmd run build`。
