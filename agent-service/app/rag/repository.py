from sqlalchemy import delete, select
from sqlalchemy.ext.asyncio import AsyncSession

from app.rag.models import ParentChunk


class ParentChunkRepository:
    def __init__(self, session: AsyncSession):
        self.session = session

    async def delete_by_competition(self, competition_id: int) -> None:
        await self.session.execute(
            delete(ParentChunk).where(ParentChunk.competition_id == competition_id)
        )

    def add_all(self, chunks: list[ParentChunk]) -> None:
        self.session.add_all(chunks)

    async def query_by_ids(self, ids: list[str]) -> list[ParentChunk]:
        result = await self.session.scalars(
            select(ParentChunk).where(ParentChunk.id.in_(ids))
        )
        return list(result.all())
