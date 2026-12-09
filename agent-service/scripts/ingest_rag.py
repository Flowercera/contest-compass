import argparse
import asyncio
import sys
from pathlib import Path

from langchain_community.embeddings import DashScopeEmbeddings

PROJECT_ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(PROJECT_ROOT))

from langchain_milvus import BM25BuiltInFunction, Milvus  # noqa: E402

from app.common.models import Base  # noqa: E402
from app.core.config import settings  # noqa: E402
from app.core.logging import configure_logging, get_logger  # noqa: E402
from app.infra.database import close_database, engine  # noqa: E402
from app.infra.portal_database import (  # noqa: E402
    PortalSessionFactory,
    close_portal_database,
)
from app.modules.competition.models import Competition  # noqa: E402
from app.modules.competition.repository import CompetitionRepository  # noqa: E402
from app.rag.models import ParentChunk  # noqa: E402,F401  确保父块表注册到 metadata
from app.rag.pipeline import RAGPipeline  # noqa: E402

configure_logging(settings.logging.level)
logger = get_logger(__name__)


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="按赛事表配置的 knowledge_file 写入 Milvus 与 PostgreSQL"
    )
    parser.add_argument(
        "--drop",
        action="store_true",
        help="先删除 Milvus Collection 再重建（修改切块或元数据字段后使用）",
    )
    return parser.parse_args()


def create_vector_store() -> Milvus:
    embeddings = DashScopeEmbeddings(
        model="text-embedding-v4",
        dashscope_api_key=settings.llm.dashscope_api_key,
    )
    return Milvus(
        embedding_function=embeddings,
        collection_name=settings.rag.collection_name,
        builtin_function=BM25BuiltInFunction(analyzer_params={"type": "jieba"}),
        vector_field=["dense", "sparse"],
        index_params=[
            {"metric_type": "L2", "index_type": "AUTOINDEX", "params": {}},
            {"metric_type": "BM25", "index_type": "SPARSE_INVERTED_INDEX", "params": {"drop_ratio_build": 0}},
        ],
        search_params=[
            {"metric_type": "L2", "params": {}},
            {"metric_type": "BM25", "params": {"drop_ratio_build": 0}},
        ],
        connection_args={"uri": settings.rag.milvus_url},
        auto_id=True,
    )


async def create_tables() -> None:
    async with engine.begin() as connection:
        await connection.run_sync(Base.metadata.create_all)
    logger.info("数据库表结构检查完成")


async def find_competitions() -> list[Competition]:
    async with PortalSessionFactory() as session:
        repository = CompetitionRepository(session)
        return await repository.query_with_knowledge()


async def main() -> None:
    args = parse_args()

    vector_store = create_vector_store()
    pipeline = RAGPipeline(vector_store)

    try:
        if args.drop and vector_store.client.has_collection(vector_store.collection_name):
            vector_store.client.drop_collection(vector_store.collection_name)
            logger.info("已删除 Milvus Collection", collection_name=vector_store.collection_name)

        await create_tables()

        competitions = await find_competitions()
        logger.info("开始构建 RAG 知识库", competition_count=len(competitions))

        for index, competition in enumerate(competitions, start=1):
            logger.info(
                "开始处理赛事语料",
                progress=f"{index}/{len(competitions)}",
                competition_id=competition.id,
                competition_title=competition.title,
                file=competition.knowledge_file,
            )
            try:
                await pipeline.ingest(competition)
            except (ValueError, FileNotFoundError) as exc:
                logger.error("语料入库失败", competition_id=competition.id, error=str(exc))

        logger.info("RAG 知识库构建完成", competition_count=len(competitions))
    finally:
        vector_store.client.close()


async def run() -> None:
    try:
        await main()
    finally:
        await close_portal_database()
        await close_database()


if __name__ == "__main__":
    asyncio.run(run())
