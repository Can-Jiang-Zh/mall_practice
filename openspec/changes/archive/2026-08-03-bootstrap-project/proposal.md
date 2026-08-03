## Why

仓库目前是空的,没有可运行的后端、前端或本地数据库环境。后续所有业务能力
(商品浏览、用户认证、购物车、订单等)都依赖一个能一键启动、前后端连通、
带数据库迁移基线与测试框架的工程骨架。本 change 先把这个地基搭好,让新开发者
按 README 就能跑起整套开发环境。

本 change 是纯工程基础设施,不引入任何业务行为,因此不声明能力、跳过 specs
(`.openspec.yaml` 设 `skip_specs: true`)。

## What Changes

- 新建 `backend/`:Spring Boot 3 / Java 21 / Maven 骨架,采用分层包结构
  (`interfaces` / `application` / `domain` / `infrastructure`)。
- 后端接入 Spring Data JPA 与 PostgreSQL 连接配置,并加入 Flyway 首个基线迁移
  (`V1__baseline.sql`,仅建立迁移基线,不含业务表)。
- 后端健康检查:引入 `spring-boot-starter-actuator`,暴露 `/actuator/health`。
- **本 change 不引入 Spring Security**(否则默认锁死所有端点)。认证相关依赖与配置
  留到后续 `user-authentication` change。
- 新建 `frontend/`:Vue 3 + TypeScript(严格模式)+ Vite + Pinia + Vue Router +
  Axios + Element Plus 骨架。
- 前端提供一个演示页,通过 Vite dev proxy 调用后端 `/actuator/health`,验证前后端连通,
  并覆盖 loading / 成功 / 错误三态。
- 新建 `docker-compose.yml`:仅编排 PostgreSQL 服务;后端与前端在本地分别运行。
- 更新根 `README.md`:统一的本地启动说明(起数据库、起后端、起前端、验证健康检查)。
- 测试框架基线:后端 JUnit 5 +（用于集成测试的）Testcontainers 冒烟测试;
  前端 Vitest 冒烟测试。

## Capabilities

### New Capabilities

无。本 change 为纯基础设施,不产生 spec 级的可观察业务行为,故不声明任何能力,
通过 `skip_specs: true` 显式跳过 specs。

### Modified Capabilities

无(`openspec/specs/` 当前为空)。

## Impact

- 新增目录与文件:`backend/`、`frontend/`、`docker-compose.yml`;更新 `README.md`。
- 无既有代码改动(greenfield)。
- 新增依赖:后端 Spring Boot / Spring Data JPA / Flyway / Actuator / JUnit 5 /
  Testcontainers;前端 Vue 生态 + Vitest。
- 约定确立:后端分层结构、UTC 时间、构造器注入、DTO 边界、Flyway 迁移;
  前端 service 模块封装 API、共享类型文件、三态 UI。这些约定将约束后续所有 change。
- 后续 change 的前置条件:catalog / auth / cart / orders 均依赖本骨架。
