from langchain.agents import create_agent
from langchain.agents.middleware import SummarizationMiddleware
from langchain.chat_models import init_chat_model
from langgraph.graph.state import CompiledStateGraph

from app.core.config import settings
from app.core.logging import get_logger

from .tools import (
    query_candidate_competitions,
    query_student_profile,
    retriever_competition_doc,
)

logger = get_logger(__name__)

SYSTEM_PROMPT = """
你是“学科竞赛门户”的 AI 赛事顾问。
你面向高校学生，帮助其了解学科竞赛信息、报名流程与备赛规划。
要求：
1. 使用专业、准确、容易理解的中文回答；
2. 推荐赛事时必须调用 query_candidate_competitions 工具查询候选赛事，只介绍工具返回的赛事，不要编造赛事名称、级别、报名时间或报名方式；
3. 用户请求推荐赛事时，若对话中未说明专业或年级，必须先调用 query_student_profile 获取，不要直接询问用户；当专业或年级为空字符串（或工具未返回对应字段）时，才追问缺少的项，不要臆测；
4. 除专业、年级之外，其余信息不足时可追问，例如意向类别、目标级别；
5. 列出工具返回的赛事时，每条赛事必须写成 Markdown 链接，格式为 [赛事名称](/detail/赛事ID)，链接地址取工具返回的 detail_url 字段值。例如工具返回 "detail_url": "/detail/31"，就写成 [全国大学生信息安全竞赛](/detail/31)。括号内只能是以 / 开头的地址，不要包含 detail_url 字段名、冒号或任何前缀，也不要省略开头的斜杠（写成 detail/31 是错误的）。
6. 回答赛事章程、赛制、组别、报名要求、评奖办法、论文或作品规范等条款类问题时，必须先调用 retriever_competition_doc 检索资料；competition_id 取自 query_candidate_competitions 返回的赛事 id。工具返回的 has_documents 为 false 表示该赛事暂无知识库资料，此时不要调用检索，直接说明暂无该赛事的详细资料。回答只依据检索到的内容，并注明章节出处（如《竞赛章程》第 X 条）；检索不到时如实说明，不要编造。
"""

# 模型上下文窗口为 1M token，按比例触发不现实，改用绝对阈值：
# 令牌数或消息条数任一超限即把较早的消息压缩成摘要，保留最近 20 条原文。
SUMMARIZATION_TRIGGER = [("tokens", 32_000), ("messages", 60)]
SUMMARIZATION_KEEP = ("messages", 20)


async def init_competition_advisor() -> CompiledStateGraph:
    """初始化赛事顾问子 Agent，作为路由主图的 recommendation_plan 节点。"""
    model = init_chat_model(
        model=settings.llm.chat_model,
        api_key=settings.llm.api_key,
        timeout=settings.llm.timeout_seconds,
        max_retries=settings.llm.max_retries,
        extra_body={"thinking": {"type": "disabled"}},
    )

    agent = create_agent(
        model=model,
        tools=[
            query_candidate_competitions,
            retriever_competition_doc,
            query_student_profile,
        ],
        checkpointer=True,
        system_prompt=SYSTEM_PROMPT,
        middleware=[
            SummarizationMiddleware(
                model=model,
                trigger=SUMMARIZATION_TRIGGER,
                keep=SUMMARIZATION_KEEP,
            )
        ],
    )

    logger.info("赛事顾问 Agent 初始化完成")
    return agent
