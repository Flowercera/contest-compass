-- 可选测试数据：5 条对外公开的赛事（不收录校内赛事）
-- 用法：psql -U postgres -d competition_portal -f seed.sql
-- 仅当 competition 表为空时插入，可重复执行。

SET search_path TO portal;

DO $$
DECLARE
    admin_pk BIGINT;
BEGIN
    SELECT id INTO admin_pk FROM portal.admin WHERE username = 'admin';

    IF (SELECT COUNT(*) FROM portal.competition) = 0 THEN
        INSERT INTO portal.competition
            (title, organizer, organizer_type, level, category, subjects, status,
             audience, grade_limit, major_limit, team_size, fee,
             requirements, description, signup_method,
             signup_start, deadline, contest_start, contest_end,
             source_url, official_url, signup_url, tags,
             admin_id, view_count, publish_time)
        VALUES
        (
            '2027年全国大学生数学建模竞赛',
            '中国工业与应用数学学会',
            2, 2, 1,
            '["数学","计算机"]',
            1,
            '全国普通高校全日制在校本科生（分本科组、高职高专组）',
            '在校本科生',
            '不限专业',
            '每队3人，须为同校学生',
            '免费',
            E'1. 全国普通高校全日制在校本科生\n2. 每队 3 人，须为同校学生\n3. 竞赛为期 3 天，须提交完整论文\n4. 报名由各校教务处/数学院统一组织',
            '全国大学生数学建模竞赛是国内规模最大的数学建模赛事。2026 年共有 1963 所院校/校区、89543 支队伍、26 万余人参赛。2027 年竞赛仍在 9 月举行，具体报名与赛程以官网通知为准。',
            '由各校教务处或数学学院统一组织报名，详见官网通知',
            NULL, NULL, NULL, NULL,
            'https://www.mcm.edu.cn/', 'https://www.mcm.edu.cn/', 'https://www.mcm.edu.cn/',
            '["国赛","团队","论文"]',
            admin_pk, 1280, '2026-11-01 10:00:00'
        ),
        (
            '2026年中国国际大学生创新大赛',
            '教育部',
            1, 2, 2,
            '["综合","经管"]',
            2,
            '全国高校在校生及毕业 5 年内校友',
            '',
            '',
            '3-15人团队',
            '免费',
            E'1. 项目需具备创新性与可行性\n2. 提交商业计划书\n3. 分创意组与实践组\n4. 报名系统于 2026-08-10 开放',
            '中国国际大学生创新大赛（原“互联网+”大赛）由教育部主办，覆盖全国数千所高校，获奖项目可获创业扶持资金与孵化资源。2026 年报名截止 2026-09-25 12:00。',
            '登录大赛官网注册后提交项目材料',
            '2026-08-10', '2026-09-25', NULL, NULL,
            'https://cy.ncss.cn/', 'https://cy.ncss.cn/', 'https://cy.ncss.cn/',
            '["双创","商业计划书"]',
            admin_pk, 960, '2026-11-02 09:30:00'
        ),
        (
            '2026年全国大学生英语竞赛（NECCS）',
            '教育部高等学校大学外语教学指导委员会、高等学校大学外语教学研究会',
            2, 2, 1,
            '["外语"]',
            2,
            '全国各高校在校本科生、专科生',
            '',
            '分 A/B/C/D 四类',
            '个人',
            '约 30-50 元/人',
            E'1. 全日制在校生\n2. 按专业选择 A/B/C/D 对应类别\n3. 初赛、决赛两阶段',
            '全国大学生英语竞赛考察听力、阅读、写作与翻译综合能力。2026 届报名时间为 2025-12-17 至 2026-03-13，初赛 2026-04-12，决赛 2026-05-10。',
            '通过各学院教务办统一报名',
            '2025-12-17', '2026-03-13', '2026-04-12', '2026-05-10',
            'https://www.chinaneccs.cn/', 'https://www.chinaneccs.cn/', 'https://www.chinaneccs.cn/',
            '["英语","个人赛"]',
            admin_pk, 740, '2026-03-01 08:00:00'
        ),
        (
            '2027年第十八届蓝桥杯全国大学生软件和信息技术大赛',
            '蓝桥杯全国大学生软件和信息技术大赛组委会',
            5, 2, 1,
            '["计算机","电子电气"]',
            1,
            '全国高校在校生',
            '',
            '',
            '个人',
            '300元/人',
            E'1. 高校在校生\n2. 分软件赛、电子赛、人工智能赛、鸿蒙专项等\n3. 省赛、全国总决赛两级',
            '蓝桥杯全国大学生软件和信息技术大赛涵盖软件开发、电子设计与算法竞赛，由中国软件行业协会指导、大赛组委会主办。第十八届软件赛/电子赛/人工智能赛/鸿蒙专项报名时间为 2026-10-08 10:00 至 2026-12-18 14:00；省赛 2027-04-10/11/24，全国总决赛 2027-06-12（部分科目除外）。',
            '登录蓝桥杯官网注册报名',
            '2026-10-08', '2026-12-18', '2027-04-10', '2027-06-12',
            'https://dasai.lanqiao.cn/', 'https://dasai.lanqiao.cn/', 'https://dasai.lanqiao.cn/',
            '["蓝桥杯","算法","编程"]',
            admin_pk, 890, '2026-11-15 08:30:00'
        ),
        (
            '第十八届全国大学生数学竞赛（2026）',
            '中国数学会',
            2, 2, 1,
            '["数学"]',
            2,
            '全国高校在校本科生（分数学类、非数学类）',
            '在校本科生',
            '分数学类与非数学类专业分组',
            '个人',
            '约 100 元/人',
            E'1. 在校本科生\n2. 分数学类与非数学类\n3. 闭卷笔试',
            '全国大学生数学竞赛由中国数学会主办，第十八届由大连理工大学承办，全国报名要求 2026-10-19 前按赛区/高校要求完成，初赛 2026-11-14 9:00-11:30，决赛预计 2027 年 4 月底于大连理工大学举行。',
            '通过各高校数学学院统一报名',
            NULL, '2026-10-19', '2026-11-14', NULL,
            'https://www.cmathc.org.cn/', 'https://www.cmathc.org.cn/', 'https://www.cmathc.org.cn/',
            '["数学","个人赛"]',
            admin_pk, 610, '2026-11-19 09:00:00'
        );
    END IF;
