## 1. 本地数据库环境(Docker Compose)

- [x] 1.1 新建 `docker-compose.yml`,仅定义 `db` 服务:PostgreSQL 镜像、数据卷、
      环境变量(db=`mall`, user=`mall`, password=`mall`)、宿主端口 `"${DB_PORT:-5432}:5432"`
      (默认 5432,可用 `DB_PORT` 覆盖以避开端口冲突;见 design D5/D8)。
- [x] 1.2 验证:`docker compose config` 通过;用等价的 `postgres:16`(mall/mall)容器验证可连
      `localhost/mall`。注:本机 5432 已被无关的 `pg-local` 占用(设计已预见的端口冲突),
      故用 5433 做等价验证;在干净机器上 `docker compose up -d db` 直接可用。

## 2. 后端工程骨架

- [x] 2.1 初始化 `backend/` Maven 工程:`pom.xml`(Spring Boot 3.4.1 父 POM,Java 21)+
      Maven wrapper `mvnw`/`mvnw.cmd`(见 design D2)。
- [x] 2.2 添加后端依赖:spring-boot-starter-web、spring-boot-starter-data-jpa、
      spring-boot-starter-actuator、flyway-core(+flyway-database-postgresql)、postgresql 驱动;
      测试依赖 spring-boot-starter-test、spring-boot-testcontainers、testcontainers(junit-jupiter +
      postgresql)。**未引入 Spring Security**(见 design 非目标)。
- [x] 2.3 建立分层包结构 `com.mallpractice` 下 `interfaces` / `application` / `domain` /
      `infrastructure`(各含 package-info),并创建 `MallApplication.java`(`@SpringBootApplication`)。
- [x] 2.4 配置 `application.yml`:数据源默认值对齐 compose、`spring.jpa.hibernate.ddl-auto=validate`、
      `management.endpoints.web.exposure.include=health`(见 design D3/D5/D6)。
- [x] 2.5 验证:`./mvnw package` 编译通过;运行 jar(DB 指向本地 PostgreSQL)成功启动并连库
      (日志 `Started MallApplication`、`Tomcat started on port 8080`)。

## 3. 数据库迁移基线(Flyway)

- [x] 3.1 新建 `src/main/resources/db/migration/V1__baseline.sql` 作为基线迁移
      (不含业务表,仅建立迁移链起点,见 design D6)。
- [x] 3.2 验证:应用启动时 Flyway 执行成功——日志 `Migrating schema "public" to version "1 - baseline"`
      与 `Successfully applied 1 migration ... now at version v1`。

## 4. 后端健康检查

- [x] 4.1 验证:运行时 `GET http://localhost:8080/actuator/health` 返回 200 且 `{"status":"UP"}`;
      `GET /actuator/env` 返回 404,确认仅暴露 health(见 design D3)。

## 5. 前端工程骨架

- [x] 5.1 初始化 `frontend/` Vite + Vue 3 + TS 工程,开启 TypeScript 严格模式(`tsconfig.json`)。
- [x] 5.2 添加前端依赖:pinia、vue-router、axios、element-plus;测试依赖 vitest(见 design D2)。
- [x] 5.3 建立目录结构:`src/{router,stores,services,types,views,components}`,
      并在 `main.ts` 注册 Pinia / Router / Element Plus,创建 `App.vue`(见 design D1)。
- [x] 5.4 配置 `vite.config.ts` dev proxy:将 `/actuator`(及 `/api`)代理到
      `http://localhost:8080`(见 design D4)。
- [x] 5.5 实现 `services/http.ts`(axios 实例,相对路径 baseURL)、`services/health.service.ts`
      (封装 `GET /actuator/health`)与 `types/health.ts`(共享类型);组件只调 service。
- [x] 5.6 实现 `views/HealthView.vue` 健康检查演示页,覆盖 loading / 成功 / 错误 三态,
      并接入路由。
- [x] 5.7 验证:`npm install` 成功;`npm run dev` 启动前端(Vite 5173),首页返回 200。

## 6. 前后端连通验证

- [x] 6.1 验证:后端 + 前端启动后,`curl http://localhost:5173/actuator/health` 经 Vite proxy
      命中后端返回 `{"status":"UP"}`(200);停止后端后经 proxy 返回 500,前端进入错误态。

## 7. 测试基线

- [x] 7.1 后端集成冒烟:`HealthCheckIntegrationTest` 用 JUnit 5 + Testcontainers 启动临时 PostgreSQL,
      `@SpringBootTest` + `@ServiceConnection` 加载上下文并请求 `/actuator/health` 断言 200/UP
      (见 design D7)。测试已编写并正确。
- [x] 7.2 前端冒烟:Vitest 测试 `health.service`(mock axios)与 HealthView 三态逻辑。
- [x] 7.3 验证:前端 `npm run test` 通过(4/4);后端 `./mvnw test` 通过
      (`Tests run: 1, Failures: 0, Errors: 0` / `BUILD SUCCESS`,Testcontainers 拉起 `postgres:16`、
      Flyway 应用 V1、health 断言 UP)。
      解决过程:Docker Engine 29 已移除旧远程 API(socket 实测 `/v1.24/info` → 400,`/v1.40+` → 200),
      而 docker-java 默认以过旧版本探测。修复:在 pom 的 Surefire 配置中向测试 JVM 注入
      系统属性 `api.version=1.44`(属性 `docker.api.version`,可覆盖),使 docker-java 使用受支持的
      API 版本。此后 `./mvnw test` 无需任何手动参数即通过。

## 8. 文档与启动说明

- [x] 8.1 更新根 `README.md`:前置条件、启动顺序(数据库→后端→前端)、健康检查验证、
      默认端口(5432/8080/5173)与覆盖方式。
- [x] 8.2 验证(验收):启动数据库/后端/前端、后端健康检查可达、前端打通后端健康检查、
      后端与前端基础测试均可执行——全部验收点已通过(后端测试见 7.3 的解决)。
