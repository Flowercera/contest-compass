from datetime import date

from app.common.schemas import BaseSchema


class CompetitionResponse(BaseSchema):
    """赛事响应结果（级别与类别已转为中文）"""

    id: int
    title: str
    level: str
    category: str
    organizer: str
    description: str | None
    registration_method: str | None
    deadline: date | None
    official_url: str | None
    audience: str | None
    has_documents: bool = False
