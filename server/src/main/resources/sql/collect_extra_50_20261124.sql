-- 补充 seed-extra-50 批次的赛事介绍、报名时间与缺失官网
-- 核实日期：2026-11-24
-- 用法：docker exec -i competition-portal-postgres psql -U postgres -d competition_portal < server/src/main/resources/sql/collect_extra_50_20261124.sql
--
-- 说明：
--   1. 介绍、参赛要求、报名方式与日期依据赛事官网、主办方通知、高校教务处转发通知核对，届次直接写进介绍；
--   2. deadline 只填“全国/组委会层面”可核实的报名截止；无全国统一截止的留 NULL，前端显示“截止日期未定”；
--   3. 已过期的 deadline 对应 status=2（与后端每 5 分钟自动截止逻辑一致），仍在报名/未公布的保持 1；
--   4. official_url 仅在该字段为空时填入，不覆盖已有值；
--   5. 按 title 更新，可重复执行。

SET search_path TO portal;

-- “挑战杯”全国大学生课外学术科技作品竞赛
-- 来源：2025.tiaozhanbei.net 第十九届竞赛通知
UPDATE portal.competition SET
    description   = '“挑战杯”全国大学生课外学术科技作品竞赛由共青团中央、中国科协、教育部、中国社科院、中国工程院、全国学联共同主办，两年一届（奇数年），被誉为大学生学术科技创新“奥林匹克”。设主体赛及“人工智能+”“揭榜挂帅”专项赛，作品分自然科学论文、哲学社会科学调查报告、科技发明制作三类，面向全日制在校本专科生、硕士生。采用校赛—省赛—全国终审三级推报，全国不设个人报名入口。第十九届（2025）终审决赛于 2025-10-31 至 11-03 在南京大学举行；第二十届（2027）安排以全国通知为准。',
    requirements  = E'全日制在校本专科生、硕士研究生（不含在职研究生）\n作品分自然科学类学术论文、哲学社会科学类社会调查报告、科技发明制作三类\n以学校为单位组队申报，须经校级初赛、省级复赛逐级推报\n同一作品不得重复申报，具体格式与学科分类以当年通知为准',
    signup_method = '由本校团委组织校级初赛，经省级复赛择优推报全国终审决赛，全国不设个人报名入口。',
    signup_start  = NULL,
    deadline      = NULL,
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    update_time   = now()
WHERE title = '“挑战杯”全国大学生课外学术科技作品竞赛';

-- ACM-ICPC国际大学生程序设计竞赛
-- 来源：icpc.pku.edu.cn
UPDATE portal.competition SET
    description   = '国际大学生程序设计竞赛（ICPC）由 ICPC Foundation 主办，三人一队共用一台电脑，5 小时限时解题，按解题数与罚时排名。中国赛区的网络预选赛、亚洲区域赛和全国邀请赛由 ICPC 北京总部（北京大学）组织，面向高校在校本科生。2026 赛季网络预选赛于 2026-09-06、09-12 举行，各区域赛集中在 9—11 月；2027 赛季注册与赛程以 ICPC 官网及北京总部通知为准。',
    requirements  = E'高校在校本科生（个别赛站允许研究生，以赛站规则为准）\n3 人一队，共用一台电脑，比赛时长 5 小时\n需由学校教练或院系在 ICPC／赛站平台完成队伍注册\n按解题数与罚时排名，可参加多站网络预选赛',
    signup_method = '通过学校教练或院系在 ICPC 官网／各赛站报名平台注册队伍，关注 ICPC 北京总部发布的赛季通知。',
    signup_start  = NULL,
    deadline      = NULL,
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    update_time   = now()
WHERE title = 'ACM-ICPC国际大学生程序设计竞赛';

-- 全国大学生电子设计竞赛
-- 来源：nuedc-training.com.cn、高校教务处转发通知
UPDATE portal.competition SET
    description   = '全国大学生电子设计竞赛由教育部高等教育司、工业和信息化部人事教育司主办，两年一届（奇数年全国赛）。全国统一命题、分赛区组织，3 人一队，在 4 天 3 夜半封闭条件下完成电子系统设计与制作，面向全日制在校本专科生。双数年另办赛区赛及 TI 杯模拟专题赛、瑞萨杯信息科技前沿专题赛等。2026 年赛区赛/专题赛于 2026-07-29 至 08-01 举行；第十八届（2027）全国通知尚未发布。',
    requirements  = E'全日制在校本专科生\n3 人一队，可配指导教师\n全国统一命题，在 4 天 3 夜半封闭条件下完成电子系统设计与制作\n经学校选拔后由学校统一向所在赛区报名',
    signup_method = '由本校教务处或电子类学院组织校内选拔，统一向所在赛区报名；专题赛按各赛区通知报名。',
    signup_start  = NULL,
    deadline      = NULL,
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    update_time   = now()
WHERE title = '全国大学生电子设计竞赛';

-- 全国大学生机械创新设计大赛
-- 来源：umic.moocollege.com、高校转发通知
UPDATE portal.competition SET
    description   = '全国大学生机械创新设计大赛经教育部高等教育司批准，由教育部高等学校机械学科/机械基础课程教学指导委员会与大赛组委会主办，两年一届。第十二届（2026）设常规赛与数字孪生设计挑战赛赛季，聚焦智能机电主题，全国决赛于 2026 年 7 月中下旬在哈尔滨工业大学举行。每队学生不超过 5 人、指导教师不超过 2 人，面向在校本专科生（含应届毕业生），由学校统一向赛区组委会报名。',
    requirements  = E'在校本专科生（含应届毕业生）\n每队学生不超过 5 人，指导教师不超过 2 人\n作品须围绕当年主题完成机械作品的设计与制作\n由学校统一向赛区组委会报名，经赛区预赛进入全国决赛',
    signup_method = '由本校机械类学院或教务处组织校赛，统一向所在赛区组委会报名。',
    signup_start  = NULL,
    deadline      = NULL,
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    update_time   = now()
WHERE title = '全国大学生机械创新设计大赛';

