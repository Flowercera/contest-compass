-- 用户管理：学生启用/禁用状态 + 自由填写"我的现状" + 身份（学历层次）
-- 用法：docker exec -i competition-portal-postgres psql -U postgres -d competition_portal < migrate_user_management.sql
-- 幂等：可重复执行。
-- 注意：本脚本必须在发布新版 server / agent 镜像之前执行；
--       agent 的 SQLAlchemy 已映射 status/self_description/education，库中缺列会导致其 SELECT 报错。

BEGIN;

ALTER TABLE portal.student ADD COLUMN IF NOT EXISTS status SMALLINT NOT NULL DEFAULT 1;
ALTER TABLE portal.student ADD COLUMN IF NOT EXISTS self_description VARCHAR(500);
ALTER TABLE portal.student ADD COLUMN IF NOT EXISTS education VARCHAR(10);

COMMENT ON COLUMN portal.student.status IS '账号状态：1 启用（默认）/ 0 禁用';
COMMENT ON COLUMN portal.student.self_description IS '学生自由填写的"我的现状"，供 AI 推荐参考，≤500 字';
COMMENT ON COLUMN portal.student.grade IS '年级，格式为"XX级"（入学年份后两位），如 24级';
COMMENT ON COLUMN portal.student.education IS '身份/学历层次：本科生 / 研究生 / 专科生';

COMMIT;
