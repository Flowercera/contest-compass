import argparse
import asyncio
import sys
from pathlib import Path

import frontmatter

PROJECT_ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(PROJECT_ROOT))

from app.common.models import Base  # noqa: E402
from app.core.config import settings  # noqa: E402
from app.core.logging import configure_logging, get_logger  # noqa: E402
from app.infra.database import close_database, engine  # noqa: E402

configure_logging(settings.logging.level)
logger = get_logger(__name__)

from app.rag import close_rag, rag_pipeline, vector_store  # noqa: E402
from app.rag.models import ParentChunk  # noqa: E402,F401  确保父块表注册到 metadata

KNOWLEDGE_DIR = PROJECT_ROOT / "docs" / "knowledge"


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="把赛事语料写入 Milvus 与 PostgreSQL")
    parser.add_argument("--file", type=Path, help="只导入指定的 Markdown 文件")
    parser.add_argument(
        "--drop",
        action="store_true",
        help="先删除 Milvus Collection 再重建（修改切块或元数据字段后使用）",
    )
    return parser.parse_args()


async def create_tables() -> None:
    async with engine.begin() as connection:
        await connection.run_sync(Base.metadata.create_all)
    logger.info("数据库表结构检查完成")


def collect_files(file_path: Path | None) -> list[Path]:
    if file_path is None:
        return sorted(KNOWLEDGE_DIR.glob("*.md"))
    if not file_path.is_file():
        raise FileNotFoundError(f"语料文件不存在: {file_path}")
    return [file_path]


async def main() -> None:
    args = parse_args()

    if args.drop and vector_store.client.has_collection(vector_store.collection_name):
        vector_store.client.drop_collection(vector_store.collection_name)
        logger.info("已删除 Milvus Collection", collection_name=vector_store.collection_name)

    await create_tables()
    files = collect_files(args.file)
    logger.info("开始构建 RAG 知识库", file_count=len(files))

    for index, path in enumerate(files, start=1):
        metadata = frontmatter.load(path).metadata
        competition_id = metadata.get("competition_id")
        competition_title = metadata.get("competition_title")
        if competition_id is None or not competition_title:
            logger.warning("跳过缺少必要元数据的语料", file=path.name)
            continue

        logger.info(
            "开始处理赛事语料",
            progress=f"{index}/{len(files)}",
            competition_id=competition_id,
            competition_title=competition_title,
            file=path.name,
        )
        await rag_pipeline.ingest(path, metadata)

    logger.info("RAG 知识库构建完成", file_count=len(files))


async def run() -> None:
    try:
        await main()
    finally:
        close_rag()
        await close_database()


if __name__ == "__main__":
    asyncio.run(run())
