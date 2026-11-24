from collections.abc import AsyncGenerator

from sqlalchemy.ext.asyncio import (
    AsyncEngine,
    AsyncSession,
    async_sessionmaker,
    create_async_engine,
)

from app.core.config import settings
from app.core.logging import get_logger

logger = get_logger(__name__)

engine: AsyncEngine = create_async_engine(
    settings.portal_db.url,
    echo=settings.portal_db.echo,
    pool_size=settings.db.pool_size,
    max_overflow=settings.db.max_overflow,
    pool_recycle=settings.db.pool_recycle,
    pool_pre_ping=True,
)

PortalSessionFactory = async_sessionmaker(
    bind=engine,
    autoflush=False,
    expire_on_commit=False,
)


async def get_portal_session() -> AsyncGenerator[AsyncSession, None]:
    """为赛事查询提供主库只读会话。"""
    async with PortalSessionFactory() as session:
        yield session


async def close_portal_database() -> None:
    await engine.dispose()
    logger.info("主库只读连接池已关闭")
