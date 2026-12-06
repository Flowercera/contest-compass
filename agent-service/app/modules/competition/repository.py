from datetime import date

from sqlalchemy import func, select
from sqlalchemy.ext.asyncio import AsyncSession

from .models import Competition

PUBLISHED_STATUS = 1


class CompetitionRepository:
    def __init__(self, session: AsyncSession):
        self.session = session

    async def query_by_category(self, category: int | None = None) -> list[Competition]:
        conditions = [Competition.status == PUBLISHED_STATUS]
        if category:
            conditions.append(Competition.category == category)

        competitions = await self.session.scalars(
            select(Competition)
            .where(*conditions)
            .order_by(Competition.id.asc())
        )
        return list(competitions.all())

    async def query_with_knowledge(self) -> list[Competition]:
        """只返回已发布且配置了知识库文件的赛事，供 RAG 入库脚本遍历。"""
        competitions = await self.session.scalars(
            select(Competition)
            .where(
                Competition.status == PUBLISHED_STATUS,
                Competition.knowledge_file.is_not(None),
                Competition.knowledge_file != "",
            )
            .order_by(Competition.id.asc())
        )
        return list(competitions.all())

    async def get_knowledge_file(self, competition_id: int) -> str | None:
        return await self.session.scalar(
            select(Competition.knowledge_file).where(Competition.id == competition_id)
        )

    async def find_candidates(
        self,
        category: int,
        level: int | None,
        deadline_before: date | None,
        limit: int,
    ) -> list[Competition]:
        conditions = [
            Competition.status == PUBLISHED_STATUS,
            Competition.category == category,
        ]
        if level:
            conditions.append(Competition.level == level)
        if deadline_before is not None:
            conditions.append(Competition.deadline <= deadline_before)

        competitions = await self.session.scalars(
            select(Competition)
            .where(*conditions)
            .order_by(
                Competition.deadline.asc().nullslast(),
                Competition.id.asc(),
            )
            .limit(limit)
        )
        return list(competitions.all())

    async def find_page(
        self,
        category: int | None,
        keyword: str | None,
        page: int,
        page_size: int,
    ) -> tuple[list[Competition], int]:
        conditions = [Competition.status == PUBLISHED_STATUS]
        if category:
            conditions.append(Competition.category == category)
        if keyword:
            conditions.append(Competition.title.ilike(f"%{keyword}%"))

        total = await self.session.scalar(
            select(func.count()).select_from(Competition).where(*conditions)
        )

        competitions = await self.session.scalars(
            select(Competition)
            .where(*conditions)
            .order_by(Competition.id.asc())
            .offset((page - 1) * page_size)
            .limit(page_size)
        )
        return list(competitions.all()), total or 0
