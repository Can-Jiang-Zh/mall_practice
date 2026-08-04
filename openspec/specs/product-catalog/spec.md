# product-catalog Specification

## Purpose

面向游客的只读商品目录能力：让任何未登录用户都能浏览分页的商品列表、按名称模糊搜索与排序、按分类筛选，并查看单个商品的完整详情。它定义了商品对普通用户可见性、库存可售状态、边界数据（无图、售罄、价格）与前端加载三态的可观察行为，是购物闭环的第一环。

> 端点约定：以下所有端点均以 `/api` 为前缀（`GET /api/products`、`GET /api/products/{id}`、`GET /api/categories`），由前端 Vite 代理同源转发。

## Requirements

### Requirement: 商品列表分页浏览

系统 SHALL 提供 `GET /api/products` 端点，以分页方式返回上架商品。分页对外契约采用 **1-based**：请求参数 `page` 从 1 开始，`size` 为每页数量；当二者缺省时系统 SHALL 使用默认值（`page=1`，`size` 取固定默认值）。响应体 SHALL 包含当前页数据数组以及 `page`、`size`、`total`、`totalPages` 元信息。当请求的 `page` 超出总页数时，系统 SHALL 返回 HTTP 200 与空数据数组，而非错误。

#### Scenario: 首次请求返回第一页

- **WHEN** 游客不带任何分页参数请求 `GET /api/products`
- **THEN** 系统返回 HTTP 200，`page` 为 1，数据数组不超过默认 `size` 条，且响应包含 `total` 与 `totalPages`

#### Scenario: 指定页码与每页数量

- **WHEN** 游客请求 `GET /api/products?page=2&size=10`
- **THEN** 系统返回 HTTP 200，`page` 为 2、`size` 为 10，数据为第 11 至第 20 条上架商品

#### Scenario: 分页越界返回空页

- **WHEN** 游客请求的 `page` 大于 `totalPages`
- **THEN** 系统返回 HTTP 200，数据数组为空，`total` 与 `totalPages` 仍反映真实总量，且不返回错误

### Requirement: 按名称模糊搜索商品

系统 SHALL 支持通过查询参数 `keyword` 对**商品名称**进行大小写不敏感的模糊匹配（子串包含）。匹配范围仅限名称，不包含描述或其他字段。系统 SHALL 在匹配前对关键词做首尾空白裁剪；当 `keyword` 缺省、为空串或裁剪后为空时，系统 SHALL 视为不施加名称过滤并返回全部上架商品。搜索无匹配时 SHALL 返回空的成功结果，而非 404。

#### Scenario: 关键词匹配部分名称

- **WHEN** 存在名称包含「手机」的上架商品，游客请求 `GET /api/products?keyword=手机`
- **THEN** 系统返回 HTTP 200，且结果仅包含名称含「手机」的上架商品

#### Scenario: 匹配大小写不敏感

- **WHEN** 存在名称为「iPhone」的上架商品，游客请求 `GET /api/products?keyword=iphone`
- **THEN** 系统返回 HTTP 200，且结果包含「iPhone」

#### Scenario: 空白关键词不过滤

- **WHEN** 游客请求 `GET /api/products?keyword=%20%20`（仅空白）
- **THEN** 系统返回 HTTP 200，结果等同于不带 `keyword` 的全部上架商品

#### Scenario: 无匹配返回空结果

- **WHEN** 游客以一个不匹配任何商品名称的关键词请求 `GET /api/products`
- **THEN** 系统返回 HTTP 200，数据数组为空，且不返回 404

### Requirement: 商品列表排序

系统 SHALL 支持通过查询参数 `sort` 从固定白名单中选择单字段排序，白名单为：`default`（按上架/创建时间倒序）、`priceAsc`（价格升序）、`priceDesc`（价格降序）。当 `sort` 缺省或取白名单之外的值时，系统 SHALL 回退为 `default` 排序。系统 SHALL NOT 支持任意字段排序或多字段组合排序。

#### Scenario: 默认按时间倒序

- **WHEN** 游客不带 `sort` 参数请求 `GET /api/products`
- **THEN** 系统返回 HTTP 200，商品按创建时间从新到旧排列

#### Scenario: 按价格升序

- **WHEN** 游客请求 `GET /api/products?sort=priceAsc`
- **THEN** 系统返回 HTTP 200，商品按价格从低到高排列

#### Scenario: 非法排序值回退默认

- **WHEN** 游客请求 `GET /api/products?sort=stockDesc`（白名单之外）
- **THEN** 系统返回 HTTP 200，结果按 `default`（时间倒序）排列，且不返回错误