END $$;

-- ---------------------------------------------------------------------------
-- 演示学生账号（密码：student123）
-- ---------------------------------------------------------------------------
INSERT INTO portal.student (email, password, nickname, major, grade, education)
VALUES ('student@example.com', '$2a$10$ivBKi9KNWHZpyzgIqgNzV.b3nsg3F5zBo6WBVLpRIyr.PFp5rorcq', '测试学生', '计算机科学与技术', '24级', '本科生')
ON CONFLICT (email) DO NOTHING;

-- ---------------------------------------------------------------------------
-- 演示更新日志（仅当 changelog 表为空时插入，可重复执行）
-- ---------------------------------------------------------------------------
DO $$
BEGIN
    IF (SELECT COUNT(*) FROM portal.changelog) = 0 THEN
        INSERT INTO portal.changelog (title, content, release_date, status, publish_time)
        VALUES
        (
            '个人资料与 AI 升级',
            E'新增「我的资料」：可在「我的」页编辑昵称、专业、年级、身份和「我的现状」\nAI 助手升级：能感知当前时间，按年级和身份准确判断在读阶段，如「24级本科生现在大三上」',
            DATE '2026-12-12', 1, CURRENT_TIMESTAMP
        ),
        (
            '更新日志上线',
            E'顶栏新增「更新日志」入口，可查看本站的功能更新\n按月份归档展示往期更新',
            DATE '2026-12-12', 1, CURRENT_TIMESTAMP
        ),
        (
            '邮箱注册与 AI 背景',
            E'注册登录改为邮箱 + 验证码\nAI 顾问可按需了解你的专业和年级，给出更贴合的推荐',
            DATE '2026-12-09', 1, CURRENT_TIMESTAMP
        );
    END IF;
END $$;
