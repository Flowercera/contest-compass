-- 已初始化的数据库执行本脚本（init.sql 只在空卷首次执行）。
-- 为赛事增加 AI 知识库语料文件名字段，并回填已有 10 份语料。

ALTER TABLE portal.competition
    ADD COLUMN IF NOT EXISTS knowledge_file VARCHAR(200);

COMMENT ON COLUMN portal.competition.knowledge_file IS 'AI 知识库语料文件名（agent-service/docs/knowledge 下），为空表示暂无详细资料';

-- 回填：把 frontmatter 中记录的 competition_id 对应到现有语料文件
UPDATE portal.competition SET knowledge_file = 'cumcm-rules.md'
WHERE id = 1 AND knowledge_file IS NULL;

UPDATE portal.competition SET knowledge_file = 'ncss-2026-notice.md'
WHERE id = 2 AND knowledge_file IS NULL;

UPDATE portal.competition SET knowledge_file = 'lanqiao-charter-2026.md'
WHERE id = 9 AND knowledge_file IS NULL;

UPDATE portal.competition SET knowledge_file = 'tzb-charter.md'
WHERE id = 20 AND knowledge_file IS NULL;

UPDATE portal.competition SET knowledge_file = 'nuedc-charter.md'
WHERE id = 22 AND knowledge_file IS NULL;

UPDATE portal.competition SET knowledge_file = 'umic-charter.md'
WHERE id = 23 AND knowledge_file IS NULL;

UPDATE portal.competition SET knowledge_file = 'structure-charter.md'
WHERE id = 24 AND knowledge_file IS NULL;

UPDATE portal.competition SET knowledge_file = 'smartcar-21st-rules.md'
WHERE id = 25 AND knowledge_file IS NULL;

UPDATE portal.competition SET knowledge_file = 'jsjds-2026-requirements.md'
WHERE id = 26 AND knowledge_file IS NULL;

UPDATE portal.competition SET knowledge_file = 'ciscn-charter.md'
WHERE id = 31 AND knowledge_file IS NULL;