### Requirement: 列表仅展示上架商品

系统 SHALL 在 `GET /api/products` 的结果中仅包含状态为上架（ACTIVE）的商品；下架（INACTIVE）商品 SHALL NOT 出现在任何分页、搜索或排序结果中，`total` 也 SHALL NOT 计入下架商品。

#### Scenario: 下架商品不出现在列表

- **WHEN** 目录中同时存在上架与下架商品，游客请求 `GET /api/products`
- **THEN** 返回结果只包含上架商品，`total` 仅统计上架商品数量

### Requirement: 查看商品详情

系统 SHALL 提供 `GET /api/products/{id}` 端点返回单个上架商品的完整信息，字段 SHALL 包含 id、名称、描述、价格、图片地址（可为空）、精确库存数量、所属分类与创建时间。当商品不存在，或该商品处于下架状态时，系统对普通用户 SHALL 返回 HTTP 404，且 SHALL NOT 透露该商品是否曾经存在。错误响应 SHALL 采用 RFC 7807 风格的结构化错误体。

当路径中的 `id` 为**非法格式**（非数字、含小数点、或超出 64 位有符号整数可表示范围）时，系统 SHALL 返回与「商品不存在」**一致**的 RFC 7807 风格 HTTP 404，SHALL NOT 返回框架默认错误页或 5xx，且同样 SHALL NOT 透露该商品是否曾经存在。

#### Scenario: 成功返回上架商品详情

- **WHEN** 游客请求一个存在且上架商品的 `GET /api/products/{id}`
- **THEN** 系统返回 HTTP 200，响应包含名称、描述、价格、精确库存、所属分类与创建时间

#### Scenario: 商品不存在返回 404

- **WHEN** 游客请求一个不存在的商品 id
- **THEN** 系统返回 HTTP 404，响应体为 RFC 7807 风格结构化错误

#### Scenario: 下架商品对普通用户返回 404

- **WHEN** 游客请求一个处于下架状态的商品 id
- **THEN** 系统返回 HTTP 404，且响应不透露该商品的存在或下架事实

#### Scenario: 非数字 id 返回结构化 404

- **WHEN** 游客请求 `GET /api/products/abc`（id 非数字）
- **THEN** 系统返回 HTTP 404，响应体为与「商品不存在」一致的 RFC 7807 风格结构化错误，而非 400/500 或框架默认错误页

#### Scenario: 超出数值范围的 id 返回结构化 404

- **WHEN** 游客请求 `GET /api/products/99999999999999999999`（超出 64 位整数范围）
- **THEN** 系统返回 HTTP 404，响应体为 RFC 7807 风格结构化错误，且不透露商品是否存在

### Requirement: 商品详情页导航健壮性

前端商品详情页 SHALL 在「商品之间导航」「非法路由参数」「并发请求」三类场景下保持正确、可预期的展示行为。

- 当路由从一个商品详情切换到另一个商品详情（路径参数 `id` 发生变化）时，页面 SHALL 重新加载并展示目标商品，SHALL NOT 沿用上一个商品的数据。
- 当路由参数不是有效的商品标识（非正整数、`NaN` 等）时，前端 SHALL 直接呈现「不存在」态，且 SHALL NOT 向后端发起详情请求。
- 当用户在短时间内连续切换多个商品、导致多个详情请求并发时，页面 SHALL 最终展示**最后一次请求**对应的商品，SHALL NOT 因先发请求的响应较晚到达而覆盖后发请求的结果。

#### Scenario: 商品间导航刷新为新商品

- **WHEN** 用户处于商品 A 的详情页，通过站内导航跳转到商品 B 的详情（路径参数由 A 变为 B）
- **THEN** 页面重新加载并展示商品 B 的信息，不再显示商品 A 的内容

#### Scenario: 非法路由参数直接判定不存在

- **WHEN** 用户访问路由参数不是有效商品标识的详情页（如 `/products/abc` 或 `/products/-1`）
- **THEN** 前端直接显示「不存在」态，且不向后端发起详情请求

#### Scenario: 并发切换以最后请求为准

- **WHEN** 用户在短时间内从商品 A 快速切换到商品 B，且商品 A 的详情响应晚于商品 B 到达
- **THEN** 页面最终展示商品 B，SHALL NOT 被后到达的商品 A 响应覆盖

### Requirement: 浏览商品分类

系统 SHALL 提供 `GET /api/categories` 端点返回全部扁平分类，每个分类 SHALL 至少包含 id 与名称，供前端作为筛选下拉使用。当没有任何分类时 SHALL 返回 HTTP 200 与空数组。系统 SHALL 支持在 `GET /api/products` 上通过 `categoryId` 参数按分类筛选，仅返回该分类下的上架商品。

