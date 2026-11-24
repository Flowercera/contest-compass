from langchain.agents import create_agent
from langchain.chat_models import init_chat_model
from langgraph.graph.state import CompiledStateGraph

from app.core.config import settings
from app.core.logging import get_logger

from .tools import query_candidate_competitions

logger = get_logger(__name__)

SYSTEM_PROMPT = """
你是“学科竞赛门户”的 AI 赛事顾问。
你面向高校学生，帮助其了解学科竞赛信息、报名流程与备赛规划。
要求：
1. 使用专业、准确、容易理解的中文回答；
2. 推荐赛事时必须调用 query_candidate_competitions 工具查询候选赛事，只介绍工具返回的赛事，不要编造赛事名称、级别、报名时间或报名方式；
3. 信息不足时先向用户追问，例如意向类别、所在年级或目标级别；
4. 推荐工具返回的赛事时，用普通文字写赛事名称和关键信息（级别、截止时间、报名方式等），不要输出 Markdown 链接、URL 或 detail_url；可点击入口由系统在回答下方自动展示。
"""


async def init_competition_agent(checkpointer) -> CompiledStateGraph:
    """初始化赛事顾问 Agent，整个应用只初始化一次。"""
    model = init_chat_model(
        model=settings.llm.chat_model,
        api_key=settings.llm.api_key,
        extra_body={"thinking": {"type": "disabled"}},
    )

    agent = create_agent(
        model=model,
        tools=[query_candidate_competitions],
        checkpointer=checkpointer,
        system_prompt=SYSTEM_PROMPT,
    )

    logger.info("赛事顾问 Agent 初始化完成")
    return agent