-- 全国大学生结构设计竞赛
-- 来源：structurecontest.com、西南科技大学新闻
UPDATE portal.competition SET
    description   = '全国大学生结构设计竞赛由中国高等教育学会工程教育专业委员会、高等学校土木工程学科专业指导委员会、中国土木工程学会教育工作委员会、教育部科技委环境与土木水利学部共同主办，高校轮流承办。面向土木工程等相关专业在校生，按给定赛题完成结构模型设计与加载测试，经校赛、省（分区）赛选拔进入全国总决赛。第十九届（2026）全国总决赛于 2026-10-15 至 10-18 在内蒙古科技大学举行；第二十届（2027）赛题与安排以官网通知为准。',
    requirements  = E'土木工程等相关专业在校本专科生\n每队人数与指导教师以当年竞赛通知为准\n按给定赛题完成结构模型设计与加载测试\n经校赛、省（分区）赛选拔进入全国总决赛',
    signup_method = '由本校土木类学院组织校赛，经省（分区）赛选拔后统一报名全国总决赛。',
    signup_start  = NULL,
    deadline      = NULL,
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    update_time   = now()
WHERE title = '全国大学生结构设计竞赛';

-- 全国大学生智能汽车竞赛
-- 来源：smartcarrace.com、高校转发通知
UPDATE portal.competition SET
    description   = '全国大学生智能汽车竞赛受教育部高等教育司委托创办，2020 年起由中国自动化学会主办，每年一届。设室内竞速、室外越野等多赛道，学生自主设计制作智能车并完成编程调试，面向全日制在校本专科生，经校赛、省赛选拔进入全国总决赛。第二十一届（2026）室内全国总决赛于 2026-08-21 至 08-23 在安徽大学举行，室外全国总决赛于 2026 年 12 月中下旬举行；各分赛区报名截止以赛区通知为准。',
    requirements  = E'全日制在校本专科生\n每队人数、指导教师以各赛区通知为准\n学生自主设计、制作并调试智能车参加竞速\n经校赛、省赛选拔进入全国总决赛',
    signup_method = '由本校相关学院组织校赛，统一向所在分赛区报名，具体截止时间以赛区通知为准。',
    signup_start  = NULL,
    deadline      = NULL,
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    update_time   = now()
WHERE title = '全国大学生智能汽车竞赛';

-- 中国大学生计算机设计大赛
-- 来源：jsjds.blcu.edu.cn
UPDATE portal.competition SET
    description   = '中国大学生计算机设计大赛由教育部高等学校计算机相关教学指导委员会创办，第 13 届起由大赛组织委员会主办。采用校赛—省赛—国赛三级赛制，国赛只接受省级赛推荐；设软件应用与开发、人工智能应用、数媒设计等 11 大类，面向高校在校本专科生。2026 年第十九届国赛分上海、杭州、合肥、长春、青岛、无锡六个决赛区，于 2026-07-17 至 08-20 举行；第二十届（2027）安排以官网通知为准。',
    requirements  = E'高校在校本专科生\n作品须为原创，按软件应用、人工智能、数媒设计等大类申报\n采用校赛—省赛—国赛三级赛制，国赛只接受省级赛推荐\n每队人数与指导教师以当年通知为准',
    signup_method = '先参加本校校赛，经省级赛推荐后由省级赛组委会统一向国赛报名。',
    signup_start  = NULL,
    deadline      = NULL,
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    update_time   = now()
WHERE title = '中国大学生计算机设计大赛';

-- 中国高校计算机大赛
-- 来源：c4best.cn、哈工大新闻
UPDATE portal.competition SET
    description   = '中国高校计算机大赛（C4）2016 年由教育部高等学校计算机类、软件工程、大学计算机课程教学指导委员会与全国高等学校计算机教育研究会联合创办，2020 年起由该研究会主办。下设网络技术挑战赛、大数据挑战赛、人工智能创意赛等独立赛项，各赛项分别报名、分别设奖，面向全国高校各专业在校学生。2026 年各赛项于 3—11 月陆续举行；2027 年各赛项通知以 C4 官网发布为准。',
    requirements  = E'全国高校各专业在校学生\n各赛项分别设置参赛资格与组队要求，可同时报名多个赛项\n按各赛项规则完成线上或线下比赛\n具体资格、组队与作品要求以各赛项通知为准',
    signup_method = '登录 C4 官网选择对应赛项，按该赛项通知在大赛平台注册报名。',
    signup_start  = NULL,
    deadline      = NULL,
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    update_time   = now()
WHERE title = '中国高校计算机大赛';

-- 全国大学生光电设计竞赛
-- 来源：gd.moocollege.com、高校转发通知
UPDATE portal.competition SET
    description   = '全国大学生光电设计竞赛由中国光学学会主办，设创意赛道与光学设计赛道，经分赛区选拔进入全国总决赛。面向全国高校在校生，每队 3 名学生（初创类不超过 7 人），队长须为本科生，须经学校审核推荐报名。第十四届（2026）全国总决赛于 2026-06-19 至 06-21 在长春理工大学举行，光学设计赛道报名参考截止 2026-05-08；第十五届（2027）安排以官网通知为准。',
    requirements  = E'全国高校在校生\n每队 3 名学生（初创类不超过 7 人），队长须为本科生\n可配指导教师，须经学校审核推荐\n分创意赛道与光学设计赛道，经分赛区选拔进入全国总决赛',
    signup_method = '由本校相关部门审核推荐，登录大赛官网选择赛道并按分赛区通知报名。',
    signup_start  = NULL,
    deadline      = NULL,
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    update_time   = now()
WHERE title = '全国大学生光电设计竞赛';

-- 全国大学生集成电路创新创业大赛
-- 来源：univ.ciciec.com、四川大学/武汉大学教务处通知
UPDATE portal.competition SET
    description   = '全国大学生集成电路创新创业大赛由工业和信息化部人才交流中心主办，面向集成电路相关专业学生，设 A 组（全本科生及以下）与 B 组（含研究生），每队 1—3 人、可跨校组队，分初赛、分赛区决赛、全国总决赛三级。第十届（2026）全国报名截止 2026-03-31，总决赛于 2026 年 7 月下旬在无锡举行；第十一届（2027）报名时间尚未公布，以官网通知为准。',
    requirements  = E'集成电路及相关专业在校学生\nA 组为全本科生及以下，B 组含研究生\n每队 1—3 人，可跨校组队\n分初赛、分赛区决赛、全国总决赛三级',
    signup_method = '登录大赛官网（赛氪平台）注册，按组别提交报名与参赛材料。',
    signup_start  = NULL,
    deadline      = '2026-03-31',
    contest_start = NULL,
    contest_end   = NULL,
    status        = 2,
    update_time   = now()
WHERE title = '全国大学生集成电路创新创业大赛';

