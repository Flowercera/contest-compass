import re
from typing import Literal

from langchain.chat_models import init_chat_model
from langchain_core.messages import SystemMessage, HumanMessage

from app.core.logging import get_logger
from app.core.config import settings
from .schemas import RouteResult

logger = get_logger(__name__)

SYSTEM_PROMPT = """
你是学科竞赛门户的意图识别节点，请判断用户消息应该交给哪个工作流。

intent 只能从以下选项中选择：
- recommendation_plan：赛事推荐、赛事查询、赛事信息（级别/类别/截止日期/报名方式），以及赛事章程、赛制、组别、报名要求、评奖办法、论文或作品规范等条款咨询
- human_handoff：投诉、要求人工客服或用户明确要求人工服务
- chitchat：与赛事业务无关的普通聊天
- fallback：无法判断用户意图
""".strip()


class IntentRouter:

    def __init__(self):
        # 初始化模型
        model = init_chat_model(
            model=settings.llm.chat_model,
            api_key=settings.llm.api_key,
            timeout=settings.llm.timeout_seconds,
            max_retries=settings.llm.max_retries,
            extra_body={"thinking": {"type": "disabled"}},
        )
        # 给模型绑定结构化输出，让模型按照要求输出路由结果
        self.route_model = model.with_structured_output(RouteResult)

    def route(
        self,
        query: str,  # 用户本轮的提问
        context: str,  # 历史对话的上下文（上一轮工作流的名字和上一轮AI回复的消息）
    ) -> RouteResult | str:
        try:
            # 1.寒暄识别（基于规则，正则表达式匹配）
            intent = match_social_intent(query)
            if intent:
                # 识别出是寒暄中的一种，返回寒暄固定回复
                return response_by_social_intent(intent)

            # 2.基于模型识别意图
            result: RouteResult = self.route_model.invoke([
                SystemMessage(SYSTEM_PROMPT),
                HumanMessage(f"用户问题：{query}\n 历史上下文：{context}\n"),
            ])
        except Exception:
            # 兜底方案，意图识别失败了，返回固定回复 fallback
            result = RouteResult(intent="fallback", reason="无法判断用户意图")

        logger.info(f"意图识别完成，intent: {result.intent}, reason: {result.reason}")
        return result


# 寒暄类型枚举
SocialIntent = Literal["greeting", "thanks", "goodbye"]
# 寒暄的匹配规则
SOCIAL_PATTERNS = {
    "greeting": (
        r"(你|您)?好(呀|啊|哦)?",
        r"嗨",
        r"哈喽",
        r"hello",
        r"hi",
        r"在吗",
    ),
    "thanks": (
        r"谢谢(你|您)?",
        r"多谢(你|您)?",
        r"感谢(你|您)?",
        r"辛苦了",
    ),
    "goodbye": (
        r"再见",
        r"拜拜",
        r"先这样",
        r"没事了",
    ),
}
# 寒暄的固定回复
SOCIAL_RESPONSES = {
    "greeting": "你好，我是你的赛事顾问，可以帮你查询赛事、推荐合适的竞赛或解答赛事规则问题。",
    "thanks": "不客气，后续有赛事相关的问题可以随时问我。",
    "goodbye": "好的，后续需要了解竞赛信息时随时联系我。",
}


def normalize_message(message: str) -> str:
    """格式化消息，去掉无效字符"""

    return re.sub(r"[\s，。！？、,.!?~～]", "", message).lower()


def match_social_intent(message: str) -> SocialIntent | None:
    """基于规则匹配的寒暄路由"""

    normalized = normalize_message(message)
    for intent, patterns in SOCIAL_PATTERNS.items():
        if any(re.fullmatch(pattern, normalized) for pattern in patterns):
            return intent
    return None


def response_by_social_intent(intent: SocialIntent):
    """根据规则识别出的寒暄意图返回固定回复"""

    return SOCIAL_RESPONSES.get(intent)


# 创建好对象，方便调用
router = IntentRouter()
