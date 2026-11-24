from datetime import date

from fastapi.encoders import jsonable_encoder
from langchain_core.tools import tool

from app.infra.portal_database import PortalSessionFactory
from app.modules.competition.service import CompetitionService


@tool
async def query_candidate_competitions(
    categories: list[str],
    level: str | None = None,
    deadline_before: date | None = None,
    limit_per_category: int = 5,
):
    """
    根据赛事类别和条件查询可用于推荐的候选赛事。当用户咨询具体赛事或需要赛事推荐时使用。

    Args:
        categories: 赛事类别列表，可选值为 学科竞赛、创新创业、设计创意、文体活动、职业技能、其他。
        level: 赛事级别，可选值为 省级、国家级、国际级；不传表示不限级别。
        deadline_before: 报名截止日期上限，只返回截止日期不晚于该日期的赛事；不传表示不限。
        limit_per_category: 每个类别最多返回的赛事数量，默认 5。
    """
    async with PortalSessionFactory() as session:
        service = CompetitionService(session)
        competitions = await service.list_candidates(
            categories=categories,
            level=level,
            deadline_before=deadline_before,
            limit_per_category=limit_per_category,
        )
        data = jsonable_encoder(competitions)

    for item in data:
        item["detail_url"] = f"/detail/{item['id']}"
    return data
