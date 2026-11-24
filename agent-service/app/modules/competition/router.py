from datetime import date

from fastapi import APIRouter, Depends, Query
from sqlalchemy.ext.asyncio import AsyncSession

from app.common.schemas import PageResult
from app.infra.portal_database import get_portal_session

from .schemas import CompetitionResponse
from .service import CompetitionService

router = APIRouter(prefix="/api/v1/competitions", tags=["赛事管理相关接口"])


def get_competition_service(session: AsyncSession = Depends(get_portal_session)):
    yield CompetitionService(session)


@router.get("", response_model=list[CompetitionResponse])
async def list_competitions(
    category: str | None = None,
    service: CompetitionService = Depends(get_competition_service),
) -> list[CompetitionResponse]:
    return await service.list_competitions(category)


@router.get("/page", response_model=PageResult[CompetitionResponse])
async def query_competitions_page(
    category: str | None = None,
    keyword: str | None = None,
    page: int = 1,
    page_size: int = 20,
    service: CompetitionService = Depends(get_competition_service),
):
    items, total = await service.query_page(category, keyword, page, page_size)
    return PageResult[CompetitionResponse](
        items=items,
        page=page,
        page_size=page_size,
        total=total,
    )


@router.get("/candidates", response_model=list[CompetitionResponse])
async def list_candidates(
    categories: list[str] = Query(min_length=1),
    level: str | None = None,
    deadline_before: date | None = None,
    limit_per_category: int = 5,
    service: CompetitionService = Depends(get_competition_service),
) -> list[CompetitionResponse]:
    return await service.list_candidates(
        categories=categories,
        level=level,
        deadline_before=deadline_before,
        limit_per_category=limit_per_category,
    )