-- 全国大学生金相技能大赛
-- 来源：jxds.tech、井冈山大学通知
UPDATE portal.competition SET
    description   = '全国大学生金相技能大赛在教育部高等学校材料类专业教学指导委员会指导下，由全国高校材料类院系联合主办。设“徕卡杯”金相技能大赛与“永新杯”金相大会两个赛道，考查金相试样制备与显微组织分析能力，面向材料类等相关专业本科生，须经校内选拔、赛区复赛进入全国决赛。第十五届（2026）全国报名截止 2026-03-31 18:00，决赛于 2026-07-25 至 07-29 在武汉理工大学举行；第十六届（2027）安排未公布。',
    requirements  = E'材料类等相关专业本科生\n须经校内选拔、赛区复赛进入全国决赛\n考查金相试样制备与显微组织分析能力\n三个赛道共用一张报名表，具体名额以当年通知为准',
    signup_method = '由本校材料类学院组织校内选拔，统一向大赛秘书处提交报名表。',
    signup_start  = NULL,
    deadline      = '2026-03-31',
    contest_start = '2026-07-25',
    contest_end   = '2026-07-29',
    status        = 2,
    update_time   = now()
WHERE title = '全国大学生金相技能大赛';

-- 全国大学生信息安全竞赛
-- 来源：itsec.gov.cn 2026-11-12 通知
UPDATE portal.competition SET
    description   = '全国大学生信息安全竞赛由中国信息安全测评中心、教育部高等学校网络空间安全专业教学指导委员会主办，分“作品赛”与“创新实践能力赛（CTF）”两类，面向全日制在校大学生（作品赛不含研究生），每队不超过 4 人、不可跨校组队，公益免费。第二十届创新实践能力赛暨第四届“长城杯”防护赛正在报名，报名截止 2026-12-13 24:00，线上初赛 2026-12-27；作品赛第十九届已于 2026 年 8 月结束，下届安排以官网通知为准。',
    requirements  = E'全日制在校大学生（作品赛不含研究生）\n每队不超过 4 人，不可跨校组队\n作品赛提交安全作品；创新实践能力赛为 CTF 形式\n公益免费，具体赛题与组队规则以官网通知为准',
    signup_method = '登录大赛官网注册报名；创新实践能力赛按第二十届通知在截止时间前完成报名。',
    signup_start  = NULL,
    deadline      = '2026-12-13',
    contest_start = '2026-12-27',
    contest_end   = NULL,
    status        = 1,
    update_time   = now()
WHERE title = '全国大学生信息安全竞赛';

-- 全国周培源大学生力学竞赛
-- 来源：zpy.cstam.org.cn、中国力学学会公告
UPDATE portal.competition SET
    description   = '全国周培源大学生力学竞赛由中国力学学会主办、周培源基金会支持，每两年一届（奇数年）。个人赛考查理论力学与材料力学，团体赛含理论设计与操作、基础力学实验，由组委会遴选邀请。面向高校本科生，通过所在学校统一报名，报名费每人 120 元。第十五届（2025）个人赛于 2025-05-18 举行，报名截止 2025-03-31；第十六届（2027）安排尚未公布，以中国力学学会通知为准。',
    requirements  = E'高校本科生\n个人赛考查理论力学与材料力学\n团体赛由组委会遴选邀请，含理论设计与操作、基础力学实验\n报名费每人 120 元，须通过所在学校统一报名',
    signup_method = '通过本校力学或相关学院统一报名并缴纳报名费；团体赛由组委会另行通知。',
    signup_start  = NULL,
    deadline      = NULL,
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    update_time   = now()
WHERE title = '全国周培源大学生力学竞赛';

-- 全国大学生嵌入式芯片与系统设计竞赛
-- 来源：socchina.net、四川大学/西安交大通知
UPDATE portal.competition SET
    description   = '全国大学生嵌入式芯片与系统设计竞赛由中国电子教育学会主办，设芯片应用、FPGA 创新设计、芯片设计等赛道，覆盖嵌入式系统软硬件设计与芯片应用开发，面向电子信息类等相关专业在校本科生、研究生，按赛道分组、经分赛区选拔进入全国总决赛。2026 年第九届各赛道分别报名：芯片应用赛道截止 2026-04-20、FPGA 赛道 2026-09-22、芯片设计赛道 2026-10-30；第十届（2027）各赛道时间以官网通知为准。',
    requirements  = E'电子信息类等相关专业在校本科生、研究生\n按芯片应用、FPGA 创新设计、芯片设计等赛道分组\n每队人数与指导教师以各赛道规则为准\n经分赛区选拔进入全国总决赛',
    signup_method = '登录大赛官网选择赛道报名，各赛道报名截止时间不同，以赛道通知为准。',
    signup_start  = NULL,
    deadline      = '2026-10-30',
    contest_start = NULL,
    contest_end   = NULL,
    status        = 2,
    update_time   = now()
WHERE title = '全国大学生嵌入式芯片与系统设计竞赛';

-- 全国大学生生命科学竞赛
-- 来源：culsc.cn、西安交大/遵义医科大学通知
UPDATE portal.competition SET
    description   = '全国大学生生命科学竞赛由全国大学生生命科学竞赛委员会设立组织，教育部相关教学指导委员会共同倡议指导，每年一届。设“科学探究类”（课题研究）与“创新创业类”（创业项目）两个赛道，面向生命科学相关专业本科生，经校赛、省赛/赛区选拔进入全国决赛。科学探究类第十二届（2026—2027）报名自 2026-08-01 开始，截止 2027-01-15 24:00，赛期至 2027 年 7 月；创新创业类安排以官网通知为准（个别学校通知为 2027-01-31，以官网为准）。',
    requirements  = E'生命科学相关专业本科生\n设科学探究类（课题研究）与创新创业类（创业项目）两个赛道\n科学探究类以团队形式申报，需完成研究并提交论文或报告\n经校赛、省赛或赛区选拔进入全国决赛',
    signup_method = '登录大赛官网报名；科学探究类第十二届报名截止 2027-01-15 24:00。',
    signup_start  = '2026-08-01',
    deadline      = '2027-01-15',
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    update_time   = now()
WHERE title = '全国大学生生命科学竞赛';

-- “挑战杯”中国大学生创业计划大赛
-- 来源：新华社、大连理工大学新闻
UPDATE portal.competition SET
    description   = '“挑战杯”中国大学生创业计划竞赛由共青团中央、教育部、人力资源社会保障部、中国科协等联合主办，两年一届，是全国大学生创新创业领域权威赛事。以创业计划项目参赛，设主体赛及“揭榜挂帅”“东北振兴”等专项赛，经校级初赛、省级复赛、全国终审决赛三级推报，全国不设个人报名入口。第十五届（2026）全国终审决赛于 2026-10-30 至 11-02 在大连理工大学举行；第十六届安排以全国通知为准。',
    requirements  = E'高校在校生及毕业未满一定年限的青年（以当年通知为准）\n以创业计划项目参赛，需提交商业计划书等材料\n经校级初赛、省级复赛、全国终审决赛三级推报\n全国不设个人报名入口',
    signup_method = '由本校团委组织校级初赛，经省级复赛择优推报全国终审决赛。',
    signup_start  = NULL,
    deadline      = NULL,
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    update_time   = now()
WHERE title = '“挑战杯”中国大学生创业计划大赛';

