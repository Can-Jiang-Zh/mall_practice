## Why

`product-catalog` 已经交付了「查看商品详情」的主路径，但探索现有实现时发现若干**已可复现的边界缺陷**：非法格式的商品 id 不会走结构化 404、详情页在商品之间导航时不刷新、非法路由参数会发出无意义请求、快速切换商品存在响应竞态、图片链接失效时没有占位兜底。这些都在现有需求的边界上，属于「详情已能用但不够稳」的洞，值得单独收敛为一个小而独立的 change 补齐。

## What Changes

- **后端**：为 `GET /api/products/{id}` 的**非法 id 输入**（非数字、小数、超出 `Long` 范围）补齐处理，使其返回与「商品不存在」一致的 RFC 7807 结构化 404，而非落到框架默认错误响应；同样不透露商品是否存在。
- **前端**：详情页在商品之间导航（`/products/1 → /products/2`）时 SHALL 重新加载并展示新商品，而非沿用被复用组件里的旧数据。
- **前端**：路由参数不是有效商品 id（如 `NaN`、非正整数）时 SHALL 直接呈现「不存在」态，不发起后端请求。
- **前端**：快速切换商品时 SHALL 始终展示**最后一次请求**的商品，避免先发的慢响应覆盖后发的商品。
- **前端**：商品图片地址非空但加载失败时 SHALL 回退到统一占位图，与「无图」表现一致。

非目标（本次不做）：多图/图集、商品规格参数、相关/推荐商品、评价评分、「加入购物车」接线——这些属于新能力或购物车能力，不在本次边界补洞范围内。

## Capabilities

### New Capabilities

无。本次不引入新能力，仅收敛现有 `product-catalog` 详情相关需求的边界行为。

### Modified Capabilities

- `product-catalog`：
  - 修改「查看商品详情」需求——新增非法 id 输入返回结构化 404 且不泄露存在性的场景。
  - 修改「缺失图片的商品展示」需求——将「无图占位」扩展到「图片地址非空但加载失败」也回退占位。
  - 新增详情页导航健壮性相关需求——商品间导航刷新、非法路由参数直接判定不存在、并发切换以最后请求为准。

## Impact

- **API**：不新增端点。仅澄清并收紧 `GET /api/products/{id}` 对非法 id 的错误契约（统一为 RFC 7807 404）。
- **后端代码**：`interfaces/catalog/CatalogExceptionHandler`（新增类型不匹配 / 数字越界的处理）；`ProductController` 无需改签名。
- **前端代码**：`views/ProductDetailView.vue`（监听路由参数、非法参数守卫、图片 `onerror` 兜底）；`stores/catalog.ts` 的 `loadDetail`（请求序号/竞态守卫）。
- **测试**：`catalog/CatalogApiIntegrationTest`（非法 id 用例）、`views/ProductDetailView.spec.ts`（导航刷新、NaN、坏图）、`stores/catalog.spec.ts`（竞态）。
- **数据/迁移**：无。不改 schema、不加 Flyway 迁移。
