# 课间集 · 校园二手交易市场

校园课程实验项目。Spring Boot / Java 17 / MyBatis-Plus / MySQL 8.0 后端，Vue 3 / Vue Router / Axios / Vite 前端。仅模拟钱包和积分，不连接银行或支付服务。请使用虚构银行账号和模拟证件图片。

## Windows 本地启动

前置：Java 17、Maven 3.8+、MySQL 8.0、Node.js 22.12+（或已验证的 Node.js 24）和 npm。

**1. 初始化数据库。** 在项目根目录执行以下命令并输入 MySQL 密码；也可以在 MySQL Workbench 中打开并运行 `sql/schema.sql`。脚本不删除现有数据。

~~~powershell
mysql.exe -u root -p --default-character-set=utf8mb4 -e 'source sql/schema.sql'
~~~

**2. 启动后端。** 第一次启动时用 `MARKET_ADMIN_PASSWORD` 创建 `admin`；再次启动不会覆盖已有密码。请替换示例值。

~~~powershell
cd "$HOME/Desktop/CampusMarket/backend"
$env:MARKET_DB_USER = 'root'
$env:MARKET_DB_PASSWORD = '替换为本机MySQL密码'
$env:MARKET_ADMIN_PASSWORD = '替换为实验管理员的强密码'
mvn spring-boot:run
~~~

后端默认监听 `127.0.0.1:8090`。可用 `MARKET_PORT` 修改端口，`MARKET_DB_URL` 自定义 JDBC 地址，`MARKET_UPLOAD_DIR` 修改上传目录（默认在运行目录下的 `uploads`）。备份请同时备份数据库和上传目录。可用 `mvn -DskipTests package` 打包，再执行 `java -jar target/campus-market-1.0.0.jar`，复用上述环境变量。

**3. 启动前端。** 在另一个 PowerShell 窗口执行，浏览器访问 `http://127.0.0.1:5173`（若端口占用，以 Vite 输出为准）。

~~~powershell
cd "$HOME/Desktop/CampusMarket/frontend"
npm.cmd ci
npm.cmd run dev
~~~

Vite 将 `/api` 代理到后端。若使用不同后端端口，在启动前端前设置 `$env:MARKET_API_TARGET='http://127.0.0.1:新端口'`。生产构建使用 `npm.cmd run build`，部署 `dist` 时需在同一站点反向代理 `/api`；Hash 路由无需额外重写。

## 快速验收

1. 注册普通用户和商家，商家上传模拟证件。尝试登录应提示待审核。
2. 用 `admin` 登录管理后台，查看证件、审核两种账号、给买家充值。可用两个浏览器会话切换角色。
3. 商家上传商品图片、保存草稿、提交审核。管理员通过后，首页与店铺展示商品。管理员可维护轮播图并关联商品或推荐商家。
4. 买家把不同店铺的商品加入购物车，勾选其中一部分合并结算，并确认未选商品仍在购物车。商家填写发货参考号，买家确认收货并评价；可检查托管余额、手续费与商家到账。
5. 买家在 24 小时内申请退货；商家同意后买家填写寄回单号，商家确认收到后退款。商家可分别评价买家的购买行为和退货行为。
6. 后台可按满意度与交易额调等级，限时禁止发布、关闭店铺并批量下架、管理平台黑名单。商家可管理本店黑名单。

## 实验规则

- 管理员审核后才能登录。删除用户为逻辑删除，保留历史订单和账本；有进行中订单或仍可申请退货的订单时不能删除。
- 1–5 级费率：0.1%、0.2%、0.5%、0.75%、1%。题目未列出 6–15 级，本项目补充为 1.1% 至 2.0%，每级增加 0.1 个百分点，集中配置在 `fee_level`。订单按下单时的费率扣商家手续费，买家不额外支付手续费。
- 金额使用整数分。付款进入托管；发货满 7 天未确认收货则定时结算。手续费按成交额四舍五入到分。积分折扣由平台模拟补贴，商家按成交额减手续费到账。
- 100 积分抵 1 元，实付每满 1 元得 1 分（每条订单取整）。消费奖励在 24 小时退货窗口结束且没有在途退货时发放。退款冲销结算和手续费，退回实付、返还抵扣积分、恢复库存，不发本单消费积分。部分库存仍可售；此前已售空的退货库存可重新送审。
- 4–5 星计为好评，未评价不纳入分母。店铺重新开放不会自动恢复商品；“允许议价”为展示属性，结算仍按当前展示价。
- 本地实验使用单实例验证码缓存和单一托管行锁。管理员才能读取证件。请勿直接将系统暴露到公网或录入真实证件、银行卡数据。

## 目录

| 路径 | 说明 |
| --- | --- |
| `backend/src/main/java/edu/campus/market` | Entity → Mapper（DAO）→ Service → Controller；DTO、统一响应、AOP 和异常处理在 web 包 |
| `frontend/src/views` | 商城、注册登录、购物车、订单、个人中心、商家和管理员页面 |
| `sql/schema.sql` | MySQL 建表、外键、索引、费率和托管账户 |
| `docs/API.md` | REST 契约及状态机 |
| `docs/DELIVERY.md` | SDLC、角色分工、估时及回归命令 |
