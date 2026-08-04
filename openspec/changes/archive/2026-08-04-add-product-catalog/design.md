## Context

见 `proposal.md`（Why）与 `specs/product-catalog/spec.md`（需求与场景），及边界依据 `docs/mvp-decisions.md` §10。

约束现状：
- Bootstrap 已提供后端分层骨架（`interfaces / application / domain / infrastructure`）、`http.ts` + Pinia + Vue Router 的前端骨架，以及 Flyway 迁移链（当前止于 `V1__baseline.sql`，无业务表）。
- 前端已有 `health` 的三态范式（store 持有 `loading/error/data`，视图 `v-if` 链 + 重试按钮），本能力沿用同一模式。
- 本能力**只读**：数据全部由 Flyway seed 提供，无任何写接口；上下架 / 改价 / 改库存留给后续 `admin-product-management`。

## Goals / Non-Goals

**Goals:**
- 落地 catalog 的三个只读端点（`GET /api/products`、`GET /api/products/{id}`、`GET /api/categories`）及其 DTO 契约。
- 确定 `category` / `product` 的数据模型与 Flyway `V2` 迁移 + seed（含边界样本）。
- 明确 1-based 对外分页与 Spring Data 0-based 之间的转换边界。
- 明确列表 `inStock` 布尔与详情精确库存的推导来源，以及下架商品 404 的可见性语义。

**Non-Goals（设计层边界，非重复 proposal 范围）:**
- 不引入缓存、二级索引调优或搜索引擎；模糊匹配用数据库 `ILIKE`。
- 不做游标分页（keyset），采用 offset 分页即可满足学习规模。
- 不设计上下架状态机（仅一个静态 `status` 列 + seed 赋值）。
- 不设计加购 / 详情页交互之外的前端能力（加购入口在本能力仅为「禁用占位」）。

## Decisions

### D1. 数据模型：分类独立建表

`category(id, name, created_at)` 独立表；`product.category_id` 外键引用。备选：把分类作为 `product` 上的字符串列。选独立表的理由：换来干净的 `GET /api/categories` 契约、引用完整性、以及后续 `admin` 改名一处生效；成本仅一张两列表。

`product` 关键列：

```
product
  id           BIGINT  自增主键
  name         VARCHAR NOT NULL
  description  TEXT    NULL         仅详情返回
  price        NUMERIC(12,2) NOT NULL CHECK (price > 0)
  image_url    VARCHAR NULL         无图 → NULL → 前端占位图
  stock        INT     NOT NULL CHECK (stock >= 0)
  status       VARCHAR NOT NULL     'ACTIVE' | 'INACTIVE'（本能力只读，仅用于可见性过滤）
  category_id  BIGINT  NOT NULL FK → category(id)
  created_at   TIMESTAMPTZ NOT NULL 默认 now()（UTC 存储，用于默认排序）
```

- 主键用 `BIGINT` 自增而非 UUID：学习项目规模小，自增更直观、便于 seed 与排序。
- `price` 用 `NUMERIC(12,2)`（对应 Java `BigDecimal` scale=2），单一币种人民币；`CHECK (price > 0)` 把「价格 > 0」不变量下沉到数据库。
- `status` 用字符串枚举而非布尔：为 `admin` 未来可能的状态扩展留出空间，当前只用到 ACTIVE/INACTIVE 两值。

### D2. 分页：对外 1-based，内部 Spring Data 0-based

对外契约 `page` 从 1 起（对齐 Element Plus 分页组件），在 application/interfaces 边界转换为 Spring Data `PageRequest.of(page - 1, size)`。备选：全链路 0-based（省转换但契约不直观）。选 1-based 的理由：PC 电商 UI 与 API 使用者更直观，转换点集中在唯一入口，风险可控。

- 缺省：`page=1`、`size=` 固定默认（如 12，适配 PC 网格）；对 `size` 设上限防滥用。
- 越界：`page > totalPages` 时 Spring Data 天然返回空 `content`，直接映射为空数据数组 + 真实 `total/totalPages`，不额外报错（对应 spec 场景）。
- 响应统一封装 `{ items, page, size, total, totalPages }`。

### D3. 过滤与排序：单一查询方法 + 白名单排序

列表查询在持久化层用一个可选条件查询承载 `keyword`（名称 `ILIKE '%kw%'`）、`categoryId`、以及隐含的 `status = ACTIVE`。`keyword` 在进入查询前 trim，空则不加名称条件。

排序不接受任意字段：在 application 层把白名单 `sort ∈ {default, priceAsc, priceDesc}` 映射为固定的 `Sort` 对象，非白名单值回退 `default`（`created_at DESC`）。理由：防止排序字段注入与内部列暴露，符合 spec「白名单单字段」。

