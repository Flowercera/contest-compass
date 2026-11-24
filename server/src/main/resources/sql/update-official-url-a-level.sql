-- 为扩充赛事中的 8 个热门 A 级赛事补齐官方网站（official_url）
-- 核实日期：2026-11-23
-- 用法：docker exec -i competition-portal-postgres psql -U postgres -d competition_portal < server/src/main/resources/sql/update-official-url-a-level.sql
--
-- 说明：
--   1. 仅更新 official_url，其余字段不动；source_url 仍指向竞赛目录（数据来源）。
--   2. 只覆盖当前官网为空的记录，可重复执行（幂等）。
--   3. 每个 URL 均已联网核实来源，见行末注释；若后续官网迁移，以赛事官网最新公布为准。
--   4. ACM-ICPC 为国际赛事，此处填中国赛区官方信息入口；全球注册入口为 https://icpc.global/。

SET search_path TO portal;

UPDATE portal.competition SET official_url = 'https://www.tiaozhanbei.net/'
 WHERE title = '“挑战杯”全国大学生课外学术科技作品竞赛'
   AND (official_url IS NULL OR official_url = '');                        -- 挑战杯官网

UPDATE portal.competition SET official_url = 'https://icpc.pku.edu.cn/'
 WHERE title = 'ACM-ICPC国际大学生程序设计竞赛'
   AND (official_url IS NULL OR official_url = '');                        -- ICPC 北京总部（中国赛区）

UPDATE portal.competition SET official_url = 'http://nuedc.xjtu.edu.cn/'
 WHERE title = '全国大学生电子设计竞赛'
   AND (official_url IS NULL OR official_url = '');                        -- 全国组委会官网（秘书处·西安交大）

UPDATE portal.competition SET official_url = 'https://umic.moocollege.com'
 WHERE title = '全国大学生机械创新设计大赛'
   AND (official_url IS NULL OR official_url = '');                        -- 大赛官网

UPDATE portal.competition SET official_url = 'http://www.structurecontest.com'
 WHERE title = '全国大学生结构设计竞赛'
   AND (official_url IS NULL OR official_url = '');                        -- 大赛官网

UPDATE portal.competition SET official_url = 'http://www.smartcarrace.com/'
 WHERE title = '全国大学生智能汽车竞赛'
   AND (official_url IS NULL OR official_url = '');                        -- 大赛官网（秘书处·清华）

UPDATE portal.competition SET official_url = 'https://jsjds.blcu.edu.cn/'
 WHERE title = '中国大学生计算机设计大赛'
   AND (official_url IS NULL OR official_url = '');                        -- 大赛官网

UPDATE portal.competition SET official_url = 'http://www.ciscn.cn/'
 WHERE title = '全国大学生信息安全竞赛'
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
   '“挑战杯”全国大学生课外学术科技作品竞赛','ACM-ICPC国际大学生程序设计竞赛',
   '全国大学生电子设计竞赛','全国大学生机械创新设计大赛','全国大学生结构设计竞赛',
   '全国大学生智能汽车竞赛','中国大学生计算机设计大赛','全国大学生信息安全竞赛'
 )
 ORDER BY id;