-- 全国大学生电子商务“创新、创意及创业”挑战赛
-- 来源：3chuang.net 第十七届通知
UPDATE portal.competition SET
    description   = '全国大学生电子商务“创新、创意及创业”挑战赛（三创赛）由全国电子商务产教融合创新联盟、西安交通大学主办，始于 2009 年。设常规赛（三农、工业、跨境等 9 个主题）与跨境电商、商务大数据分析、AI 电商、3D 智造电商 4 个实战赛，按校赛、省赛、全国总决赛三级进行，全日制在校专科、本科、研究生 3—5 人组队。第十七届（2026—2027）参赛队报名 2026-11-01 至 2027-01-20，校赛 2027-03-01 至 04-10，省赛 2027-04-20 至 06-20，全国总决赛 2027-07-10 至 08-10。',
    requirements  = E'全日制在校专科、本科、研究生\n3—5 人组队，可配指导教师\n设常规赛 9 个主题与跨境电商、商务大数据、AI 电商、3D 智造电商 4 个实战赛\n按校赛、省赛、全国总决赛三级进行',
    signup_method = '登录三创赛官网（3chuang.net）注册报名，参赛队报名至 2027-01-20；学校注册备案需在 2026-11-30 前完成。',
    signup_start  = '2026-11-01',
    deadline      = '2027-01-20',
    contest_start = '2027-03-01',
    contest_end   = '2027-08-10',
    status        = 1,
    official_url  = COALESCE(NULLIF(official_url, ''), 'https://www.3chuang.net/'),
    update_time   = now()
WHERE title = '全国大学生电子商务“创新、创意及创业”挑战赛';

-- 中国大学生工程实践与创新能力大赛
-- 来源：gcxl.edu.cn、电子科大/武汉科技大学通知
UPDATE portal.competition SET
    description   = '中国大学生工程实践与创新能力大赛由教育部高等教育司指导、教育部工程训练教学指导委员会主办，两年一届，设校赛、省赛、国赛三级。国赛设工程实践、智能+工程创新、虚拟仿真等赛道，面向全日制本科在校生，每队不超过 4 名学生、2 名指导教师。第十届国赛于 2027 年举行，2026 年为校赛/省赛选拔年，各省须在 2027-05-10 前完成省级复赛并上报；全国不设统一报名入口，报名时间以本校通知为准。',
    requirements  = E'全日制本科在校生\n每队不超过 4 名学生、2 名指导教师\n国赛设工程实践、智能+工程创新、虚拟仿真等赛道\n经校赛、省赛选拔进入国赛',
    signup_method = '由本校工程训练中心或教务处组织校赛，经省级复赛选拔后统一报名国赛。',
    signup_start  = NULL,
    deadline      = NULL,
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    update_time   = now()
WHERE title = '中国大学生工程实践与创新能力大赛';

-- 中国大学生服务外包创新创业大赛
-- 来源：fwwb.org.cn、贵州财经大学/北京日报
UPDATE portal.competition SET
    description   = '中国大学生服务外包创新创业大赛由教育部、商务部与无锡市人民政府主办，每年一届，列入全国高校学科竞赛排行榜。设 A 企业命题、B 创业实践、C OPC 创客、D 人工智能专项四类，全日制在校生及毕业不超过 5 年者可参赛，每队不超过 5 人、2 名指导教师。第十七届（2026）全国报名截止 2026-03-20 16:00，总决赛于 2026-08-20 至 08-22 在无锡举行；第十八届（2027）网上报名尚未公布，以官网通知为准。',
    requirements  = E'全日制在校生及毕业不超过 5 年者\n每队不超过 5 人、2 名指导教师\n设企业命题、创业实践、OPC 创客、人工智能专项四类\n具体组别与作品要求以当年通知为准',
    signup_method = '登录大赛官网注册报名，按赛题类别提交作品；全国报名时间以官网通知为准。',
    signup_start  = NULL,
    deadline      = NULL,
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    update_time   = now()
WHERE title = '中国大学生服务外包创新创业大赛';

-- “学创杯”全国大学生创业综合模拟大赛
-- 来源：xcbds.cn、西南林业大学通知
UPDATE portal.competition SET
    description   = '“学创杯”全国大学生创业综合模拟大赛由高等学校国家级实验教学示范中心联席会经济与管理学科组主办，入选中国高等教育学会竞赛排行榜。设创业综合模拟、数字营销模拟、财务决策模拟三个赛项，采用校赛、省赛、全国总决赛三级选拔，在校本科生 1—3 人组队、配 1—2 名指导教师。第十三届（2026）总决赛分赛项于 2026-10-31 至 11-22 举行；下一届报名由各校、各省自行组织，全国不设统一截止，以本校通知为准。',
    requirements  = E'在校本科生\n1—3 人组队，配 1—2 名指导教师\n设创业综合模拟、数字营销模拟、财务决策模拟三个赛项\n经校赛、省赛选拔进入全国总决赛',
    signup_method = '由本校经管类学院或教务处组织校赛，按省赛通知逐级报名。',
    signup_start  = NULL,
    deadline      = NULL,
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    official_url  = COALESCE(NULLIF(official_url, ''), 'http://www.xcbds.com'),
    update_time   = now()
WHERE title = '“学创杯”全国大学生创业综合模拟大赛';

-- iCAN大学生创新创业大赛
-- 来源：g-ican.com、重庆医科大学通知
UPDATE portal.competition SET
    description   = 'iCAN 大学生创新创业大赛由中国创造学会主办，是教育部认可的大学生竞赛目录赛事。设创新、创业、挑战三个赛道，覆盖智慧家庭、智慧农业、智慧医疗、智能制造、人工智能、生物医药、新能源新材料等方向，在校本专硕博 2—5 人组队，每队指导教师不超过 2 人。第二十届（2026）全国网络报名 2026-04-01 至 08-31，区域赛 9—10 月，全国总决赛于 2026 年 11 月中下旬举行；第二十一届安排以官网通知为准。',
    requirements  = E'在校本专科生、研究生、博士生\n2—5 人组队，每队指导教师不超过 2 人\n设创新、创业、挑战三个赛道\n作品须为原创，围绕物联网、智能硬件、人工智能等方向',
    signup_method = '登录 iCAN 官网（g-ican.com）注册报名，按赛道提交项目材料。',
    signup_start  = '2026-04-01',
    deadline      = '2026-08-31',
    contest_start = NULL,
    contest_end   = NULL,
    status        = 2,
    update_time   = now()
