package com.mallpractice.catalog;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 商品目录端点集成测试。用 Testcontainers 启动 PostgreSQL，加载 Flyway V2 seed，
 * 通过真实 HTTP 断言 spec 场景。seed 内容见 V2__product_catalog.sql：
 * 上架商品 6 条（含售罄 id2、无图 id3），下架商品 2 条（id7、id8），分类 3 个。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class CatalogApiIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    private TestRestTemplate rest;

    // ---- 分页 (5.1) ------------------------------------------------------

    @Test
    void listReturnsFirstPageWithMetaByDefault() {
        JsonNode body = getJson("/api/products");

        assertThat(body.get("page").asInt()).isEqualTo(1);
        assertThat(body.get("total").asLong()).isEqualTo(6); // 仅上架
        assertThat(body.get("items").size()).isEqualTo(6);
        assertThat(body.has("size")).isTrue();
        assertThat(body.has("totalPages")).isTrue();
    }

    @Test
    void listRespectsPageAndSize() {
        JsonNode page2 = getJson("/api/products?page=2&size=4");

        assertThat(page2.get("page").asInt()).isEqualTo(2);
        assertThat(page2.get("size").asInt()).isEqualTo(4);
        assertThat(page2.get("total").asLong()).isEqualTo(6);
        assertThat(page2.get("totalPages").asInt()).isEqualTo(2);
        assertThat(page2.get("items").size()).isEqualTo(2); // 第二页剩 2 条
    }

    @Test
    void listReturnsEmptyPageWhenBeyondRange() {
        JsonNode body = getJson("/api/products?page=99");

        assertThat(body.get("items").size()).isZero();
        assertThat(body.get("total").asLong()).isEqualTo(6); // total 仍为真实总量
    }

    // ---- 搜索 (5.2) ------------------------------------------------------

    @Test
    void searchMatchesNameSubstringAndExcludesInactive() {
        // 名称含“手机”的上架商品仅“小米手机”；“旧款功能手机”为下架，须排除
        JsonNode body = getJson("/api/products?keyword=手机");

        assertThat(body.get("items").size()).isEqualTo(1);
        assertThat(body.get("items").get(0).get("name").asText()).isEqualTo("小米手机");
    }

    @Test
    void searchIsCaseInsensitive() {
        JsonNode body = getJson("/api/products?keyword=iphone");

        assertThat(body.get("items").size()).isEqualTo(1);
        assertThat(body.get("items").get(0).get("name").asText()).isEqualTo("iPhone 15");
    }

    @Test
    void blankKeywordDoesNotFilter() {
        // 用 URI 变量展开传入真实空白，交由框架一次性正确编码
        ResponseEntity<String> resp = rest.getForEntity("/api/products?keyword={kw}", String.class, "   ");

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(parse(resp.getBody()).get("total").asLong()).isEqualTo(6);
    }

    @Test
    void searchWithNoMatchReturnsEmptySuccess() {
        ResponseEntity<String> resp = rest.getForEntity("/api/products?keyword=不存在的商品XYZ", String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(parse(resp.getBody()).get("items").size()).isZero();
    }

    // ---- 排序 (5.3) ------------------------------------------------------

    @Test
    void sortByPriceAscOrdersCheapestFirst() {
        JsonNode body = getJson("/api/products?sort=priceAsc");

        // 最低价上架商品为“OpenSpec 实战” 89.00
        assertThat(body.get("items").get(0).get("name").asText()).isEqualTo("OpenSpec 实战");
    }

    @Test
    void invalidSortFallsBackToDefault() {
        ResponseEntity<String> resp = rest.getForEntity("/api/products?sort=stockDesc", String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        // 默认按 createdAt 倒序，最新上架为“OpenSpec 实战”(2026-01-15)
        assertThat(parse(resp.getBody()).get("items").get(0).get("name").asText()).isEqualTo("OpenSpec 实战");
    }

    // ---- 可见性 (5.4) ----------------------------------------------------

    @Test
    void listExcludesInactiveProducts() {
        JsonNode body = getJson("/api/products?size=100");

        assertThat(body.get("total").asLong()).isEqualTo(6);
        body.get("items").forEach(item ->
                assertThat(item.get("name").asText()).doesNotContain("旧款", "停售"));
    }

    // ---- 详情 (5.5) ------------------------------------------------------

    @Test
    void detailReturnsActiveProduct() {
        JsonNode body = getJson("/api/products/1");

        assertThat(body.get("name").asText()).isEqualTo("iPhone 15");
        assertThat(body.get("stock").asInt()).isEqualTo(10);
        assertThat(body.get("description").asText()).isNotBlank();
        assertThat(body.get("categoryName").asText()).isEqualTo("手机数码");
        // 详情须返回创建时间（spec：详情字段包含创建时间）
        assertThat(body.hasNonNull("createdAt")).isTrue();
    }

    @Test
    void priceIsSerializedWithTwoDecimals() {
        // spec：价格以两位小数呈现（如 89.00）——断言原始 JSON 保留 scale=2
        ResponseEntity<String> resp = rest.getForEntity("/api/products/6", String.class); // OpenSpec 实战 89.00

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).contains("\"price\":89.00");
    }

    @Test
    void detailReturns404ForMissingProduct() {
        ResponseEntity<String> resp = rest.getForEntity("/api/products/999999", String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        // RFC 7807 结构化错误体
        assertThat(parse(resp.getBody()).get("title").asText()).isEqualTo("Product Not Found");
    }

    @Test
    void detailReturns404ForInactiveProductWithoutRevealingExistence() {
        ResponseEntity<String> resp = rest.getForEntity("/api/products/7", String.class); // 下架商品

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        String detail = parse(resp.getBody()).get("detail").asText();
        assertThat(detail).doesNotContain("下架", "inactive", "INACTIVE"); // 不透露已下架事实
    }

    @Test
    void detailReturns404ForNonNumericId() {
        ResponseEntity<String> resp = rest.getForEntity("/api/products/abc", String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode body = parse(resp.getBody());
        assertThat(body.get("title").asText()).isEqualTo("Product Not Found"); // RFC 7807 结构
        assertThat(body.get("status").asInt()).isEqualTo(404);
    }

    @Test
    void detailReturns404ForOverflowId() {
        // 超出 64 位有符号整数范围
        ResponseEntity<String> resp = rest.getForEntity("/api/products/99999999999999999999", String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode body = parse(resp.getBody());
        assertThat(body.get("title").asText()).isEqualTo("Product Not Found");
        assertThat(body.get("status").asInt()).isEqualTo(404);
    }

    @Test
    void illegalIdAndMissingIdReturnIdenticalBodyWithoutRevealingExistence() {
        // 非法 id 与不存在 id 的 404 响应体一致，不透露商品是否存在
        JsonNode illegal = parse(rest.getForEntity("/api/products/abc", String.class).getBody());
        JsonNode missing = parse(rest.getForEntity("/api/products/999999", String.class).getBody());

        assertThat(illegal.get("title").asText()).isEqualTo(missing.get("title").asText());
        assertThat(illegal.get("detail").asText()).isEqualTo(missing.get("detail").asText());
        assertThat(illegal.get("status").asInt()).isEqualTo(missing.get("status").asInt());
    }

    // ---- 库存 / 分类 / 无图 (5.6) ----------------------------------------

    @Test
    void soldOutProductStaysVisibleAndMarkedOutOfStock() {
        JsonNode list = getJson("/api/products?size=100");
        JsonNode xiaomi = findByName(list, "小米手机");

        assertThat(xiaomi).isNotNull();
        assertThat(xiaomi.get("inStock").asBoolean()).isFalse();
        assertThat(xiaomi.has("stock")).isFalse(); // 列表不暴露精确库存

        // 详情返回精确库存 0
        JsonNode detail = getJson("/api/products/2");
        assertThat(detail.get("stock").asInt()).isZero();
        assertThat(detail.get("inStock").asBoolean()).isFalse();
    }

    @Test
    void inStockProductMarkedTrueAndListHidesRawStock() {
        JsonNode iphone = findByName(getJson("/api/products?size=100"), "iPhone 15");

        assertThat(iphone.get("inStock").asBoolean()).isTrue();
        assertThat(iphone.has("stock")).isFalse();
    }

    @Test
    void productWithoutImageReturnsNullImageUrl() {
        JsonNode detail = getJson("/api/products/3"); // 机械键盘，无图

        assertThat(detail.get("imageUrl").isNull()).isTrue();
    }

    @Test
    void filterByCategoryReturnsOnlyThatCategory() {
        JsonNode body = getJson("/api/products?categoryId=2&size=100"); // 家用电器

        assertThat(body.get("total").asLong()).isEqualTo(2);
        body.get("items").forEach(item ->
                assertThat(item.get("categoryName").asText()).isEqualTo("家用电器"));
    }

    @Test
    void categoriesReturnsAllCategories() {
        ResponseEntity<String> resp = rest.getForEntity("/api/categories", String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(parse(resp.getBody()).size()).isEqualTo(3);
    }

    // ---- helpers ---------------------------------------------------------

    private JsonNode getJson(String path) {
        ResponseEntity<String> resp = rest.getForEntity(path, String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        return parse(resp.getBody());
    }

    private static JsonNode parse(String body) {
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().readTree(body);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static JsonNode findByName(JsonNode listBody, String name) {
        for (JsonNode item : listBody.get("items")) {
            if (name.equals(item.get("name").asText())) {
                return item;
            }
        }
        return null;
    }
}
