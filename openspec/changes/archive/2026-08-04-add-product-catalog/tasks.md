## 1. 数据库迁移与 Seed（前置）

- [x] 1.1 新增 `V2__product_catalog.sql`：创建 `category` 表（id、name、created_at）
- [x] 1.2 在同一迁移中创建 `product` 表：id、name、description、price `NUMERIC(12,2) CHECK(price>0)`、image_url(可空)、stock `INT CHECK(stock>=0)`、status `VARCHAR`、category_id FK、created_at `TIMESTAMPTZ`
- [x] 1.3 添加索引：`product(status)`、`product(category_id)`、`product(name)`
- [x] 1.4 写入 seed 数据：覆盖多个分类，且包含有货、售罄(stock=0)、无图(image_url NULL)、下架(status=INACTIVE) 各若干条
- [x] 1.5 验证：启动应用或 Testcontainers 时 Flyway `V2` 迁移成功执行，表与 seed 就绪

## 2. 后端 — 领域与持久化

- [x] 2.1 在 `domain` 定义 `Product`、`Category` 模型及不变量（price>0、stock>=0、status 枚举 ACTIVE/INACTIVE）
- [x] 2.2 在 `infrastructure` 定义 `Product`、`Category` JPA 实体与映射（不对外暴露）
- [x] 2.3 实现 `CategoryRepository`：查询全部分类
- [x] 2.4 实现 `ProductRepository`：支持按 `status=ACTIVE` + 可选 `keyword`(名称 ILIKE) + 可选 `categoryId` 的分页条件查询，并支持排序
- [x] 2.5 实现按 id 查询单个 `ACTIVE` 商品（下架或不存在均返回空）

## 3. 后端 — 应用层与 DTO

- [x] 3.1 定义 DTO：`ProductSummaryDto`(含 inStock，不含 stock)、`ProductDetailDto`(含精确 stock)、`CategoryDto`、`PageDto`
- [x] 3.2 实现分页转换：对外 1-based `page` → Spring Data `PageRequest.of(page-1, size)`；处理 size 默认值与上限
- [x] 3.3 实现排序白名单映射：`{default→created_at desc, priceAsc, priceDesc}`，非白名单值回退 default
- [x] 3.4 实现 keyword trim 与空词不过滤逻辑
- [x] 3.5 实现列表服务：组装 PageDto，派生 `inStock=(stock>0)`，只读事务
- [x] 3.6 实现详情服务：命中返回 `ProductDetailDto`；未命中(不存在/下架)抛出 404 领域异常
- [x] 3.7 实现分类服务：返回全部分类（无分类时空列表）

## 4. 后端 — 接口层与错误处理

- [x] 4.1 实现 `GET /products`：接收 page/size/keyword/categoryId/sort，返回 PageDto
- [x] 4.2 实现 `GET /products/{id}`：返回详情，未命中转 404
- [x] 4.3 实现 `GET /categories`：返回分类列表
- [x] 4.4 实现统一异常处理：404 输出 RFC 7807 风格结构化错误体，不区分「不存在/已下架」
- [x] 4.5 所有端点仅暴露 DTO、构造器注入，确认不泄露 JPA 实体

## 5. 后端 — 测试

- [x] 5.1 分页测试：默认页、指定 page/size、`page` 越界返回空页且 total 正确
- [x] 5.2 搜索测试：子串匹配、大小写不敏感、空白关键词不过滤、无匹配返回空结果
- [x] 5.3 排序测试：默认时间倒序、priceAsc、非法 sort 回退默认
- [x] 5.4 可见性测试：列表排除下架商品且 total 不计入
- [x] 5.5 详情测试：上架成功、不存在→404、下架→404 且响应不透露存在性
- [x] 5.6 库存/分类测试：售罄商品仍出现在列表且 inStock=false、详情返回精确 stock；分类列表与按分类筛选；无图返回 null

## 6. 前端 — 类型与数据层

- [x] 6.1 新增 `types/catalog.ts`：`ProductSummary`、`ProductDetail`、`Category`、`Page<T>`、`SortOption`
- [x] 6.2 新增 `services/catalog.service.ts`：封装三个端点调用（组件不直接调 API）
- [x] 6.3 新增 `stores/catalog.ts`：Pinia store 承载 loading/error/items/分页/筛选，沿用 health 三态范式

## 7. 前端 — 视图与路由

- [x] 7.1 新增商品目录页：网格 + Element Plus 1-based 分页器 + 名称搜索 + 排序下拉 + 分类下拉
- [x] 7.2 实现列表三态/四态：loading 指示、error+重试、目录空态、筛选无结果空态(+清除筛选)
- [x] 7.3 无图商品显示统一占位图；售罄商品标记缺货并禁用加购入口（占位）
- [x] 7.4 新增商品详情页：完整字段展示；不存在/下架路由到 404 或错误态
- [x] 7.5 注册路由（目录页、详情页）并接入导航

## 8. 前端 — 测试

- [x] 8.1 store 测试：loading/error/data 三态流转，重试重新发起请求
- [x] 8.2 目录页测试：目录空态、筛选无结果空态(+清除筛选)、错误态+重试渲染
- [x] 8.3 组件测试：无图占位图、售罄标记与加购禁用、分页器 1-based 行为

## 9. 端到端验证

- [x] 9.1 `docker-compose up` 启动全栈，前端目录页能分页浏览 seed 商品
- [x] 9.2 手动走查 spec 边界场景：搜索、排序、越界空页、下架 404、售罄可见不可买、无图占位
- [x] 9.3 运行后端与前端全部测试并通过；`openspec validate add-product-catalog --strict` 通过
