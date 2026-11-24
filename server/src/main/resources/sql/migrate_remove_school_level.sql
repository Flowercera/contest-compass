-- 2026-11-23 取消「校级」级别：删除校内赛事，级别重编码为 1省级 / 2国家级 / 3国际级
-- 用法：docker exec -i competition-portal-postgres psql -U postgres -d competition_portal < migrate_remove_school_level.sql
-- 可重复执行：删除后 level=1 为空，重编码与约束重建均幂等。

BEGIN;

SET search_path TO portal;

-- 1. 删除校内赛事（原 level=1 校级）
DELETE FROM portal.competition WHERE level = 1;

-- 2. 重编码：国家级 3 -> 2
UPDATE portal.competition SET level = 2 WHERE level = 3;
-- 3. 重编码：国际级 4 -> 3（当前无数据，保留兼容）
UPDATE portal.competition SET level = 3 WHERE level = 4;

-- 4. 收紧 CHECK 约束
ALTER TABLE portal.competition DROP CONSTRAINT IF EXISTS competition_level_check;
ALTER TABLE portal.competition
    ADD CONSTRAINT competition_level_check CHECK (level BETWEEN 1 AND 3);

COMMIT;
