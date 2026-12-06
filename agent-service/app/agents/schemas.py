from typing import Literal

from langgraph.graph import MessagesState
from pydantic import BaseModel, Field

# 路由意图常量
Intent = Literal[
    "chitchat",
    "recommendation_plan",
    "human_handoff",
    "fallback",
]


class RouteResult(BaseModel):
    """意图识别结果"""

    intent: Intent = Field(description="本轮消息应该进入的工作流")
    reason: str = Field(description="判断该意图的理由")


class CompetitionAgentState(MessagesState):
    """赛事顾问主 Graph 状态"""

    previous_workflow: Intent
    active_workflow: Intent
    chitchat_count: int  # 闲聊次数，用于限制闲聊轮次