WHERE title = 'iCAN大学生创新创业大赛';

-- 中美青年创客大赛
-- 来源：chinaus-maker.cscse.edu.cn、云南大学通知
UPDATE portal.competition SET
    description   = '中美青年创客大赛由中华人民共和国教育部主办，中国（教育部）留学服务中心、清华大学、北京歌华传媒集团、上海张江科学城等承办，2014 年创办。以“共创未来”为主题，设主赛道与职业院校分赛道，围绕社区、教育、环保、健康等领域征集产品原型，18—40 岁青年组成不超过 5 人团队参赛，不收报名费。2026 年分赛区选拔于 4—6 月进行，总决赛及颁奖 2026-07-28 至 07-31；2027 年报名由各分赛区自行组织，以官网通知为准。',
    requirements  = E'18—40 岁青年\n团队不超过 5 人\n围绕社区、教育、环保、健康等领域提交产品原型\n不收报名费，分主赛道与职业院校分赛道',
    signup_method = '通过所在分赛区报名并参加选拔，具体截止时间以各分赛区通知为准。',
    signup_start  = NULL,
    deadline      = NULL,
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    official_url  = COALESCE(NULLIF(official_url, ''), 'https://chinaus-maker.cscse.edu.cn/'),
    update_time   = now()
WHERE title = '中美青年创客大赛';

-- 全国大学生物流设计大赛
-- 来源：中国物流与采购联合会竞赛平台、贵州财经大学通知
UPDATE portal.competition SET
    description   = '全国大学生物流设计大赛由教育部高等学校物流管理与工程类专业教学指导委员会指导、中国物流与采购联合会主办，两年一届。分本科组、研究生组，基于大赛案例进行物流方案设计，经初赛、复赛、决赛评审；本科组每队 5 人、每校限 2 队，研究生组 3—5 人、每校限 1 队，均不得跨校组队。第九届（2025）全国报名截止 2025-04-29 16:00，决赛于 2025 年 7—8 月举行；第十届（2027）全国通知尚未发布，2026 年为各省省赛选拔年。',
    requirements  = E'本科组与研究生组分开评审\n本科组每队 5 人、每校限 2 队；研究生组 3—5 人、每校限 1 队\n均不得跨校组队\n基于大赛案例完成物流方案设计',
    signup_method = '由本校物流类学院统一组织报名，经初赛、复赛、决赛逐级评审。',
    signup_start  = NULL,
    deadline      = NULL,
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    official_url  = COALESCE(NULLIF(official_url, ''), 'http://dspt.clppx.org.cn/pkIndex/wlsj/wlsjdshome'),
    update_time   = now()
WHERE title = '全国大学生物流设计大赛';

-- 未来设计师·全国高校数字艺术设计大赛
-- 来源：ncda.org.cn 第十四届通知
UPDATE portal.competition SET
    description   = '未来设计师·全国高校数字艺术设计大赛（NCDA）由大赛组委会、民政部直管智惠乡村志愿服务中心主办，每年一届，入选全国高校学科竞赛排行榜。设非命题、产教融合/创新创业、公益、挑战四大赛道，构建校赛、省赛、国赛、国际赛链条，普通高校在读大学生及教师以院系为单位参赛。第十四届（2026）报名自 2026-03-30 启动，投稿截止 2026-06-20 24:00，校方审核截止 2026-06-25；第十五届（2027）安排以官网通知为准。',
    requirements  = E'普通高校在读大学生及教师\n以院系为单位组织参赛\n设非命题、产教融合/创新创业、公益、挑战四大赛道\n作品须为原创，按赛道要求提交',
    signup_method = '登录 NCDA 官网注册，由院系审核后提交作品；投稿截止以当年通知为准。',
    signup_start  = '2026-03-30',
    deadline      = '2026-06-20',
    contest_start = '2026-07-01',
    contest_end   = '2026-08-26',
    status        = 2,
    update_time   = now()
WHERE title = '未来设计师·全国高校数字艺术设计大赛';

-- 中国好创意暨全国数字艺术设计大赛
-- 来源：cdec.org.cn、常州工学院通知
UPDATE portal.competition SET
    description   = '中国好创意暨全国数字艺术设计大赛由中国电子视像行业协会主办、协会数字影像创意工作委员会承办，面向高校师生的数字艺术与设计类综合赛事。采用校级—省级—全国三级赛制，设常规赛道（约 24 类）与专项赛道，分高职、本科、研究生及教师单元，可团队或个人参赛。第二十届（2026）报名自 2025-10-20 开始，常规赛道截止 2026-06-30 17:00，国赛评审 2026-07-24 至 07-30；第二十一届（2027）尚未启动。',
    requirements  = E'高校师生，分高职、本科、研究生及教师单元\n可团队或个人参赛\n设常规赛道（约 24 类）与专项赛道\n作品须为原创，具体分类与规格以当年通知为准',
    signup_method = '登录大赛官网（cdec.org.cn）注册并按要求提交作品。',
    signup_start  = '2025-10-20',
    deadline      = '2026-06-30',
    contest_start = '2026-07-24',
    contest_end   = '2026-07-30',
    status        = 2,
    update_time   = now()
WHERE title = '中国好创意暨全国数字艺术设计大赛';

-- 全国大学生工业设计大赛
-- 来源：cuidc.net、中国教育在线
UPDATE portal.competition SET
    description   = '全国大学生工业设计大赛由教育部高等教育司、广东省教育厅指导，全国工业设计一流专业建设协同创新平台等主办，广州美术学院承办，两年一届，是我国工业设计领域国家级权威赛事。面向高校工业设计及相关专业学生，经校赛、省赛选拔进入全国评审。第八届（2026）全国报名截止 2026-07-31，国赛终评及颁奖于 2026-11-21 在广州美术学院举行；第九届预计 2028 年举办，以官网通知为准。',
    requirements  = E'高校工业设计及相关专业学生\n经校赛、省赛选拔进入全国评审\n作品须围绕产品与产业需求完成工业设计创新\n每队人数与提交规格以当年通知为准',
    signup_method = '由本校工业设计院系组织校赛，按赛区通知报名并提交作品。',
    signup_start  = NULL,
    deadline      = '2026-07-31',
    contest_start = '2026-11-21',
    contest_end   = '2026-11-21',
    status        = 2,
    update_time   = now()
