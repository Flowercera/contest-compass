-- 第二批补齐赛事官方网站（official_url），共 12 个
-- 核实日期：2026-11-23
-- 用法：docker exec -i competition-portal-postgres psql -U postgres -d competition_portal < server/src/main/resources/sql/update-official-url-batch2.sql
--
-- 说明：
--   1. 仅更新 official_url，其余字段不动；source_url 仍指向竞赛目录（数据来源）。
--   2. 只覆盖当前官网为空的记录，可重复执行（幂等）。
--   3. 每个 URL 均已联网核实来源，见行末注释；若官网迁移以赛事最新公布为准。
--   4. “挑战杯”中国大学生创业计划大赛与“课外学术”共用 tiaozhanbei.net 官网。

SET search_path TO portal;

UPDATE portal.competition SET official_url = 'http://www.c4best.cn/'
 WHERE title = '中国高校计算机大赛'
   AND (official_url IS NULL OR official_url = '');                        -- 中国高校计算机大赛（C4）总官网

UPDATE portal.competition SET official_url = 'https://gd.moocollege.com/'
 WHERE title = '全国大学生光电设计竞赛'
   AND (official_url IS NULL OR official_url = '');                        -- 大赛官网

UPDATE portal.competition SET official_url = 'http://univ.ciciec.com/'
 WHERE title = '全国大学生集成电路创新创业大赛'
   AND (official_url IS NULL OR official_url = '');                        -- 大赛官网

UPDATE portal.competition SET official_url = 'https://www.jxds.tech/'
 WHERE title = '全国大学生金相技能大赛'
   AND (official_url IS NULL OR official_url = '');                        -- 大赛官网

UPDATE portal.competition SET official_url = 'http://zpy.cstam.org.cn/'
 WHERE title = '全国周培源大学生力学竞赛'
   AND (official_url IS NULL OR official_url = '');                        -- 官网（中国力学学会域名）

UPDATE portal.competition SET official_url = 'http://www.socchina.net/'
 WHERE title = '全国大学生嵌入式芯片与系统设计竞赛'
   AND (official_url IS NULL OR official_url = '');                        -- 大赛官网

UPDATE portal.competition SET official_url = 'https://culsc.cn/'
 WHERE title = '全国大学生生命科学竞赛'
   AND (official_url IS NULL OR official_url = '');                        -- 大赛官网

UPDATE portal.competition SET official_url = 'https://www.tiaozhanbei.net/'
 WHERE title = '“挑战杯”中国大学生创业计划大赛'
   AND (official_url IS NULL OR official_url = '');                        -- 挑战杯官网（与课外学术共用）

UPDATE portal.competition SET official_url = 'https://www.3chuang.net/'
 WHERE title = '全国大学生电子商务“创新、创意及创业”挑战赛'
   AND (official_url IS NULL OR official_url = '');                        -- 三创赛官网

UPDATE portal.competition SET official_url = 'http://www.fwwb.org.cn/'
 WHERE title = '中国大学生服务外包创新创业大赛'
   AND (official_url IS NULL OR official_url = '');                        -- 大赛官网

UPDATE portal.competition SET official_url = 'https://www.g-ican.com/'
 WHERE title = 'iCAN大学生创新创业大赛'
   AND (official_url IS NULL OR official_url = '');                        -- 大赛官网

UPDATE portal.competition SET official_url = 'https://www.cdec.org.cn/'
 WHERE title = '中国好创意暨全国数字艺术设计大赛'
   AND (official_url IS NULL OR official_url = '');                        -- 大赛官网（唯一报名平台）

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
   '中国高校计算机大赛','全国大学生光电设计竞赛','全国大学生集成电路创新创业大赛',
   '全国大学生金相技能大赛','全国周培源大学生力学竞赛','全国大学生嵌入式芯片与系统设计竞赛',
   '全国大学生生命科学竞赛','“挑战杯”中国大学生创业计划大赛',
   '全国大学生电子商务“创新、创意及创业”挑战赛','中国大学生服务外包创新创业大赛',
   'iCAN大学生创新创业大赛','中国好创意暨全国数字艺术设计大赛'
 )
 ORDER BY id;