### D4. 可见性与 404 语义

`status = ACTIVE` 是列表与详情的统一可见性前提：
- 列表查询恒带 `status = ACTIVE`，下架商品不出现、不计入 `total`。
- 详情按 id 查询后，若不存在**或** `status = INACTIVE`，一律返回 404，走同一错误路径，不区分「不存在」与「已下架」，避免透露存在性（对应 spec 场景）。

错误响应采用 RFC 7807 风格结构化体（`type/title/status/detail`），由后端统一异常处理产出。

### D5. 库存暴露：列表布尔，详情数字

`inStock = (stock > 0)` 在映射为列表 DTO 时派生，列表 DTO **不含** `stock` 原始值；详情 DTO 含精确 `stock`。售罄（stock=0）不影响可见性，仅使 `inStock=false`。理由：列表少泄露库存明细，详情满足后续加购校验的展示需要。

### D6. 后端分层与 DTO 边界

- `domain`：`Product`、`Category` 领域模型与不变量（价格>0、库存≥0）。
- `infrastructure`：JPA 实体 + Repository（Spring Data 派生查询 / `@Query`），承载分页与条件过滤。
- `application`：catalog 服务，处理 1-based↔0-based 转换、排序白名单映射、`ACTIVE` 过滤、领域→DTO 组装、事务（只读 `@Transactional(readOnly=true)`）。
- `interfaces`：REST controller，仅暴露 DTO（`ProductSummaryDto` / `ProductDetailDto` / `CategoryDto` / `PageDto`），不暴露 JPA 实体；构造器注入。

### D7. 前端分层与三态

- `services/catalog.service.ts`：封装三个端点调用，组件不直接调 API。
- `types/catalog.ts`：共享类型（`ProductSummary` / `ProductDetail` / `Category` / `Page<T>` / `SortOption`）。
- `stores/catalog.ts`：Pinia store 承载 `loading/error/items/page/...`，沿用 `health` store 的 try/catch/finally 三态写法。
- 视图：目录页（网格 + Element Plus 分页器 + 搜索框 + 排序下拉 + 分类下拉）与详情页；空态区分「目录空」与「筛选无结果（+清除筛选）」；错误态提供重试。
- 分页器为 1-based，直接对上后端契约，无需前端换算。

### D8. Flyway V2 迁移 + Seed

单个 `V2__product_catalog.sql`：建 `category`、`product` 表与约束/外键/索引（`product(status)`、`product(category_id)`、`product(name)` 便于过滤），随后 `INSERT` seed 数据。Seed 必须覆盖 spec 边界场景：至少各若干条 —— 有货、售罄（stock=0）、无图（image_url NULL）、下架（status=INACTIVE），并覆盖多个分类以验证筛选与排序。

## Risks / Trade-offs

- **[offset 分页在深翻页时性能下降]** → 学习项目数据量小，可接受；未来量大再迁 keyset，属独立 Change，不影响当前契约。
- **[`ILIKE '%kw%'` 前缀通配符无法命中普通 B-Tree 索引]** → 数据量小可接受；`name` 索引主要服务精确/前缀场景，全表扫描在 seed 规模下无感。
- **[1-based↔0-based 转换易出「差一」错]** → 转换只允许发生在唯一入口（application/interfaces 边界），并用测试覆盖 `page=1`、越界、边界页三种场景。
- **[404 合并「不存在/已下架」可能给排障带来歧义]** → 这是有意的可见性设计（不透露存在性）；服务端日志可记录真实原因，对外响应保持一致。
- **[seed 数据与未来 admin 写接口的所有权冲突]** → 明确 seed 是 catalog 的临时数据来源，`admin-product-management` 落地后由其写接口接管；届时以新 Change 处理迁移，不在本能力预留。

## Migration Plan

1. 新增 `V2__product_catalog.sql`：建表 + 约束 + 索引 + seed；Flyway 在应用启动或 Testcontainers 集成测试时自动执行。
2. 回滚策略：Flyway 采用前滚模型，不写 down 脚本；开发/测试环境如需重置，重建数据库容器（`docker-compose down -v` 后重启）即可，MVP 阶段可接受。
3. 无数据迁移风险：`V2` 是首个业务表，纯新增，不改动既有表或数据。

## Open Questions

- 默认每页 `size`（建议 12）与 `size` 上限的具体数值，以及排序下拉/搜索防抖等纯 UI 细节，可在 tasks/实现阶段定稿，不影响 specs、数据模型或任务拆分。
