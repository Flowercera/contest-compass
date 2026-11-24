-- 2026-11-23 采集落库：根据 5 个官方赛事网站公开信息更新 seed 中对应的模拟数据
-- 用法：docker exec -i competition-portal-postgres psql -U postgres -d competition_portal < collect_20261123.sql
-- 按 id 更新，可重复执行；未公开的日期一律置 NULL，避免编造。

SET search_path TO portal;

-- 1. 全国大学生数学建模竞赛（官网 https://www.mcm.edu.cn/ ）
-- 2027 年报名/比赛日期官方尚未公布，日期字段留空；每年 9 月举行，报名由各校组织
UPDATE portal.competition SET
    title          = '2027年全国大学生数学建模竞赛',
    organizer      = '中国工业与应用数学学会',
    organizer_type = 2,
    level          = 2,
    category       = 1,
    subjects       = '["数学","计算机"]'::jsonb,
    status         = 1,
    audience       = '全国普通高校全日制在校本科生（分本科组、高职高专组）',
    grade_limit    = '在校本科生',
    major_limit    = '不限专业',
    team_size      = '每队3人，须为同校学生',
    fee            = '免费',
    requirements   = E'1. 全国普通高校全日制在校本科生\n2. 每队 3 人，须为同校学生\n3. 竞赛为期 3 天，须提交完整论文\n4. 报名由各校教务处/数学院统一组织',
    description    = '全国大学生数学建模竞赛是国内规模最大的数学建模赛事。2026 年共有 1963 所院校/校区、89543 支队伍、26 万余人参赛，赛题于 2026-09-10 18:00 发布。2027 年竞赛仍在 9 月举行，具体报名与赛程以官网通知为准。',
    signup_method  = '由各校教务处或数学学院统一组织报名，详见官网通知',
    signup_start   = NULL,
    deadline       = NULL,
    contest_start  = NULL,
    contest_end    = NULL,
    source_url     = 'https://www.mcm.edu.cn/',
    official_url   = 'https://www.mcm.edu.cn/',
    signup_url     = 'https://www.mcm.edu.cn/',
    tags           = '["国赛","团队","论文"]'::jsonb,
    update_time    = now()
WHERE id = 1;

-- 2. 中国国际大学生创新大赛（2026），教育部主办，报名已截止
UPDATE portal.competition SET
    title          = '2026年中国国际大学生创新大赛',
    organizer      = '教育部',
    organizer_type = 1,
    level          = 2,
    category       = 2,
    subjects       = '["综合","经管"]'::jsonb,
    status         = 2,
    audience       = '全国高校在校生及毕业 5 年内校友',
    grade_limit    = '',
    major_limit    = '',
    team_size      = '3-15人团队',
    fee            = '免费',
    requirements   = E'1. 项目需具备创新性与可行性\n2. 提交商业计划书\n3. 分创意组与实践组\n4. 报名系统于 2026-08-10 开放',
    description    = '中国国际大学生创新大赛（原“互联网+”大赛）由教育部主办（教高函〔2026〕26 号），覆盖全国数千所高校，获奖项目可获创业扶持资金与孵化资源。2026 年报名系统于 2026-08-10 开放，全国报名截止 2026-09-25 12:00。',
    signup_method  = '登录大赛官网注册后提交项目材料',
    signup_start   = '2026-08-10',
    deadline       = '2026-09-25',
    contest_start  = NULL,
    contest_end    = NULL,
    source_url     = 'https://cy.ncss.cn/',
    official_url   = 'https://cy.ncss.cn/',
    signup_url     = 'https://cy.ncss.cn/',
    tags           = '["双创","商业计划书"]'::jsonb,
    update_time    = now()
WHERE id = 2;