#### Scenario: 返回全部分类

- **WHEN** 游客请求 `GET /api/categories`
- **THEN** 系统返回 HTTP 200，包含全部分类及其 id 与名称

#### Scenario: 按分类筛选商品

- **WHEN** 游客请求 `GET /api/products?categoryId={id}`
- **THEN** 系统返回 HTTP 200，结果仅包含该分类下的上架商品

#### Scenario: 无分类返回空数组

- **WHEN** 目录中尚无任何分类，游客请求 `GET /api/categories`
- **THEN** 系统返回 HTTP 200 与空数组，而非错误

### Requirement: 库存可售状态展示

系统 SHALL 在商品列表中以布尔字段 `inStock` 表达商品是否有货（库存大于 0 为 `true`，等于 0 为 `false`），列表 SHALL NOT 暴露精确库存数字；商品详情则 SHALL 返回精确库存数量。库存为 0 的上架商品 SHALL 仍然出现在列表与详情中（视为「售罄可见但不可购买」），SHALL NOT 因售罄而被隐藏。

#### Scenario: 有货商品列表标记为有货

- **WHEN** 某上架商品库存大于 0，出现在 `GET /api/products` 结果中
- **THEN** 该商品的 `inStock` 为 `true`，且列表不包含精确库存数字

#### Scenario: 售罄商品仍可见但标记缺货

- **WHEN** 某上架商品库存为 0
- **THEN** 该商品仍出现在 `GET /api/products` 结果中，`inStock` 为 `false`；其详情返回精确库存 0

### Requirement: 缺失图片的商品展示

系统 SHALL 允许商品没有图片，此时列表与详情的图片地址字段 SHALL 返回 `null` 而非报错。前端在图片地址为空时 SHALL 显示占位图，保证卡片与详情布局不破坏。当图片地址**非空但对应图片资源加载失败**时，前端 SHALL 同样回退到统一占位图，SHALL NOT 呈现浏览器默认裂图。

#### Scenario: 无图商品返回空图片地址

- **WHEN** 某上架商品没有配置图片
- **THEN** 其列表与详情的图片地址字段为 `null`，接口返回 HTTP 200

#### Scenario: 前端为无图商品显示占位图

- **WHEN** 前端渲染一个图片地址为 `null` 的商品
- **THEN** 前端显示统一占位图，页面布局保持正常

#### Scenario: 图片加载失败回退占位图

- **WHEN** 前端渲染一个图片地址非空、但该图片资源加载失败（如链接失效）的商品详情
- **THEN** 前端回退显示统一占位图，页面布局保持正常，不出现浏览器默认裂图

### Requirement: 商品价格表示

系统 SHALL 以两位小数、单一币种（人民币）表示商品价格。系统 SHALL 保证目录中对普通用户可见的商品价格恒大于 0（价格为 0 或负数被视为非法数据，由数据写入侧保证，不会出现在只读目录中）。

#### Scenario: 价格以两位小数返回

- **WHEN** 游客获取任一商品的列表项或详情
- **THEN** 价格以两位小数的金额呈现（如 `99.00`）

### Requirement: 商品目录页的加载、空与错误状态

前端商品目录页 SHALL 明确区分四种用户可见状态：加载中、加载失败、目录为空、筛选无结果，并各自提供对应反馈。加载中 SHALL 显示加载指示；加载失败 SHALL 显示错误信息并提供重试入口；当目录本身没有任何商品时 SHALL 显示「暂无商品」空态；当因搜索或筛选导致结果为空（但目录非空）时 SHALL 显示「没有找到匹配的商品」并提供清除筛选的入口。

#### Scenario: 数据加载中显示加载态

- **WHEN** 商品列表请求正在进行中
- **THEN** 前端显示加载指示，不显示错误或空态

#### Scenario: 请求失败显示错误与重试

- **WHEN** 商品列表请求失败（如网络或服务端错误）
- **THEN** 前端显示错误提示并提供「重试」入口，点击后重新发起请求

#### Scenario: 目录为空显示暂无商品

- **WHEN** 目录中没有任何上架商品，列表请求成功返回空结果
- **THEN** 前端显示「暂无商品」空态

#### Scenario: 筛选无结果显示未找到并可清除筛选

- **WHEN** 游客设置了搜索关键词或分类筛选且结果为空，而目录本身非空
- **THEN** 前端显示「没有找到匹配的商品」，并提供清除筛选的入口
