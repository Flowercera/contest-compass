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
    builtin_function=BM25BuiltInFunction(analyzer_params={"type": "chinese"}),
    vector_field=["dense", "sparse"],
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


__all__ = ["vector_store", "rag_pipeline", "retriever", "close_rag"]
