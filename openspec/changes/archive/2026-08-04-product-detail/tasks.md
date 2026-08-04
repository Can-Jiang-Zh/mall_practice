## 1. 后端：非法 id 归一为结构化 404

- [x] 1.1 在 `interfaces/catalog/CatalogExceptionHandler` 新增对 `MethodArgumentTypeMismatchException` 的 `@ExceptionHandler`，返回与 `ProductNotFoundException` 一致的 RFC 7807 404（相同 status/title/中性 detail，不透露存在性）
- [x] 1.2 确认 `ProductController` 的 `@PathVariable Long id` 签名保持不变（无需改动，仅核对）

## 2. 后端：验证

- [x] 2.1 在 `catalog/CatalogApiIntegrationTest` 增加用例：`GET /api/products/abc` 返回 404 且响应体为 RFC 7807 结构（`application/problem+json`）
- [x] 2.2 增加用例：`GET /api/products/99999999999999999999`（越界）返回 404 且为 RFC 7807 结构
- [x] 2.3 断言非法 id 与不存在 id 的 404 响应体一致（不泄露存在性）

## 3. 前端：详情页导航健壮性与坏图兜底

- [x] 3.1 在 `stores/catalog.ts` 的 `loadDetail` 引入递增请求序号，仅当响应对应最新序号时才写入 `detail`/状态，过期响应丢弃（竞态守卫）
- [x] 3.2 在 `views/ProductDetailView.vue` 用 `watch(() => route.params.id, load, { immediate: true })` 取代 `onMounted(load)`，使商品间导航重新加载
- [x] 3.3 在 `load` 中解析 id，仅当为正整数（`Number.isInteger(n) && n > 0`）时调用 `loadDetail`；否则直接置 `detailNotFound`，不发请求
- [x] 3.4 给详情图 `<img>` 增加 `@error` 处理：加载失败时切换到统一占位块；`imageUrl` 随商品切换时重置失败标志

## 4. 前端：验证

- [x] 4.1 在 `views/ProductDetailView.spec.ts` 增加用例：路由参数由商品 A 变为商品 B 时页面刷新为 B 的数据
- [x] 4.2 增加用例：非法路由参数（`abc`、`-1`）直接显示「不存在」态且不发起后端请求
- [x] 4.3 增加用例：图片地址非空但加载失败时回退占位、不出现裂图
- [x] 4.4 在 `stores/catalog.spec.ts` 增加用例：A、B 并发，A 响应后到达时最终 `detail` 仍为 B（以最后请求为准）

## 5. 整体验证

- [x] 5.1 运行后端测试（`backend` 下 Maven）确认全部通过
- [x] 5.2 运行前端测试（`frontend` 下 Vitest）确认全部通过
- [x] 5.3 运行 `openspec validate product-detail --strict` 确认无误
