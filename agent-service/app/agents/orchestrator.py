from langchain_core.messages import AIMessage, BaseMessage
from langgraph.constants import START, END
from langgraph.graph import StateGraph
from langgraph.types import Command

from .schemas import CompetitionAgentState, Intent
from .intent_router import router
from .chitchat import init_chitchat_agent
from .competition_advisor import init_competition_advisor


# 1.定义节点

# 1.1.意图识别节点
def route_node(state: CompetitionAgentState) -> Command[Intent]:
    # 获取上一轮的路由结果
    previous_workflow = state.get("active_workflow", "")

    # 获取用户本轮的提问
    messages = state["messages"]
    # 准备上下文
    previous_ai_message = find_previous_ai_message(messages)
    context = f"上一轮工作流：{previous_workflow}\n 上一轮AI回复的信息：{previous_ai_message}"
    # 调用路由工具，完成意图识别
    result = router.route(
        messages[-1].text,
        context=context,
    )

    if isinstance(result, str):
        # 当前识别出的是寒暄，直接返回固定回复结束
        return Command(
            update={
                "active_workflow": "chitchat",
                "previous_workflow": previous_workflow,
                "messages": [AIMessage(content=result)],
            },
            goto=END,
        )

    return Command(
        update={
            "active_workflow": result.intent,
            "previous_workflow": previous_workflow,
        },
        goto=result.intent,
    )


def find_previous_ai_message(messages: list[BaseMessage]) -> str:
    """查找本轮用户消息之前最近一条可展示的AI回复"""

    for message in reversed(messages[:-1]):
        # 跳过非AIMessage
        if not isinstance(message, AIMessage):
            continue
        # 跳过工具消息
        if message.tool_calls:
            continue
        # 如果是正常AIMessage，直接返回
        if message.text:
            return message.text
    # 如果是空消息
    return ""


# 1.2.赛事推荐咨询节点
# def recommendation_node(state: CompetitionAgentState):
#     return {"messages": [AIMessage("赛事推荐功能尚未完成")]}

# 1.3.转人工节点
def human_handoff_node(state: CompetitionAgentState):
    return {"messages": [AIMessage("你的请求已转人工，请耐心等待")]}


# 1.4.fallback节点
def fallback_node(state: CompetitionAgentState):
    return {"messages": [AIMessage("我无法理解你的请求，请重新输入")]}


# 2.创建Graph，用Edge连接Node
async def init_competition_agent(checkpointer):
    # 建造器
    builder = StateGraph(CompetitionAgentState)

    # 添加节点
    builder.add_node("route", route_node)
    builder.add_node("recommendation_plan", await init_competition_advisor())
    builder.add_node("chitchat", init_chitchat_agent())
    builder.add_node("human_handoff", human_handoff_node)
    builder.add_node("fallback", fallback_node)

    builder.add_edge(START, "route")
    builder.add_edge("recommendation_plan", END)
    builder.add_edge("chitchat", END)
    builder.add_edge("human_handoff", END)
    builder.add_edge("fallback", END)

    # 编译Graph
    return builder.compile(checkpointer=checkpointer)
