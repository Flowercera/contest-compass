"""按入学年级与身份推算当前在读阶段。

grade 形如“24级”（入学年份后两位），education 为 本科生 / 研究生 / 专科生。
由中国高校通行学制与“学年 9 月起算”规则计算，避免交由模型自行推算而出错。
"""

import re
from datetime import date

# 学制上限（年）：超出视为可能已毕业
MAX_YEARS = {"本科生": 5, "专科生": 3, "研究生": 4}
STAGE_PREFIX = {"本科生": "大", "专科生": "专科", "研究生": "研究生"}

_GRADE_RE = re.compile(r"^(\d{2})级$")
_CN_NUM = "一二三四五六七八九"


def compute_current_stage(grade: str, education: str, today: date | None = None) -> str:
    """返回如“大三年级上学期（大三上）”的描述；信息不足时返回空字符串。"""
    match = _GRADE_RE.match((grade or "").strip())
    if not match or education not in MAX_YEARS:
        return ""

    today = today or date.today()
    enroll_year = 2000 + int(match.group(1))
    # 学年从 9 月起算：9–12 月属当年起始学年，1–8 月属上一年起始学年
    start_year = today.year if today.month >= 9 else today.year - 1
    study_year = start_year - enroll_year + 1

    if study_year < 1:
        return f"{education}{grade}（尚未入学）"
    if study_year > MAX_YEARS[education]:
        return f"{education}{grade}（按学制可能已毕业）"

    if today.month == 8:
        term = ""
    elif today.month >= 9 or today.month == 1:
        term = "上"
    else:
        term = "下"

    if education == "研究生":
        return f"研究生第{study_year}学年" + (f"{term}学期" if term else "")

    num = _CN_NUM[study_year - 1]
    prefix = STAGE_PREFIX[education]
    return f"{prefix}{num}年级{term}学期（{prefix}{num}{term}）"
