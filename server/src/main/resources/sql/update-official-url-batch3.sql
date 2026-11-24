-- 第三批补齐赛事官方网站（official_url），共 11 个
-- 核实日期：2026-11-23
-- 用法：docker exec -i competition-portal-postgres psql -U postgres -d competition_portal < server/src/main/resources/sql/update-official-url-batch3.sql
--
-- 说明：
--   1. 仅更新 official_url，其余字段不动；source_url 仍指向竞赛目录（数据来源）。
--   2. 只覆盖当前官网为空的记录，可重复执行（幂等）。
--   3. 每个 URL 均已联网核实来源，见行末注释；若官网迁移以赛事最新公布为准。
--   4. 世界技能大赛为国际赛事，填 WorldSkills International 全球官网。

SET search_path TO portal;

UPDATE portal.competition SET official_url = 'https://www.ncda.org.cn/'
 WHERE title = '未来设计师·全国高校数字艺术设计大赛'
   AND (official_url IS NULL OR official_url = '');                        -- NCDA 官网

UPDATE portal.competition SET official_url = 'http://www.gcxl.edu.cn'
 WHERE title = '中国大学生工程实践与创新能力大赛'
   AND (official_url IS NULL OR official_url = '');                        -- 工创赛国赛官网

UPDATE portal.competition SET official_url = 'https://contest.i21st.cn/'
 WHERE title = '“21世纪杯”全国英语演讲比赛'
   AND (official_url IS NULL OR official_url = '');                        -- 21世纪杯官网

UPDATE portal.competition SET official_url = 'https://www.cuidc.net/'
 WHERE title = '全国大学生工业设计大赛'
   AND (official_url IS NULL OR official_url = '');                        -- 大赛官网

UPDATE portal.competition SET official_url = 'http://www.chinaskills-jsw.org/'
 WHERE title = '全国职业院校技能大赛'
   AND (official_url IS NULL OR official_url = '');                        -- 大赛官网（2015 起变更后域名）

UPDATE portal.competition SET official_url = 'http://www.siemenscup-cimc.org.cn/'
 WHERE title = '“西门子杯”中国智能制造挑战赛'
   AND (official_url IS NULL OR official_url = '');                        -- CIMC 官网

UPDATE portal.competition SET official_url = 'https://astar.baidu.com/'
 WHERE title = '百度之星程序设计大赛'
   AND (official_url IS NULL OR official_url = '');                        -- 大赛官网

UPDATE portal.competition SET official_url = 'https://worldskills.org/'
 WHERE title = '世界技能大赛'
   AND (official_url IS NULL OR official_url = '');                        -- WorldSkills International 官网

UPDATE portal.competition SET official_url = 'https://milan-aap.org.cn/'
 WHERE title = '米兰设计周-中国高校设计学科师生优秀作品展'
   AND (official_url IS NULL OR official_url = '');                        -- 大赛官网

UPDATE portal.competition SET official_url = 'https://jdsxj.eduyun.cn/'
 WHERE title = '中华经典诵写讲大赛'
   AND (official_url IS NULL OR official_url = '');                        -- 大赛官网（教育云）

UPDATE portal.competition SET official_url = 'https://www.aicomp.cn/'
 WHERE title = '全球校园人工智能算法精英大赛'
   AND (official_url IS NULL OR official_url = '');                        -- 大赛官网

DO $$
DECLARE
    filled INT;
BEGIN
    SELECT COUNT(*) INTO filled FROM portal.competition
     WHERE official_url IS NOT NULL AND official_url <> '';
    RAISE NOTICE '已填写官网的赛事数：%', filled;
END $$;

SELECT id, title, official_url FROM portal.competition
 WHERE title IN (
   '未来设计师·全国高校数字艺术设计大赛','中国大学生工程实践与创新能力大赛',
   '“21世纪杯”全国英语演讲比赛','全国大学生工业设计大赛','全国职业院校技能大赛',
   '“西门子杯”中国智能制造挑战赛','百度之星程序设计大赛','世界技能大赛',
   '米兰设计周-中国高校设计学科师生优秀作品展','中华经典诵写讲大赛',
   '全球校园人工智能算法精英大赛'
 )
 ORDER BY id;
