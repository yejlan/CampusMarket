# REST API

统一前缀 `/api`。成功返回 `{"success":true,"data":{…},"message":null}`；失败返回 `success=false`、`data=null` 及中文 `message`。创建用 201，读取及更新用 200；400 参数错误、401 未登录或凭证错误、403 未审核/角色或购买受限、404 不存在、409 状态冲突、413 图片太大。图片读取成功返回 JPEG 流。受保护接口使用 `Authorization: Bearer <token>`。

| 用途 | 资源 |
| --- | --- |
| 验证码、注册、登录 | POST /captchas、/registrations、/sessions；DELETE /sessions/current |
| 公开浏览 | GET /products?term=&sort=&page=&shop=、/products/{id}、/shops/{id}、/banners、/images/{key} |
| 个人钱包 | GET /me、/me/ledger |
| 图片上传 | POST /images，multipart 字段 image（商家或管理员） |
| 购物车 | GET /cart/items；PUT 或 DELETE /cart/items/{productId} |
| 订单 | POST /orders；GET /orders?filter=returns；PUT /orders/{id}/shipment（商家）、/orders/{id}/receipt（买家） |
| 退货 | POST /orders/{id}/return；PUT /orders/{id}/return/decision（商家）、/orders/{id}/return/shipment（买家）、/orders/{id}/return/receipt（商家） |
| 评价 | POST /orders/{id}/reviews；GET /buyers/{id}/rating（商家或管理员） |
| 商家商品 | GET 或 POST /merchant/products；PUT /merchant/products/{id}/submission、/merchant/products/{id}/delisting |
| 黑名单 | GET /blocks；PUT 或 DELETE /blocks/{buyerId}（商家仅管理本店） |
| 用户管理 | GET /admin/members；PUT 或 DELETE /admin/members/{id}；PUT /admin/members/{id}/approval；GET /admin/members/{id}/documents/{kind}；POST /admin/members/{id}/recharges |
| 商品审核 | GET /admin/products；PUT /admin/products/{id}/approval |
| 财务 / 商家处罚 | GET /admin/account、/admin/fees、/admin/merchants/{id}/metrics；PUT /admin/merchants/{id}/level、/admin/merchants/{id}/ban、/admin/merchants/{id}/closure |
| 轮播维护 | GET 或 POST /admin/banners；PUT 或 DELETE /admin/banners/{id} |

- 注册 multipart 中 `registration` 为 application/json；商家还需提交 `license` 和 `identity`。验证码返回挑战 ID 与 PNG data URL，3 分钟有效，尝试后销毁。
- 搜索排序值为 `recent`、`priceAsc`、`priceDesc`、`sales`、`rating`；每页 24 条。购物车 PUT 设置数量。`POST /api/orders` 请求体示例：`{"points":100,"productIds":[12,15]}`。必须提交非空且无重复的商品 ID 列表，只能选择本人购物车中的商品。所选商品按商品行拆单，共用 `batchId`，未选商品留在购物车。
- 商品状态：`DRAFT → PENDING → PUBLISHED → LOCKED → COMPLETED`，另有审核拒绝、下架及退货库存。多库存商品在库存为零时锁定。
- 订单状态：`PAID → SHIPPED → COMPLETED`；可进入 `RETURN_REQUESTED → RETURN_APPROVED → RETURN_SHIPPED → RETURNED`，或由商家拒绝为 `RETURN_REJECTED`。评价按订单和类别唯一，商家的评价请求可指定 `type=PURCHASE` 或 `type=RETURN`。
