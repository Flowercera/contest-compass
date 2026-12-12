// 学生资料枚举：年级为入学年份后两位（如 24级），身份为学历层次。
// 年级与身份共同决定在读阶段，AI 顾问据此推算（如 24级本科生 + 当前日期 → 大三上）。
export const GRADE_OPTIONS = Array.from({ length: 8 }, (_, i) => `${20 + i}级`)
export const EDUCATION_OPTIONS = ['本科生', '研究生', '专科生']
