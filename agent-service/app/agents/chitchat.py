from langchain.chat_models import init_chat_model
from langchain_core.messages import AIMessage, SystemMessage
from langgraph.constants import START, END
from langgraph.graph import StateGraph

from app.agents.schemas import CompetitionAgentState
from app.core.config import settings
from app.core.logging import get_logger

logger = get_logger(__name__)

SYSTEM_MESSAGE = """
你是《学科竞赛门户》的智能助手，负责处理与竞赛业务无关的普通聊天。

要求：
1. 回复友好、自然，最多两句话。
2. 不假装有个人经历、情感、实时信息或外部能力。
3. 不回答医疗、法律、投资、政治等高风险专业建议。
4. 每次回复都自然引导用户回到赛事查询、赛事推荐或备赛咨询。
5. 超出能力范围时，如实说明无法提供。
""".strip()


# 1.定义State
class ChitchatState(CompetitionAgentState):
    chitchat_count: int  # 统计闲聊次数


# 2.定义Workflow

MAX_COUNT = 20  # 最大闲聊轮次


class ChitchatWorkflow:

    def __init__(self):
        # 初始化模型
        self.model = init_chat_model(
            model=settings.llm.chat_model,
            api_key=settings.llm.api_key,
            extra_body={"thinking": {"type": "disabled"}},
        )

    def chitchat(self, state: ChitchatState):

        # 取出State中的闲聊次数
        count = state.get("chitchat_count", 0) + 1

        # 取出上一轮次的工作流，如果上一轮次不是闲聊，则重置count
        if state.get("previous_workflow") != "chitchat":
            count = 1

        # 判断count是否超出了闲聊的最大轮次
        if count >= MAX_COUNT:
            logger.info("闲聊次数超过最大值，直接返回固定结果")
            return {"messages": [AIMessage("闲聊次数已达上限，我主要协助查询和推荐学科竞赛，你还可以向我咨询赛事相关问题")]}
        logger.info(f"当前闲聊次数：{count}")
        # 没超过闲聊最大轮次，可以正常对话
        response = self.model.invoke([
            SystemMessage(content=SYSTEM_MESSAGE),
            *state["messages"],
        ])

        # 返回结束，更新count
        return {
            "messages": [AIMessage(content=response.content)],
            "chitchat_count": count,
        }

    def build_chitchat_graph(self):
        # 创建Builder
        builder = StateGraph(ChitchatState)

        # 添加Node
        builder.add_node("chitchat", self.chitchat)

        # 添加Edge
        builder.add_edge(START, "chitchat")
        builder.add_edge("chitchat", END)

        # 编译
        return builder.compile(checkpointer=True)


def init_chitchat_agent():
    return ChitchatWorkflow().build_chitchat_graph()
