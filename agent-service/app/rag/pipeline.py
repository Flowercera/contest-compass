from pathlib import Path
from uuid import uuid4

import frontmatter
from langchain_core.documents import Document
from langchain_milvus import Milvus
from langchain_text_splitters import (
    MarkdownHeaderTextSplitter,
    RecursiveCharacterTextSplitter,
)

from app.core.config import APP_ROOT
from app.core.logging import get_logger
from app.infra.database import AsyncSessionFactory
from app.modules.competition.models import Competition
from app.rag.models import ParentChunk
from app.rag.repository import ParentChunkRepository

logger = get_logger(__name__)

KNOWLEDGE_DIR = APP_ROOT / "docs" / "knowledge"


class RAGPipeline:
    def __init__(self, vector_store: Milvus) -> None:
        self._vector_store = vector_store

        # 1.按 Markdown 标题切分父块
        self._markdown_splitter = MarkdownHeaderTextSplitter(
            headers_to_split_on=[
                ("#", "h1"),
                ("##", "h2"),
                ("###", "h3"),
                ("####", "h4"),
            ],
            strip_headers=True,
        )
        # 2.继续把父块切成适合向量检索的子块
        self._child_splitter = RecursiveCharacterTextSplitter(
            chunk_size=500,
            chunk_overlap=50,
            separators=["\n\n", "\n", "。", "；", ";", "，", ","],
            keep_separator="end",
        )
        logger.info("RAG Pipeline 初始化完成")

    async def ingest(self, competition: Competition) -> None:
        """把赛事在 knowledge_file 中配置的语料写入 Milvus 与 PostgreSQL。"""
        file_path = self._resolve_file(competition.knowledge_file)

        # 1.剥离 YAML frontmatter，避免其注释被当成 Markdown 标题
        markdown = frontmatter.load(file_path).content

        # 2.切分父块和子块
        parent_chunks, child_chunks = self._chunk(markdown, competition)

        # 3.子块存入 Milvus
        self._save_child_chunks(competition.id, child_chunks)

        # 4.父块存入 PostgreSQL
        await self._save_parent_chunks(competition.id, parent_chunks)

        logger.info(
            "语料入库完成",
            competition_id=competition.id,
            source_file=competition.knowledge_file,
            parent_count=len(parent_chunks),
            child_count=len(child_chunks),
        )

    def _resolve_file(self, knowledge_file: str | None) -> Path:
        # 只接受 docs/knowledge 下的纯文件名，挡掉路径穿越
        if (
            not knowledge_file
            or knowledge_file != Path(knowledge_file).name
            or "\\" in knowledge_file
        ):
            raise ValueError(f"非法的知识库文件名: {knowledge_file!r}")
        if not knowledge_file.lower().endswith(".md"):
            raise ValueError(f"知识库文件必须是 .md: {knowledge_file}")

        path = (KNOWLEDGE_DIR / knowledge_file).resolve()
        if KNOWLEDGE_DIR.resolve() not in path.parents:
            raise ValueError(f"知识库文件不在 {KNOWLEDGE_DIR}: {knowledge_file}")
        if not path.is_file():
            raise FileNotFoundError(f"知识库文件不存在: {path}")
        return path

    def _chunk(
        self,
        markdown: str,
        competition: Competition,
    ) -> tuple[list[ParentChunk], list[Document]]:
        sections = self._markdown_splitter.split_text(markdown)
        parent_chunks: list[ParentChunk] = []
        child_chunks: list[Document] = []

        for section in sections:
            content = section.page_content.strip()
            if not content:
                continue

            # 覆盖 metadata 前先取出章节路径
            section_path = list(section.metadata.values())
            parent = ParentChunk(
                id=uuid4(),
                competition_id=competition.id,
                source_file=competition.knowledge_file,
                section_path=section_path,
                content=content,
            )
            parent_chunks.append(parent)

            # 子块通过 parent_id 关联父块
            section.metadata = {
                "competition_id": competition.id,
                "parent_id": str(parent.id),
            }
            children = self._child_splitter.split_documents([section])

            # 把章节路径拼接到子块正文中，补充语义上下文
            section_header = "\n".join(section_path) + "\n"
            for child in children:
                if not child.page_content.strip():
                    continue
                child.page_content = section_header + child.page_content
                child_chunks.append(child)

        return parent_chunks, child_chunks

    def _save_child_chunks(self, competition_id: int, child_chunks: list[Document]) -> None:
        if not child_chunks:
            logger.warning("没有可入库的子块", competition_id=competition_id)
            return

        collection_name = self._vector_store.collection_name
        # Collection 存在时，先删除该赛事的旧子块
        if self._vector_store.client.has_collection(collection_name):
            self._vector_store.delete(expr=f"competition_id == {competition_id}")
        # 再新增子块
        self._vector_store.add_documents(child_chunks)

    async def _save_parent_chunks(
        self,
        competition_id: int,
        parent_chunks: list[ParentChunk],
    ) -> None:
        async with AsyncSessionFactory() as session:
            async with session.begin():
                repository = ParentChunkRepository(session)
                await repository.delete_by_competition(competition_id)
                repository.add_all(parent_chunks)
