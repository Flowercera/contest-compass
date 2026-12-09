from langchain_community.embeddings import DashScopeEmbeddings
from langchain_milvus import BM25BuiltInFunction, Milvus

from app.core.config import settings
from app.rag.pipeline import RAGPipeline
from app.rag.retriever import ParentChunkRetriever

# 1.初始化 DashScope Embeddings（text-embedding-v4）
embeddings = DashScopeEmbeddings(
    model="text-embedding-v4",
    dashscope_api_key=settings.llm.dashscope_api_key,
)

# 2.初始化 VectorStore，首次写入时自动创建 Collection
vector_store = Milvus(
    embedding_function=embeddings,
    collection_name=settings.rag.collection_name,
    builtin_function=BM25BuiltInFunction(analyzer_params={"type": "jieba"}),
    vector_field=["dense", "sparse"],
    # Lite 要求 BM25 字段显式使用 SPARSE_INVERTED_INDEX（默认 AUTOINDEX 会被拒绝）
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

# 3.创建 Pipeline
rag_pipeline = RAGPipeline(vector_store)

# 4.创建 Retriever
retriever = ParentChunkRetriever(vector_store)


# 5.关闭资源
def close_rag() -> None:
    vector_store.client.close()


__all__ = ["rag_pipeline", "retriever", "close_rag"]
