## Context

见 proposal.md - Why:仓库为 greenfield,需先搭一个可一键启动、前后端连通、带迁移基线
与测试框架的骨架。约束来自项目规范:后端分层(interfaces/application/domain/infrastructure)、
DTO 边界、构造器注入、UTC 时间、Flyway 管理数据库变更、开发环境经 Docker Compose 运行。
两项已确认的塑形决策:Docker Compose 仅编排 PostgreSQL(前后端本地运行);健康检查用
Spring Boot Actuator。

本设计只覆盖工程骨架的技术选择;不涉及任何业务数据模型或 API(那些属于后续 change)。

## Goals / Non-Goals

**Goals:**
- 确定后端/前端的目录与模块结构,以及双端与数据库的连接方式。
- 确定健康检查的暴露与前端连通方式(避免 CORS 摩擦)。
- 确定 Flyway 基线策略与 JPA schema 管理职责边界。
- 确定测试基线的形态(后端 Testcontainers 集成冒烟、前端 Vitest 冒烟)。
- 确定端口、配置与本地启动约定,使 README 可被新开发者直接执行。

**Non-Goals:**
- 不引入 Spring Security / 认证(留给 user-authentication change)。
- 不建任何业务表(V1 基线不含业务 schema)。
- 不做生产镜像构建、Nginx、CI/CD、真实部署。
- 不把后端/前端纳入 Docker Compose(仅 Postgres)。

## Decisions

### D1. 目录与分层结构(后端 / 前端)

**后端** —— Maven 单模块工程,包根 `com.mallpractice`,分四层:
```
backend/
  pom.xml, mvnw, mvnw.cmd
  src/main/java/com/mallpractice/
    MallApplication.java              # @SpringBootApplication
    interfaces/     # Controller、DTO(对外边界)
    application/    # 用例/服务、事务边界
    domain/         # 实体、领域规则
    infrastructure/ # JPA Repository、配置
  src/main/resources/
    application.yml
    db/migration/V1__baseline.sql
  src/test/java/com/mallpractice/...
```
- 理由:与项目规范的分层约定一致,后续 change 直接往对应层加代码。
- 备选:三层(controller/service/repository)—— 放弃,规范已指定四层 DDD 风味结构。

**前端** —— Vite + Vue 3 + TS 工程,按职责分目录,体现"组件不直接调 API、
共享类型集中、三态 UI"的规范:
```
frontend/
  package.json, tsconfig.json, vite.config.ts   # vite.config.ts 含 dev proxy(见 D4)
  index.html
  src/
    main.ts                 # 挂载 App、注册 Pinia/Router/Element Plus
    App.vue
    router/
      index.ts              # Vue Router 路由表
    stores/
      health.ts             # Pinia store 示例(可选,承载 health 状态)
    services/
      http.ts               # axios 实例(baseURL 相对路径,走 proxy)
      health.service.ts     # 封装 GET /actuator/health;组件只调 service
    types/
      health.ts             # 共享类型(如 HealthStatus)
    views/
      HealthView.vue        # 健康检查演示页:loading / 成功 / 错误 三态
    components/             # 通用组件(骨架期可空)
  test/ (或 *.spec.ts 并置)
    health.service.spec.ts  # Vitest 冒烟测试
```
- 理由:`services/` 隔离 API 调用、`types/` 集中共享类型、`views/` 承载三态页面,
  为后续 catalog/auth 等 change 建立可复用的前端骨架。
- 备选:组件内直接用 axios、类型就近散落 —— 放弃,违反项目前端规范。

### D2. 版本与构建
- Java 21、Spring Boot 3.x(最新稳定 3.x)、Maven(附 wrapper `mvnw`)。
- 前端 Node LTS + Vite;包管理用 npm(与 lock 文件一致即可)。
- 理由:与规范锁定的技术栈一致;wrapper 保证团队一致的构建入口。
- 具体 patch 版本在实现时锁定(见 Open Questions)。

