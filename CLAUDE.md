# Mall Practice 项目说明

## 项目目的

本仓库是一个学习项目，用于配合 Claude Code 练习 OpenSpec 1.7。
项目是一个面向 PC 端的电商应用，包含前端和后端服务。

## 工作原则

- 在编写代码前，先阅读相关的 OpenSpec change。
- 不实现当前活跃 OpenSpec change 中不存在的需求。
- 不擅自扩大范围。
- 当需求发生冲突时，停止并说明冲突。
- 在实现变更后的需求前，先更新 OpenSpec 相关文档。
- 按既定顺序推进任务。
- 只有在满足验收标准后，才将任务标记为完成。
- 实现完成后运行相关测试。

## 仓库结构

- `backend/`：Spring Boot 后端
- `frontend/`：Vue 3 前端
- `openspec/specs/`：当前系统规格说明
- `openspec/changes/`：活跃的提议变更
- `docs/`：补充文档

## 后端规范

- Java 21
- Spring Boot 3
- Maven
- PostgreSQL
- 使用 Flyway 进行数据库迁移
- 仅使用构造器注入
- 分层结构：interfaces、application、domain、infrastructure
- 在 API 边界使用 DTO
- 不直接暴露 JPA 实体
- 在可行的情况下使用 RFC 7807 风格的结构化错误响应
- 日期和时间值以 UTC 存储
- 为有意义的业务行为添加单元测试或集成测试

## 前端规范

- Vue 3 Composition API
- TypeScript 严格模式
- Vite
- Pinia
- Vue Router
- Axios
- 在适合使用 service 模块时，组件不应直接调用 API
- 共享类型应放在专门的类型文件中
- 必须考虑用户可见的加载、空数据和错误状态

## Git 规范

- 通常一个 OpenSpec change 对应一个功能分支。
- 避免无关的重构。
- 绝不提交密钥或本地环境文件。
- 使用 Conventional Commit 风格。