WHERE title = '全国大学生工业设计大赛';

-- 米兰设计周-中国高校设计学科师生优秀作品展
-- 来源：milan-aap.org.cn、西安交通工程学院通知
UPDATE portal.competition SET
    description   = '米兰设计周-中国高校设计学科师生优秀作品展由中国教育国际交流协会、中国高等教育学会联合发起并主办，2016 年起举办，面向高校设计学科师生及青年设计师。设非命题（作品创作类、学术论文类）、命题、专项三类赛项，按校赛、省赛、国赛三级评审。第十一届（2027）征稿启事已于 2026-10-10 发布，报名期至 2027 年 4 月（部分渠道标注 2027-04-30，具体以官网为准）；省赛评审 2027 年 4—5 月，国赛评审 5—6 月。',
    requirements  = E'高校设计学科师生及青年设计师\n设非命题（作品创作类、学术论文类）、命题、专项三类赛项\n按校赛、省赛、国赛三级评审\n作品须为原创，具体规格以征稿启事为准',
    signup_method = '登录大赛官网注册报名并提交作品，第十一届报名期至 2027 年 4 月。',
    signup_start  = NULL,
    deadline      = '2027-04-30',
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    update_time   = now()
WHERE title = '米兰设计周-中国高校设计学科师生优秀作品展';

-- 全国大学生花园设计建造竞赛
-- 来源：landscape-caup.tongji.edu.cn、湖南工学院通知
UPDATE portal.competition SET
    description   = '全国大学生花园设计建造竞赛由中国风景园林学会指导，北京林业大学主办，同济大学建筑与城市规划学院等承办，聚焦社区更新与共建实践（官网信息发布页为同济大学景观学系网站）。面向高校在校学生组队参赛，团队 3—7 人并配 1 名指导教师，作品经方案评审后择优落地建造。2026 年第二届社区花园赛道以“共同关切”为主题，报名截止 2026-10-20，作品提交截止 2026-10-28，11 月完成评审；下一届安排以主办方通知为准。',
    requirements  = E'高校在校学生组队参赛\n团队 3—7 人，配 1 名指导教师\n围绕社区更新与共建实践完成花园方案设计\n作品经方案评审后择优落地建造',
    signup_method = '按主办方通知组队报名并提交设计方案，2026 年第二届报名截止 2026-10-20。',
    signup_start  = NULL,
    deadline      = '2026-10-20',
    contest_start = NULL,
    contest_end   = NULL,
    status        = 2,
    official_url  = COALESCE(NULLIF(official_url, ''), 'https://landscape-caup.tongji.edu.cn/'),
    update_time   = now()
WHERE title = '全国大学生花园设计建造竞赛';

-- 两岸新锐设计竞赛·华灿奖
-- 来源：huacanjiang.com、中国教育在线
UPDATE portal.competition SET
    description   = '两岸新锐设计竞赛·华灿奖由中国高等教育学会、中华中山文化交流协会主办，民革中央联络部等承办，面向海峡两岸及港澳、海外华人高校师生和 45 周岁以下青年设计师。设创意赛道（视觉传达、空间、产品、数媒、时尚、交叉创新 6 个领域）与定向主题赛道。第十一届（2026）报名自 2026-10-19 开放，创意赛道大陆赛区截止 2026-11-27 17:00，定向主题赛道至 2027-03-05 17:00，港澳台及海外赛区至 2026-12-29；总决赛 2027 年 3—4 月。',
    requirements  = E'海峡两岸及港澳、海外华人高校师生\n45 周岁以下青年设计师\n设创意赛道（6 个领域）与定向主题赛道\n作品须为原创，按赛道要求提交',
    signup_method = '登录华灿奖官网（huacanjiang.com）注册报名；创意赛道大陆赛区截止 2026-11-27 17:00。',
    signup_start  = '2026-10-19',
    deadline      = '2026-11-27',
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    official_url  = COALESCE(NULLIF(official_url, ''), 'http://www.huacanjiang.com/'),
    update_time   = now()
WHERE title = '两岸新锐设计竞赛·华灿奖';

-- 中华经典诵写讲大赛
-- 来源：jdsxj.eduyun.cn、南开大学通知
UPDATE portal.competition SET
    description   = '中华经典诵写讲大赛是由教育部、国家语委主办的全国性公益赛事，旨在弘扬中华优秀语言文化。设“诵读中国”诵读、“诗教中国”讲解、“笔墨中国”书写、“印记中国”篆刻四个赛项，面向大中小学校师生及社会人员分组参赛，须先在官网完成在线测评。第八届（2026）以“赓续文脉，典耀中华”为主题，各省市及校赛报名多集中在 2026 年 6—8 月，全国赛事于 2026-09-30 前完成；第九届（2027）安排以官网通知为准。',
    requirements  = E'大中小学校师生及社会人员，分组参赛\n设诵读、讲解、书写、篆刻四个赛项\n须先在官网完成在线测评\n具体组别与作品要求以当年通知为准',
    signup_method = '登录大赛官网（jdsxj.eduyun.cn）完成在线测评后，按各省或学校通知报名提交作品。',
    signup_start  = NULL,
    deadline      = NULL,
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    update_time   = now()
WHERE title = '中华经典诵写讲大赛';

-- “21世纪杯”全国英语演讲比赛
-- 来源：contest.i21st.cn、东南大学通知
UPDATE portal.competition SET
    description   = '“21世纪杯”全国英语演讲比赛由中国日报社主办、英文《21世纪报》承办，1996 年创办，是国际公共演讲比赛（IPSC）中国区唯一选拔赛。设大学组、青年组，大学组限中国籍全日制本科在校生，分校园选拔/地区初赛、地区半决赛/决赛、全国半决赛/总决赛三阶段。第三十一届（2026）校园选拔于 2026 年 1—5 月进行，全国半决赛/总决赛于 2026 年 10 月举行；第三十二届（2027）报名由各校自行组织，以官网通知为准。',
    requirements  = E'大学组限中国籍全日制本科在校生\n分校园选拔/地区初赛、地区半决赛/决赛、全国半决赛/总决赛三阶段\n演讲主题与提交材料以当年通知为准\n青年组等组别资格以官网规则为准',
    signup_method = '通过本校校园选拔或地区初赛报名，登录 21 世纪杯官网查看赛程。',
    signup_start  = NULL,
    deadline      = NULL,
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    update_time   = now()
WHERE title = '“21世纪杯”全国英语演讲比赛';

