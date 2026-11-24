-- 2026-11-23 补充采集：填充空缺的类别与级别
--   类别：3 设计创意 / 4 文体活动 / 5 职业技能 / 6 其他
--   级别：1 省级 / 3 国际级
-- 用法：docker exec -i competition-portal-postgres psql -U postgres -d competition_portal < collect_public_20261123.sql
-- 按 title 幂等插入，可重复执行；未公开的日期置 NULL。

SET search_path TO portal;

DO $$
DECLARE
    admin_pk BIGINT;
BEGIN
    SELECT id INTO admin_pk FROM portal.admin WHERE username = 'admin';
    IF admin_pk IS NULL THEN
        RAISE EXCEPTION 'admin 账号不存在，请先执行 init.sql';
    END IF;

    -- 3 设计创意：第18届全国大学生广告艺术大赛（已截止）
    IF NOT EXISTS (SELECT 1 FROM portal.competition WHERE title = '第18届全国大学生广告艺术大赛') THEN
        INSERT INTO portal.competition
            (title, organizer, organizer_type, level, category, subjects, status,
             audience, grade_limit, major_limit, team_size, fee,
             requirements, description, signup_method,
             signup_start, deadline, contest_start, contest_end,
             source_url, official_url, signup_url, tags,
             admin_id, view_count, publish_time)
        VALUES
        (
            '第18届全国大学生广告艺术大赛',
            '全国大学生广告艺术大赛组委会',
            5, 2, 3,
            '["艺术设计","新闻传播"]',
            2,
            '全国高校在校学生',
            '',
            '',
            '个人或团队（按作品类别）',
            '免费',
            E'1. 在官网作品提交平台注册并填写报名表、承诺书\n2. 按要求上传作品，提交成功后生成参赛编号\n3. 各校/赛区校内截止时间通常早于全国截止时间',
            '全国大学生广告艺术大赛（大广赛）是高校广告创意领域规模最大的赛事之一。2026 年第十八届全国平台报名及作品提交时间为 2026-05-10 至 2026-06-12 16:00，各校校内截止时间以本校或赛区通知为准。',
            '登录大广赛官网作品提交平台注册报名并上传作品',
            '2026-05-10', '2026-06-12', NULL, NULL,
            'https://www.sun-ada.net/', 'https://www.sun-ada.net/', 'https://www.sun-ada.net/',
            '["广告","设计","创意"]',
            admin_pk, 0, now()
        );
    END IF;

    -- 4 文体活动：第29届CUBAL中国大学生篮球联赛（2026-2027赛季）
    IF NOT EXISTS (SELECT 1 FROM portal.competition WHERE title = '第29届CUBAL中国大学生篮球联赛') THEN
        INSERT INTO portal.competition
            (title, organizer, organizer_type, level, category, subjects, status,
             audience, grade_limit, major_limit, team_size, fee,
             requirements, description, signup_method,
             signup_start, deadline, contest_start, contest_end,
             source_url, official_url, signup_url, tags,
             admin_id, view_count, publish_time)
        VALUES
        (
            '第29届CUBAL中国大学生篮球联赛',
            '中国学生体育联合会',
            2, 2, 4,
            '["体育"]',
            1,
            '全国高校在校学生（以学校为单位组队）',
            '',
            '',
            '校队（以学校为单位）',
            '以赛区通知为准',
            E'1. 由各高校组队报名，经学校公示、盖章并提交学籍材料\n2. 分基层赛、分区赛、全国总决赛等阶段\n3. 各省赛区报名截止时间不同',
            'CUBAL 中国大学生篮球联赛第 29 届对应 2026-2027 赛季，基层赛自 2026 年 10 月起分省启动（如四川赛区基层赛 2026-10-13 至 10-22、报名截止 2026-09-30），分区赛与全国总决赛安排在 2027 年。全国性报名通知以中国学生体育联合会及官网发布为准。',
            '由学校体育部门统一组队报名，详见官网及各省赛区通知',
            NULL, NULL, NULL, NULL,
            'http://cuba.hust.edu.cn/index', 'http://cuba.hust.edu.cn/index', '',
            '["篮球","体育","校队"]',
            admin_pk, 0, now()
        );
    END IF;

    -- 5 职业技能 + 3 国际级：第十一届华为ICT大赛（报名已截止，赛事进行中）
    IF NOT EXISTS (SELECT 1 FROM portal.competition WHERE title = '第十一届华为ICT大赛') THEN
        INSERT INTO portal.competition
            (title, organizer, organizer_type, level, category, subjects, status,
             audience, grade_limit, major_limit, team_size, fee,
             requirements, description, signup_method,
             signup_start, deadline, contest_start, contest_end,
             source_url, official_url, signup_url, tags,
             admin_id, view_count, publish_time)
        VALUES
        (
            '第十一届华为ICT大赛',
            '华为技术有限公司',
            4, 3, 5,
            '["计算机","电子电气"]',
            2,
            '全国高校在校学生（分高教组、高职组）',
            '面向全日制在校学生',
            '',
            '每队3名学生+1名指导教师',
            '免费',
            E'1. 团队赛，每队 3 名学生 + 1 名指导教师，须来自同一所高校\n2. 实践赛分网络、云、基础软件三个方向\n3. 每人只能报一个赛道，赛项之间报名互斥\n4. 赛制为省资格赛 → 省赛 → 中国总决赛 → 全球总决赛',
            '华为 ICT 大赛实践赛第十一届报名时间为 2026-08-31 至 2026-10-31，省资格赛（实验）2026-09-18 至 11-08、理论赛 2026-11-14/15，省赛 2026 年 11-12 月，中国总决赛 2027 年 3 月，全球总决赛 2027 年 5 月。各级赛事均不收取参赛费用。',
            '登录华为人才在线/华为 ICT 大赛官网注册报名',
            '2026-08-31', '2026-10-31', '2026-09-18', NULL,
            'https://e.huawei.com/cn/talent/ict-academy/', 'https://e.huawei.com/cn/talent/ict-academy/',
            'https://e.huawei.com/cn/talent/ict-academy/',
            '["ICT","华为","职业技能"]',
            admin_pk, 0, now()
        );
    END IF;

    -- 6 其他：第九届全国大学生网络文化节（征集进行中）
    IF NOT EXISTS (SELECT 1 FROM portal.competition WHERE title = '第九届全国大学生网络文化节') THEN
        INSERT INTO portal.competition
            (title, organizer, organizer_type, level, category, subjects, status,
             audience, grade_limit, major_limit, team_size, fee,
             requirements, description, signup_method,
             signup_start, deadline, contest_start, contest_end,
             source_url, official_url, signup_url, tags,
             admin_id, view_count, publish_time)
        VALUES
        (
            '第九届全国大学生网络文化节',
            '教育部、中央网信办',
            1, 2, 6,
            '["新闻传播","艺术设计","综合"]',
            1,
            '高校全日制在校学生',
            '',
            '',
            '个人或团队（按赛道）',
            '免费',
            E'1. 作品原则上须为 2025-10-15 至提交截止日期间在网络上发表的作品\n2. 同一作品不得重复推荐，可在学生自荐、高校推荐、省级教育部门推荐中三选一\n3. 大学生组设 8 个赛道，各赛道作品格式与作者人数要求不同',
            '第九届全国大学生网络文化节由教育部、中央网信办主办，与全国高校网络教育优秀作品推选展示活动合称“一节一推选”。2026-11-20 发布通知，作品征集至 2027-03-15，设光影趣青春、影像创意汇、网图新视界、网语青年说、校园好声音、数智新技艺、网创梦工厂、短剧话时代 8 个赛道。',
            '登录活动官网，按要求填写信息、选择推荐方式并上传作品',
            '2026-11-20', '2027-03-15', NULL, NULL,
            'https://dxs.moe.gov.cn/zx/hd/wlwhj/', 'https://dxs.moe.gov.cn/zx/hd/wlwhj/',
            'https://dxs.moe.gov.cn/zx/hd/wlwhj/',
            '["网络文化","作品征集"]',
            admin_pk, 0, now()
        );
    END IF;

    -- 1 省级：浙江省第二十三届大学生程序设计竞赛（已截止）
    IF NOT EXISTS (SELECT 1 FROM portal.competition WHERE title = '浙江省第二十三届大学生程序设计竞赛') THEN
        INSERT INTO portal.competition
            (title, organizer, organizer_type, level, category, subjects, status,
             audience, grade_limit, major_limit, team_size, fee,
             requirements, description, signup_method,
             signup_start, deadline, contest_start, contest_end,
             source_url, official_url, signup_url, tags,
             admin_id, view_count, publish_time)
        VALUES
        (
            '浙江省第二十三届大学生程序设计竞赛',
            '浙江省大学生科技竞赛委员会',
            1, 1, 1,
            '["计算机"]',
            2,
            '浙江省高校在校学生',
            '',
            '',
            '每队3人（正式队伍）',
            '以赛区通知为准',
            E'1. 以学校为单位组队参赛\n2. 多数高校先举办校内选拔赛，再择优组队参加省赛\n3. 报名须通过省级报名平台完成',
            '“睿琪杯”浙江省第二十三届大学生程序设计竞赛由浙江省大学生科技竞赛委员会主办，杭州师范大学与浙江大学承办，比赛时间 2026-04-25，报名截止 2026-04-05 23:59:59。各校校内选拔时间不同。',
            '通过浙江省大学生程序设计竞赛报名平台，由学校统一报名',
            NULL, '2026-04-05', '2026-04-24', '2026-04-25',
            'https://icpc.hznu.edu.cn/', 'https://icpc.hznu.edu.cn/', 'https://icpc.hznu.edu.cn/',
            '["ACM","省赛","程序设计"]',
            admin_pk, 0, now()
        );
    END IF;

    -- 3 国际级：2027年美国大学生数学建模竞赛（MCM/ICM，报名中）
    IF NOT EXISTS (SELECT 1 FROM portal.competition WHERE title = '2027年美国大学生数学建模竞赛（MCM/ICM）') THEN
        INSERT INTO portal.competition
            (title, organizer, organizer_type, level, category, subjects, status,
             audience, grade_limit, major_limit, team_size, fee,
             requirements, description, signup_method,
             signup_start, deadline, contest_start, contest_end,
             source_url, official_url, signup_url, tags,
             admin_id, view_count, publish_time)
        VALUES
        (
            '2027年美国大学生数学建模竞赛（MCM/ICM）',
            '美国数学及其应用联合会（COMAP）',
            2, 3, 1,
            '["数学","计算机"]',
            1,
            '全球高校在校学生',
            '',
            '',
            '每队最多3人+1名顾问',
            '100美元/队',
            E'1. 每队最多 3 名在校学生，配 1 名指导教师（顾问）\n2. 须由顾问在 COMAP 官网完成注册并缴费\n3. 比赛连续 4 天，须提交英文论文\n4. 不接受逾期注册，无补报通道',
            '美国大学生数学建模竞赛（MCM/ICM）由 COMAP 主办。2027 年顾问注册截止美东时间 2027-01-28 15:00（北京时间 2027-01-29 04:00），比赛时间为北京时间 2027-01-29 06:00 至 2027-02-02 09:00，论文提交截止 2027-02-02 10:00，结果预计 2027 年 5 月公布。国内学校统一报名截止通常更早。',
            '由指导教师（顾问）在 COMAP 官网注册并缴费，学校统一组织的以本校通知为准',
            NULL, '2027-01-28', '2027-01-29', '2027-02-02',
            'https://www.comap.com/undergraduate/contests', 'https://www.comap.com/undergraduate/contests',
            'https://www.comap.com/undergraduate/contests',
            '["美赛","数学建模","国际赛"]',
            admin_pk, 0, now()
        );
    END IF;
END $$;
