from langchain_milvus import Milvus
from pymilvus import Function, FunctionType

from app.core.logging import get_logger
from app.infra.database import AsyncSessionFactory
from app.rag.models import ParentChunk
from app.rag.repository import ParentChunkRepository

logger = get_logger(__name__)


def create_cross_encoder_ranker(query: str) -> Function:
    return Function(
        name="dashscope_semantic_ranker",
        input_field_names=["text"],
        function_type=FunctionType.RERANK,
        params={
            "reranker": "model",
            "provider": "ali",
            "model_name": "gte-rerank-v2",
            "queries": [query],
            "max_client_batch_size": 5,
        },
    )


class ParentChunkRetriever:
    def __init__(self, vector_store: Milvus) -> None:
        self._vector_store = vector_store

    async def retrieve(self, query: str, k: int, competition_id: int) -> list[ParentChunk]:
        search_kwargs = {
            "k": k,
            "fetch_k": 10,
            "expr": f"competition_id == {competition_id}",
        }

        # 1.混合检索召回子块；rerank 不可用时降级为纯混合检索
        try:
            child_chunks = await self._vector_store.asimilarity_search(
                query,
                reranker=create_cross_encoder_ranker(query),
                **search_kwargs,
            )
        except Exception as exc:
            logger.warning("Rerank 检索失败，降级为混合检索", error=str(exc))
            child_chunks = await self._vector_store.asimilarity_search(query, **search_kwargs)

        # 2.从子块中拿到 parent_id 并去重
        parent_ids = list(
            dict.fromkeys(
                child.metadata["parent_id"]
                for child in child_chunks
                if child.metadata.get("parent_id")
            )
        )
        if not parent_ids:
            return []

        # 3.根据 parent_id 查询父块
        async with AsyncSessionFactory() as session:
            repository = ParentChunkRepository(session)
            parents = await repository.query_by_ids(parent_ids)

        # 4.按检索返回的顺序排序父块
        parent_id_dict = {str(parent.id): parent for parent in parents}
        return [
            parent_id_dict[parent_id]
            for parent_id in parent_ids
            if parent_id in parent_id_dict
        ]
