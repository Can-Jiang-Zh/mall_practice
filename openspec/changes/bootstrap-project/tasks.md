## 1. 本地数据库环境(Docker Compose)

- [ ] 1.1 新建 `docker-compose.yml`,仅定义 `db` 服务:PostgreSQL 镜像、数据卷、
      环境变量(db=`mall`, user=`mall`, password=`mall`)、映射端口 5432(见 design D5/D8)。
- [ ] 1.2 验证:`docker compose up -d db` 后容器健康,可用客户端连上 `localhost:5432/mall`。

## 2. 后端工程骨架

- [ ] 2.1 初始化 `backend/` Maven 工程:`pom.xml`(Spring Boot 3.x 父 POM,Java 21)+
      Maven wrapper `mvnw`/`mvnw.cmd`(见 design D2)。
- [ ] 2.2 添加后端依赖:spring-boot-starter-web、spring-boot-starter-data-jpa、
      spring-boot-starter-actuator、flyway-core、postgresql 驱动;测试依赖 spring-boot-starter-test、
      testcontainers(junit-jupiter + postgresql)。**不引入 Spring Security**(见 design 非目标)。
- [ ] 2.3 建立分层包结构 `com.mallpractice` 下 `interfaces` / `application` / `domain` /
      `infrastructure`,并创建 `MallApplication.java`(`@SpringBootApplication`)。
- [ ] 2.4 配置 `application.yml`:数据源默认值对齐 compose、`spring.jpa.hibernate.ddl-auto=validate`、
      `management.endpoints.web.exposure.include=health`(见 design D3/D5/D6)。
- [ ] 2.5 验证:`./mvnw compile` 通过,`./mvnw spring-boot:run` 能启动应用并连上数据库。

## 3. 数据库迁移基线(Flyway)

- [ ] 3.1 新建 `src/main/resources/db/migration/V1__baseline.sql` 作为基线迁移
      (不含业务表,仅建立迁移链起点,见 design D6)。
- [ ] 3.2 验证:应用启动时 Flyway 成功执行 V1,`flyway_schema_history` 表出现且记录一条基线。

## 4. 后端健康检查

- [ ] 4.1 验证:应用运行时 `GET http://localhost:8080/actuator/health` 返回 200 且 `{"status":"UP"}`;
      确认未暴露 env/beans/metrics 等其他端点(见 design D3)。

## 5. 前端工程骨架

- [ ] 5.1 初始化 `frontend/` Vite + Vue 3 + TS 工程,开启 TypeScript 严格模式(`tsconfig.json`)。
- [ ] 5.2 添加前端依赖:pinia、vue-router、axios、element-plus;测试依赖 vitest(见 design D2)。
- [ ] 5.3 建立目录结构:`src/{router,stores,services,types,views,components}`,
      并在 `main.ts` 注册 Pinia / Router / Element Plus,创建 `App.vue`(见 design D1)。
- [ ] 5.4 配置 `vite.config.ts` dev proxy:将 `/actuator`(及后续 `/api`)代理到
      `http://localhost:8080`(见 design D4)。
- [ ] 5.5 实现 `services/http.ts`(axios 实例,相对路径 baseURL)、`services/health.service.ts`
      (封装 `GET /actuator/health`)与 `types/health.ts`(共享类型);组件只调 service。
- [ ] 5.6 实现 `views/HealthView.vue` 健康检查演示页,覆盖 loading / 成功 / 错误 三态,
      并接入路由。
- [ ] 5.7 验证:`npm install && npm run dev` 能启动前端(默认 5173),页面可正常渲染。

## 6. 前后端连通验证

- [ ] 6.1 验证:数据库、后端、前端均启动后,浏览器打开 HealthView 演示页,经 Vite proxy
      命中后端 `/actuator/health` 并显示 UP;断开后端时页面进入错误态。

## 7. 测试基线

- [ ] 7.1 后端集成冒烟:用 JUnit 5 + Testcontainers 启动临时 PostgreSQL,`@SpringBootTest`
      加载上下文并请求 `/actuator/health` 断言 200/UP(见 design D7)。
- [ ] 7.2 前端冒烟:用 Vitest 测试 `health.service`(mock axios)与 HealthView 三态逻辑。
- [ ] 7.3 验证:`./mvnw test`(需本机 Docker)与前端 `npm run test` 均通过。

## 8. 文档与启动说明

- [ ] 8.1 更新根 `README.md`:前置条件(Docker、Java 21、Node LTS)、启动顺序
      (起数据库 → 起后端 → 起前端)、健康检查验证方式、默认端口(5432/8080/5173)与覆盖方式。
- [ ] 8.2 验证(验收):按 README 从零执行,新开发者能启动数据库、后端与前端,
      后端健康检查可达、前端能打通后端健康检查、后端与前端基础测试均可执行。