-- 3. 全国大学生英语竞赛（NECCS）2026 届，报名与初赛均已结束
UPDATE portal.competition SET
    title          = '2026年全国大学生英语竞赛（NECCS）',
    organizer      = '教育部高等学校大学外语教学指导委员会、高等学校大学外语教学研究会',
    organizer_type = 2,
    level          = 2,
    category       = 1,
    subjects       = '["外语"]'::jsonb,
    status         = 2,
    audience       = '全国各高校在校本科生、专科生',
    grade_limit    = '',
    major_limit    = '分 A/B/C/D 四类',
    team_size      = '个人',
    fee            = '约 30-50 元/人',
    requirements   = E'1. 全日制在校生\n2. 按专业选择 A/B/C/D 对应类别\n3. 初赛、决赛两阶段',
    description    = '全国大学生英语竞赛考察听力、阅读、写作与翻译综合能力。2026 届报名时间为 2025-12-17 至 2026-03-13，初赛 2026-04-12，决赛 2026-05-10。2027 届官方通知尚未发布，预计 2026 年 12 月启动报名。',
    signup_method  = '通过各学院教务办统一报名',
    signup_start   = '2025-12-17',
    deadline       = '2026-03-13',
    contest_start  = '2026-04-12',
    contest_end    = '2026-05-10',
    source_url     = 'https://www.chinaneccs.cn/',
    official_url   = 'https://www.chinaneccs.cn/',
    signup_url     = 'https://www.chinaneccs.cn/',
    tags           = '["英语","个人赛"]'::jsonb,
    update_time    = now()
WHERE id = 3;

-- 4. 2027 年第十八届蓝桥杯，报名进行中
-- 注：工信部人才交流中心已于 2025-10-20 退出主办，现由中国软件行业协会指导、大赛组委会主办
UPDATE portal.competition SET
    title          = '2027年第十八届蓝桥杯全国大学生软件和信息技术大赛',
    organizer      = '蓝桥杯全国大学生软件和信息技术大赛组委会',
    organizer_type = 5,
    level          = 2,
    category       = 1,
    subjects       = '["计算机","电子电气"]'::jsonb,
    status         = 1,
    audience       = '全国高校在校生',
    grade_limit    = '',
    major_limit    = '',
    team_size      = '个人',
    fee            = '300元/人',
    requirements   = E'1. 高校在校生\n2. 分软件赛、电子赛、人工智能赛、鸿蒙专项等\n3. 省赛、全国总决赛两级',
    description    = '蓝桥杯全国大学生软件和信息技术大赛涵盖软件开发、电子设计与算法竞赛，由中国软件行业协会指导、大赛组委会主办（工信部人才交流中心已于 2025-10-20 退出主办）。第十八届软件赛/电子赛/人工智能赛/鸿蒙专项报名时间为 2026-10-08 10:00 至 2026-12-18 14:00；视觉艺术设计赛/数字科技创新赛报名至 2027-04-26 14:00。省赛 2027-04-10/11/24，全国总决赛 2027-06-12（部分科目除外）。',
    signup_method  = '登录蓝桥杯官网注册报名',
    signup_start   = '2026-10-08',
    deadline       = '2026-12-18',
    contest_start  = '2027-04-10',
    contest_end    = '2027-06-12',
    source_url     = 'https://dasai.lanqiao.cn/',
    official_url   = 'https://dasai.lanqiao.cn/',
    signup_url     = 'https://dasai.lanqiao.cn/',
    tags           = '["蓝桥杯","算法","编程"]'::jsonb,
    update_time    = now()
WHERE id = 9;

-- 5. 第十八届全国大学生数学竞赛（2026），初赛已结束，决赛预计 2027 年 4 月
UPDATE portal.competition SET
    title          = '第十八届全国大学生数学竞赛（2026）',
    organizer      = '中国数学会',
    organizer_type = 2,
    level          = 2,
    category       = 1,
    subjects       = '["数学"]'::jsonb,
    status         = 2,
    audience       = '全国高校在校本科生（分数学类、非数学类）',
    grade_limit    = '在校本科生',
    major_limit    = '分数学类与非数学类专业分组',
    team_size      = '个人',
    fee            = '约 100 元/人',
    requirements   = E'1. 在校本科生\n2. 分数学类与非数学类\n3. 闭卷笔试',
    description    = '全国大学生数学竞赛由中国数学会主办，旨在激发学生学习数学的兴趣，考察数学分析、高等代数等基础能力。第十八届由大连理工大学承办，全国报名要求 2026-10-19 前按赛区/高校要求完成，初赛 2026-11-14 9:00-11:30，决赛预计 2027 年 4 月底于大连理工大学举行。',
    signup_method  = '通过各高校数学学院统一报名',
    signup_start   = NULL,
    deadline       = '2026-10-19',
    contest_start  = '2026-11-14',
    contest_end    = NULL,
    source_url     = 'https://www.cmathc.org.cn/',
    official_url   = 'https://www.cmathc.org.cn/',
    signup_url     = 'https://www.cmathc.org.cn/',
    tags           = '["数学","个人赛"]'::jsonb,
    update_time    = now()
WHERE id = 10;
