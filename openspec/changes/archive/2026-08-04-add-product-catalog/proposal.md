## Why

Bootstrap 已经搭好双端骨架与 Flyway 迁移链，但系统还没有任何业务数据可浏览。购物闭环的第一步是「游客能看到商品」——没有可读的商品目录，后续的认证、购物车、下单都无从谈起。本 Change 交付电商的第一个业务能力：面向游客的只读商品目录（列表 + 详情 + 分类），数据由 Flyway seed 提供，暂不含任何写接口。

## What Changes

- 新增**商品分类**只读端点 `GET /api/categories`，供前端筛选下拉使用（扁平分类，独立建模）。
- 新增**商品列表**端点 `GET /api/products`，支持：
  - 分页（对外 **1-based** 契约，响应含 `page/size/total/totalPages`；越界返回空页而非报错）；
  - 按商品名称**模糊过滤**（大小写不敏感，空词=不过滤，不含描述，无全文/精确搜索）；
  - 白名单**单字段排序**：默认按上架时间倒序，另支持价格升/降；
  - **仅返回上架（ACTIVE）商品**；库存以 `inStock` 布尔暴露。
- 新增**商品详情**端点 `GET /api/products/{id}`：返回完整字段（含描述、精确库存），下架或不存在的商品对普通用户一律返回 **404**。
- 新增数据库迁移（Flyway `V2`）：`category`、`product` 两张表，含最小 `status` 可见性字段；并 seed 一批演示数据（含边界样本：无图、售罄、下架各若干）。
- 新增前端**商品目录页**：商品网格 + 分页器 + 名称搜索 + 排序 + 分类筛选，并实现 loading / error / empty（区分「目录空」与「筛选无结果」）三态；商品详情页展示完整信息，售罄标记且加购入口禁用（加购能力本身留给后续 Change）。

范围内**不含**：上下架 / 改价 / 改库存等任何写接口（留给 `admin-product-management`）；加入购物车、下单（各自独立 Change）。

## Capabilities

### New Capabilities

- `product-catalog`: 面向游客的只读商品目录能力，涵盖商品列表（分页、名称模糊过滤、白名单排序、仅上架可见）、商品详情（完整字段、下架/不存在返回 404）、分类列表，以及边界数据（无图占位、售罄可见不可买、价格不变量）的可观察行为。

### Modified Capabilities

<!-- 无。当前 openspec/specs/ 为空，本 Change 不修改任何既有能力的需求。 -->

## Impact

- **数据库**：新增 Flyway `V2` 迁移，创建 `category` 与 `product` 表并 seed 演示数据；时间列存 UTC。
- **后端**（`interfaces / application / domain / infrastructure` 分层）：新增 catalog 领域模型、JPA 持久化、分页/过滤/排序的 application 服务，以及 `products`、`categories` 的只读 REST 端点；仅暴露 DTO，不暴露 JPA 实体；404 采用 RFC 7807 风格结构化错误。构造器注入。
- **前端**：新增 catalog 的 service 模块（组件不直接调 API）、Pinia store（承载 loading/error/data 三态）、商品目录页与详情页路由，及独立的共享类型文件。
- **API 契约**：新增 `GET /api/products`、`GET /api/products/{id}`、`GET /api/categories` 三个只读端点（API-first）。
- **依赖**：无新增第三方依赖，沿用现有技术栈。
- **边界依据**：`docs/mvp-decisions.md` §10（product-catalog 探索结论 v1）。
