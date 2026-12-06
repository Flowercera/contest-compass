from datetime import date

from sqlalchemy.ext.asyncio import AsyncSession

from .models import Competition
from .repository import CompetitionRepository
from .schemas import CompetitionResponse

LEVEL_CODES = {"省级": 1, "国家级": 2, "国际级": 3}
CATEGORY_CODES = {
    "学科竞赛": 1,
    "创新创业": 2,
    "设计创意": 3,
    "文体活动": 4,
    "职业技能": 5,
    "其他": 6,
}
LEVEL_LABELS = {code: label for label, code in LEVEL_CODES.items()}
CATEGORY_LABELS = {code: label for label, code in CATEGORY_CODES.items()}


def _to_response(competition: Competition) -> CompetitionResponse:
    return CompetitionResponse(
        id=competition.id,
        title=competition.title,
        level=LEVEL_LABELS.get(competition.level, str(competition.level)),
        category=CATEGORY_LABELS.get(competition.category, str(competition.category)),
        organizer=competition.organizer,
        description=competition.description,
        registration_method=competition.signup_method,
        deadline=competition.deadline,
        official_url=competition.official_url,
        audience=competition.audience,
        has_documents=bool(competition.knowledge_file),
    )


class CompetitionService:
    def __init__(self, session: AsyncSession):
        self.session = session
        self.repository = CompetitionRepository(session)

    async def list_competitions(self, category: str | None = None) -> list[CompetitionResponse]:
        code = None
        if category:
            code = CATEGORY_CODES.get(category)
            if code is None:
                return []
        competitions = await self.repository.query_by_category(code)
        return [_to_response(item) for item in competitions]

    async def query_page(
        self,
        category: str | None,
        keyword: str | None,
        page: int,
        page_size: int,
    ) -> tuple[list[CompetitionResponse], int]:
        code = None
        if category:
            code = CATEGORY_CODES.get(category)
            if code is None:
                return [], 0
        competitions, total = await self.repository.find_page(code, keyword, page, page_size)
        return [_to_response(item) for item in competitions], total

    async def list_candidates(
        self,
        categories: list[str],
        level: str | None,
        deadline_before: date | None,
        limit_per_category: int,
    ) -> list[CompetitionResponse]:
        level_code = None
        if level:
            level_code = LEVEL_CODES.get(level)
            if level_code is None:
                return []

        candidates: list[CompetitionResponse] = []
        for category in dict.fromkeys(categories):
            code = CATEGORY_CODES.get(category)
            if code is None:
                continue
            competitions = await self.repository.find_candidates(
                category=code,
                level=level_code,
                deadline_before=deadline_before,
                limit=limit_per_category,
            )
            candidates.extend(_to_response(item) for item in competitions)
        return candidates