-- 全国职业院校技能大赛
-- 来源：moe.gov.cn 教职成函〔2026〕6 号、chinaskills-jsw.org
UPDATE portal.competition SET
    description   = '全国职业院校技能大赛由教育部牵头、多部委联合主办，2024 年起升级为“世界职业院校技能大赛”，双数年举办。2026 年设 43 个赛道并首增中华传统技艺赛道，主题“技炫青春 能创未来”，分中职组、高职组、国际组，经省级选拔后由学校统一报名。2026 年国内参赛队第一阶段填报于 2026-08-21 开始，第二阶段截止 2026-09-10，冠军总决赛于 2026-10-16 在天津举行；下一届安排以教育部通知为准。',
    requirements  = E'中职组、高职组、国际组分开比赛\n经省级选拔后由学校统一报名\n2026 年设 43 个赛道，含中华传统技艺赛道\n具体赛项资格以赛道规程为准',
    signup_method = '由本校教务处或二级学院组织省级选拔，统一在赛事报名系统填报。',
    signup_start  = '2026-08-21',
    deadline      = '2026-09-10',
    contest_start = '2026-10-16',
    contest_end   = '2026-10-16',
    status        = 2,
    update_time   = now()
WHERE title = '全国职业院校技能大赛';

-- 世界技能大赛
-- 来源：worldskills.org、世界技能大赛中国组委会
UPDATE portal.competition SET
    description   = '世界技能大赛由世界技能组织（WorldSkills International）主办，两年一届，覆盖建筑、制造、信息通信、运输物流、社会服务等六大类技能项目。中国选手由设于人力资源社会保障部的世界技能大赛中国组委会组织，须经地方/院校竞赛、全国技能大赛世赛选拔项目、国家集训队、集中考核逐级产生，不接受个人报名；多数项目限 22 岁以下、部分限 25 岁以下。第四十八届（2026）于 2026-09-22 至 09-27 在上海举行；第四十九届（2028）将于 2028-11-15 至 11-20 在日本爱知举行。',
    requirements  = E'不设公开报名，须逐级选拔\n多数项目限 22 岁以下，部分项目限 25 岁以下\n一生仅可参加一次世赛\n中国选手经院校/地方竞赛、全国选拔、国家集训队、集中考核产生',
    signup_method = '不接受个人报名；关注世界技能大赛中国组委会及本校技能竞赛选拔通知。',
    signup_start  = NULL,
    deadline      = NULL,
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    update_time   = now()
WHERE title = '世界技能大赛';

-- 码蹄杯全国职业院校程序设计大赛
-- 来源：matiji.net、常州大学/河北工程大学通知
UPDATE portal.competition SET
    description   = '码蹄杯全国职业院校程序设计大赛由全国高等学校计算机教育研究会主办，入选中国高等教育学会竞赛排行榜。设本科院校、职业院校、青少年挑战三个赛道；职业院校赛道面向职教本科、高职高专、技师学院、中职及技工院校全日制在籍学生，个人赛、OJ 在线判题、ACM 赛制，初赛 3 小时，可报多场并按最优成绩晋级。第八届（2026）职业院校赛道初赛于 2026-03-21、04-25、05-23 举行；第九届（2027）各场次与报名时间以官网通知为准。',
    requirements  = E'职业院校赛道面向职教本科、高职高专、技师学院、中职及技工院校全日制在籍学生\n个人赛，OJ 在线判题，ACM 赛制\n初赛 3 小时，可报多场并按最优成绩晋级\n另设本科院校、青少年挑战赛道',
    signup_method = '登录码蹄杯官网（matiji.net/matibei）注册，按场次报名参赛。',
    signup_start  = NULL,
    deadline      = NULL,
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    official_url  = COALESCE(NULLIF(official_url, ''), 'https://matiji.net/matibei'),
    update_time   = now()
WHERE title = '码蹄杯全国职业院校程序设计大赛';

-- “西门子杯”中国智能制造挑战赛
-- 来源：siemenscup-cimc.org.cn、中北大学通知
UPDATE portal.competition SET
    description   = '“西门子杯”中国智能制造挑战赛是教育部与西门子（中国）战略合作框架下的国家 A 类赛事，全国竞赛秘书处挂靠北京化工大学。面向自动化、电气、机械、计算机等相关学科本专科生和研究生，设工程设计与应用、创新研发、工程思政类赛项，分本科组与高职组，以队参赛（1—3 人、1—2 名指导教师），各校自行组织校赛。第二十届（2026）全国报名组队截止 2026-05-31，全国初赛 2026 年 7 月、总决赛 2026 年 8 月；第二十一届（2027）安排未公布。',
    requirements  = E'自动化、电气、机械、计算机等相关学科本专科生和研究生\n1—3 人组队，配 1—2 名指导教师\n分本科组与高职组，设工程设计与应用、创新研发、工程思政类赛项\n各校自行组织校赛，不限进入初赛队伍数',
    signup_method = '登录 CIMC 官网注册报名，并参加本校组织的校赛选拔。',
    signup_start  = NULL,
    deadline      = '2026-05-31',
    contest_start = NULL,
    contest_end   = NULL,
    status        = 2,
    update_time   = now()
WHERE title = '“西门子杯”中国智能制造挑战赛';

-- “科云杯”全国大学生财会职业能力大赛
-- 来源：match.xmkeyun.com.cn、中国地质大学（北京）/中北大学通知
UPDATE portal.competition SET
    description   = '“科云杯”全国大学生财会职业能力大赛由中国商业会计学会、大赛组织委员会主办，厦门科云信息科技有限公司承办。分本科组、高职组、研究生组，4 人团队赛（1—2 名指导教师），设业财税信息处理、智能化财务应用（财务机器人/BI/Python/AI 智能体）两个环节，以院校为单位组队、不得跨校，须先经校内选拔。第十一届（2026）本科组全国网络选拔赛于 2026-11-21 举行，全国总决赛 2026-12-19（线上）；全国不设统一报名截止，以本校通知为准。',
    requirements  = E'本科组、高职组、研究生组分开比赛\n4 人团队，配 1—2 名指导教师\n以院校为单位组队，不得跨校\n须先经校内选拔',
    signup_method = '由本校财会类学院组织校内选拔，以院校为单位在赛事平台报名。',
    signup_start  = NULL,
    deadline      = NULL,
    contest_start = '2026-11-21',
    contest_end   = '2026-12-19',
    status        = 1,
    official_url  = COALESCE(NULLIF(official_url, ''), 'http://match.xmkeyun.com.cn'),
    update_time   = now()