### D3. 健康检查:Actuator,仅暴露 health
- 引入 `spring-boot-starter-actuator`,`management.endpoints.web.exposure.include=health`,
  访问 `GET /actuator/health` 返回 `{"status":"UP"}`。
- 理由:标准、开箱即用,未来可扩展 readiness/liveness、db 健康指示器。
- 备选:自定义 `/api/health` 控制器 —— 放弃,重复造轮子且无 db 探活能力。
- 安全提醒:默认只暴露 health 一个端点,不暴露 env/beans/metrics,避免信息泄露。

### D4. 前后端连通:Vite dev proxy(而非 CORS)
- 前端 axios 以相对路径(如 `/actuator/health`)请求;`vite.config.ts` 配置
  dev server 把 `/actuator`(及后续 `/api`)代理到 `http://localhost:8080`。
- 选用理由与放弃 CORS 的完整权衡见下文 [Alternatives considered](#alternatives-considered)。

### D5. 端口与配置约定
| 组件 | 端口 | 说明 |
|------|------|------|
| PostgreSQL | 5432 | docker-compose 暴露;宿主端口用 `DB_PORT` 覆盖(默认 5432) |
| Backend | 8080 | Spring Boot 默认 |
| Frontend | 5173 | Vite 默认 |

- 数据库连接、用户名、密码通过 `application.yml` 提供**本地默认值**,与 compose 的
  环境变量对齐(如 db=`mall`, user=`mall`, password=`mall`);可用环境变量覆盖。
- compose 宿主端口写为 `"${DB_PORT:-5432}:5432"`:默认仍是 5432,干净机器开箱即跑;
  本机 5432 被占用时用 `DB_PORT=5433 docker compose up -d db` + 后端
  `DB_URL=jdbc:postgresql://localhost:5433/mall` 覆盖(落实本设计 Risks 中的端口冲突缓解)。
- 理由:开箱即跑;开发用弱口令仅限本地,不提交任何真实密钥(符合 Git 规范)。

### D6. Flyway 拥有 schema,JPA 不建表
- `spring.jpa.hibernate.ddl-auto=validate`(或 `none`),schema 演进只走 Flyway。
- `V1__baseline.sql` 作为基线迁移,本 change 不含业务表(可仅含注释/无操作占位,
  确保 Flyway 迁移链从 V1 起步)。
- 理由:规范要求"数据库变更必须使用 Flyway";`validate` 能在启动时发现实体与
  schema 漂移。
- 备选:`ddl-auto=update` 由 Hibernate 自动建表 —— 放弃,违反 Flyway 单一事实源。

### D7. 测试基线
- **后端集成冒烟**:JUnit 5 + Testcontainers 启动临时 PostgreSQL,`@SpringBootTest`
  加载上下文并请求 `/actuator/health` 断言 200/UP,验证"应用能连库并起来"。
- **前端冒烟**:Vitest 挂载健康检查演示组件 / 测试 health service(mock axios),
  断言渲染与三态逻辑。
- 理由:规范点名 Testcontainers;集成冒烟能真正证明"数据库→后端"链路,而非仅单测。
- 备选:后端用 H2 内存库 —— 放弃,与生产 PostgreSQL 行为有差异,规范也指定 Testcontainers。

### D8. Docker Compose 仅 Postgres
- `docker-compose.yml` 只定义 `db`(postgres 镜像 + 卷 + 环境变量 + 5432 端口)。
- 后端 `mvn spring-boot:run`、前端 `npm run dev` 在宿主机运行。
- 理由:学习项目迭代最快,无需 Dockerfile/热重载编排;符合已确认决策。

## Alternatives considered

### 前后端连通:Vite dev proxy vs 浏览器直接跨域(CORS)

第一阶段选择 **Vite dev proxy**:前端以相对路径(如 `/actuator/health`)请求,
由 Vite dev server 代理到 `http://localhost:8080`;从浏览器视角看请求是**同源**的,
不触发跨域。放弃"让浏览器直接跨域调用后端 8080 + 后端开 CORS"的方案。

| 维度 | Vite proxy(选用) | 浏览器直接跨域 + CORS(放弃) |
|------|-------------------|------------------------------|
| 请求性质 | 同源,无需 CORS | 跨域,需后端返回正确 CORS 头,并处理预检 OPTIONS |
| 后端改动 | 无 | 需加 CORS 配置,维护 `localhost:5173` 白名单 |
| 前端 baseURL | 相对路径,不写死后端地址 | 需写死 `http://localhost:8080`,环境切换要改 |
| 关注点归属 | 开发期专属配置留在前端(vite.config) | 仅为开发服务的配置渗入后端代码 |
| 演进成本 | 生产切换只改代理/网关目标 | 每个新增业务 change 都要维护跨域白名单 |
| 与本 change 边界 | 不需引入任何后端安全/跨域配置 | 会提前把 CORS(乃至将来与 Security 的 CORS 交互)带进 bootstrap |

**为什么第一阶段这样选:**
1. **保持后端骨架纯净。** 本 change 明确不引入 Spring Security 等后端横切配置;CORS 也属于
   这类"仅为开发/跨域场景服务"的配置,过早引入会污染 bootstrap 的边界,并在将来与
   Security 的 CORS 处理产生耦合。proxy 把这份复杂度完全留在前端开发工具链内。
2. **前端代码与部署形态解耦。** 相对路径 + 代理意味着前端不感知后端地址;无论将来是
   反向代理、网关还是同域部署,前端 `services/http.ts` 都无需改动,只调代理/网关目标。
3. **零预检、零白名单维护。** 同源请求不产生 CORS 预检,也不必在后端逐个 change 维护
   允许来源清单,减少"新加端点忘记放行"这类低级摩擦。
4. **不牺牲未来选项。** 若后续确有真实跨域需求(如前端独立域名直连 API),再在那个 change
   里显式引入 CORS 即可——那时它是被需求驱动的决策,而非 bootstrap 的默认负担。

**放弃 CORS 方案的代价与说明:** proxy 只作用于开发期;生产环境需由反向代理/网关或同域
部署来承担同源转发。这对本学习项目可接受,且与"生产部署不在第一阶段范围"的非目标一致。

## Risks / Trade-offs

- [classpath 引入 Spring Security 会默认锁死所有端点,含 /actuator/health] → 本 change
  不引入 Security 依赖;待 auth change 引入时显式放行 health 与公开端点。
- [Testcontainers 需要本机 Docker 守护进程,否则集成测试失败] → 在 README 注明前置条件;
  集成冒烟与纯单元测试分离,单元测试不依赖 Docker。
- [端口 8080/5173/5432 可能与本机其他服务冲突] → README 给出默认端口与覆盖方式。
- [Actuator 暴露过多端点会泄露信息] → 仅 include health,其余保持默认关闭。
- [JPA 实体与 Flyway schema 漂移] → ddl-auto=validate 在启动即报错,及早发现。
- [本地默认弱口令若被误用于非本地环境] → 仅作本地默认,不提交真实密钥,文档标注。

## Migration Plan

Greenfield,无数据迁移。首次启动顺序即"部署"步骤,回滚即删除新增目录:
1. `docker compose up -d db` 启动 PostgreSQL。
2. 后端 `./mvnw spring-boot:run`;Flyway 自动执行 `V1__baseline`。
3. 前端 `npm install && npm run dev`。
4. 验证:浏览器访问前端演示页,经 Vite proxy 命中后端 `/actuator/health` 显示 UP。
- 回滚:停止进程与容器;删除 `backend/`、`frontend/`、`docker-compose.yml`。Flyway
  基线无业务数据,重建无副作用。

## Open Questions

- Spring Boot / Node / PostgreSQL 镜像的具体 patch 版本在实现时锁定为当时最新稳定值;
  不影响结构、契约或任务拆分,可安全推迟。
