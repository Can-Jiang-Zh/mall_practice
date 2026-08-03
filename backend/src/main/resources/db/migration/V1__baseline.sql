-- V1 baseline migration for Mall Practice.
--
-- 该 change (bootstrap-project) 仅建立 Flyway 迁移链的起点，
-- 不创建任何业务表。后续业务 change（catalog / auth / cart / orders）
-- 将从 V2 起添加各自的 schema。
--
-- 保留一条无副作用语句，确保迁移在所有环境下被稳定记录。
SELECT 1;