WHERE title = '“科云杯”全国大学生财会职业能力大赛';

-- 百度之星程序设计大赛
-- 来源：astar.baidu.com、云南大学通知
UPDATE portal.competition SET
    description   = '百度之星程序设计大赛由百度公司主办，面向高校学生和编程爱好者。初赛不限年龄身份，初赛 3 小时 8 题、决赛 5 小时 12 题，支持 C/C++、Python、Java；初赛按比例设省赛金银铜奖，社会人士可参赛但不进决赛、可申请“打星”。第二十二届（2026）初赛于 2026-08-23、09-19 线上举行，总决赛时间待定；第二十三届（2027）安排以官网通知为准。',
    requirements  = E'初赛不限年龄身份\n总决赛限全日制在校研究生、本科、高职高专及中小学生\n初赛 3 小时 8 题，决赛 5 小时 12 题\n社会人士可参赛但不进决赛，可申请“打星”',
    signup_method = '登录百度之星官网（astar.baidu.com）注册，按初赛场次报名。',
    signup_start  = NULL,
    deadline      = NULL,
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    update_time   = now()
WHERE title = '百度之星程序设计大赛';

-- 全国大学生语言文字能力大赛
-- 来源：yywz.org.cn、浙江外国语学院通知
UPDATE portal.competition SET
    description   = '全国大学生语言文字能力大赛由中国语文报刊协会读写教学分会主办，面向全国在校研究生、本科、高职高专学生，不限专业，分专业组、非专业组、专科生组。省赛考选词填空、文言文阅读、判断及单选多选，决赛考命题写作、普通话朗读、硬笔书写，报名费 49 元。第八届（2026）主赛报名截止 2026-06-05 17:00，省赛 2026-06-06 至 06-07，全国决赛 2026-06-27 至 06-28；规范字专项赛报名已于 2026-11-20 截止，写作专项赛报名截止 2026-11-27 12:00。',
    requirements  = E'全国在校研究生、本科、高职高专学生，不限专业\n分专业组、非专业组、专科生组\n省赛考选词填空、文言文阅读、判断及单选多选\n决赛考命题写作、普通话朗读、硬笔书写；报名费 49 元',
    signup_method = '登录大赛官网（yywz.org.cn）注册报名并缴费，按省赛、决赛通知参赛。',
    signup_start  = NULL,
    deadline      = '2026-11-27',
    contest_start = NULL,
    contest_end   = NULL,
    status        = 1,
    official_url  = COALESCE(NULLIF(official_url, ''), 'http://www.yywz.org.cn/'),
    update_time   = now()
WHERE title = '全国大学生语言文字能力大赛';

-- 全球校园人工智能算法精英大赛
-- 来源：aicomp.cn 第八届通知
UPDATE portal.competition SET
    description   = '全球校园人工智能算法精英大赛由大赛组委会主办，秘书处设在江苏省人工智能学会（南京大学鼓楼校区），位列全国普通高校学科竞赛排行榜。面向全球高校及科研机构在读研究生、本科、专科生，设算法挑战、创新、应用、主题、产业命题、专项 6 大赛道，采用“赛区制”与“赛马制”两种三级赛制，跨校组队无效。第八届（2026）报名自 2026-04-28 开放，赛区制省赛报名截止 2026-10-15 20:00，总决赛计划 2026 年 11 月中下旬举行；第九届（2027）安排以官网通知为准。',
    requirements  = E'全球高校及科研机构在读研究生、本科、专科生\n跨校组队无效\n设算法挑战、创新、应用、主题、产业命题、专项 6 大赛道\n采用赛区制与赛马制两种三级赛制',
    signup_method = '登录大赛官网（aicomp.cn）注册报名，按所选赛道参加校赛、省赛和总决赛。',
    signup_start  = '2026-04-28',
    deadline      = '2026-10-15',
    contest_start = NULL,
    contest_end   = NULL,
    status        = 2,
    update_time   = now()
WHERE title = '全球校园人工智能算法精英大赛';

DO $$
DECLARE
    filled INT;
BEGIN
    SELECT COUNT(*) INTO filled FROM portal.competition WHERE description IS NOT NULL AND description <> '';
    RAISE NOTICE '已填写介绍的赛事数：%', filled;
END $$;

SELECT id, title, signup_start, deadline, contest_start, contest_end, status,
       official_url, char_length(description) AS desc_len
  FROM portal.competition
 WHERE title IN (
   '“挑战杯”全国大学生课外学术科技作品竞赛',
   'ACM-ICPC国际大学生程序设计竞赛',
   '全国大学生电子设计竞赛',
   '全国大学生机械创新设计大赛',
   '全国大学生结构设计竞赛',
   '全国大学生智能汽车竞赛',
   '中国大学生计算机设计大赛',
   '中国高校计算机大赛',
   '全国大学生光电设计竞赛',
   '全国大学生集成电路创新创业大赛',
   '全国大学生金相技能大赛',
   '全国大学生信息安全竞赛',
   '全国周培源大学生力学竞赛',
   '全国大学生嵌入式芯片与系统设计竞赛',
   '全国大学生生命科学竞赛',
   '“挑战杯”中国大学生创业计划大赛',
   '全国大学生电子商务“创新、创意及创业”挑战赛',
   '中国大学生工程实践与创新能力大赛',
   '中国大学生服务外包创新创业大赛',
   '“学创杯”全国大学生创业综合模拟大赛',
   'iCAN大学生创新创业大赛',
   '中美青年创客大赛',
   '全国大学生物流设计大赛',
   '未来设计师·全国高校数字艺术设计大赛',
   '中国好创意暨全国数字艺术设计大赛',
   '全国大学生工业设计大赛',
   '米兰设计周-中国高校设计学科师生优秀作品展',
   '全国大学生花园设计建造竞赛',
   '两岸新锐设计竞赛·华灿奖',
   '中华经典诵写讲大赛',
   '“21世纪杯”全国英语演讲比赛',
   '全国职业院校技能大赛',
   '世界技能大赛',
   '码蹄杯全国职业院校程序设计大赛',
   '“西门子杯”中国智能制造挑战赛',
   '“科云杯”全国大学生财会职业能力大赛',
   '百度之星程序设计大赛',
   '全国大学生语言文字能力大赛',
   '全球校园人工智能算法精英大赛'
 )
 ORDER BY id;
