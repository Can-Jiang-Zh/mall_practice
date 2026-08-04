## Context

动机与范围见 `proposal.md`。本设计只覆盖「详情边界补洞」的实现取舍，不重述需求（见 `specs/product-catalog/spec.md`）。

现状约束（现有代码）：

- 后端 `GET /api/products/{id}` 使用 `@PathVariable Long id`。id 无法解析为 `Long` 时，Spring 抛 `MethodArgumentTypeMismatchException`，**不经过** `CatalogExceptionHandler`（其只处理 `ProductNotFoundException`），落到框架默认错误响应。
- 前端 `ProductDetailView.vue` 仅 `onMounted(load)`，用 `Number(route.params.id)` 取 id；组件在同名路由不同参数间被复用，`onMounted` 不再触发。
- store 的 `loadDetail(id)` 直接 `await fetchProduct(id)` 写入 `detail`，无请求序号或取消机制；对 404 已能区分 `detailNotFound`。

## Goals / Non-Goals

**Goals:**

- 统一 `GET /api/products/{id}` 对非法 id 的错误契约为 RFC 7807 404，复用现有异常处理风格。
- 前端详情页在商品间导航、非法参数、并发切换下行为正确，改动局限在 `ProductDetailView.vue` 与 `stores/catalog.ts`。
- 全部行为可由现有测试栈（JUnit + MockMvc / Vitest）覆盖。

**Non-Goals:**

- 不改数据模型、不加 Flyway 迁移。
- 不改 `GET /api/products/{id}` 的成功响应结构与字段。
- 不引入全局异常处理器重构（仅在目录端点的 `@RestControllerAdvice` 内扩展）。

## Decisions

### 决策 1：非法 id 在异常处理层归一为 404，而非改 `{id}` 为 String 手工解析

**选择**：在 `CatalogExceptionHandler` 中新增对 `MethodArgumentTypeMismatchException` 的处理，返回与 `ProductNotFoundException` 完全一致的 RFC 7807 404（相同 title/detail，中性措辞）。控制器签名保持 `@PathVariable Long id` 不变。

**理由**：贴合 Spring 惯例，路径解析仍由框架完成；把「非法 id」与「不存在」在错误出口处收敛为同一响应，天然满足 spec 的「不透露存在性」——两类输入产生字节级一致的 404 体。

**替代方案**：把 `{id}` 收成 `String`、在 service 里 `Long.parseLong` 手工解析并抛 `ProductNotFoundException`。放弃原因：把解析逻辑下沉到应用层，污染 service 契约，且与框架既有能力重复。

**边界**：`MethodArgumentTypeMismatchException` 同时覆盖非数字（`abc`）、小数（`1.5`）与越界（`9999...` 触发 `NumberFormatException`，被 Spring 包装为同一异常），一个处理器即可全收口。该 advice 限定 `basePackages = com.mallpractice.interfaces.catalog`，不影响其它端点。

### 决策 2：前端非法参数在进入请求前拦截，判定规则为「正整数」

**选择**：在详情加载入口解析 `route.params.id`，仅当其为**正整数**（`Number.isInteger(n) && n > 0`）时才调用 `store.loadDetail`；否则直接置 `detailNotFound = true`，不发请求。`NaN`、`0`、负数、小数一律视为非法。

**理由**：与 spec「非法路由参数直接判定不存在，且不发请求」一致；`-1/0` 后端本会返回 404，前端提前判定可省一次无意义请求并统一「不存在」呈现。

**权衡**：前端与后端各持一份「合法 id」定义（前端正整数、后端可解析 `Long`）。二者对游客可见行为一致（都归 404/不存在），可接受；不追求单一真源，避免过度设计。

### 决策 3：导航刷新用 `watch(() => route.params.id)`，`immediate: true` 取代 `onMounted`

**选择**：以 `watch(() => route.params.id, load, { immediate: true })` 驱动加载，移除单独的 `onMounted(load)`。

**理由**：一处声明即覆盖「首次进入」与「参数变化」两种触发，避免组件复用时漏加载。相比 `onBeforeRouteUpdate` 更集中，且 `immediate` 天然处理首挂载。

**替代方案**：`onBeforeRouteUpdate` 守卫。放弃原因：需与 `onMounted` 两处协作，易漏边界；`watch` 单点更直观。

### 决策 4：竞态守卫用「请求序号」而非 AbortController

**选择**：在 `loadDetail` 内维护一个递增 `requestId`；发起前自增并记住本次值，响应回来后仅当「本次序号 === 最新序号」才写入 `detail`/状态，否则丢弃。

**理由**：满足 spec「以最后请求为准」，实现最小、无需处理取消异常分支、对 axios 无侵入。慢的先发响应到达时序号已过期，直接被忽略。

**替代方案**：`AbortController` 取消旧请求。放弃原因：需要在 service 层透传 signal 并处理 `CanceledError`，改动面更大，对本场景收益不明显。

### 决策 5：坏图兜底用 `<img @error>` 切换到占位

**选择**：给详情图 `<img>` 加 `@error` 处理：加载失败时置一个本地 `imageFailed` 标志，模板据此渲染与「无图」相同的占位块。`imageUrl` 随商品切换时重置该标志。

**理由**：纯展示层、无网络探测；与现有 `v-else` 占位分支复用同一 UI，行为一致。

## Risks / Trade-offs

- [非法 id 统一 404 可能掩盖客户端明显的请求格式错误] → 这是 spec 的有意取舍（不泄露存在性优先于 REST 语义精确性），已在 spec 与本文件记录；后台管理端若将来需要区分可另立能力。
- [前后端各自定义「合法 id」] → 对游客可见结果一致（均为不存在/404），仅内部实现分散；不做单一真源以控制范围。
- [请求序号是模块内可变状态] → 仅在 store 的 `loadDetail` 闭包内使用，单例 store 下无并发写冲突；不引入额外并发原语。
- [`watch` + `immediate` 若未来加路由 `keep-alive`] → 当前无缓存，风险不现实；如引入需复核激活钩子。

## Migration Plan

无数据迁移。纯代码改动，随分支合并生效；回滚即还原 `CatalogExceptionHandler`、`ProductDetailView.vue`、`stores/catalog.ts` 三处改动，无残留状态。
