import asyncio

from fastapi.sse import ServerSentEvent
from langchain_core.messages import HumanMessage, ToolMessage
from langgraph.graph.state import CompiledStateGraph
from langgraph.stream import UpdatesTransformer
from sqlalchemy.ext.asyncio import AsyncSession

from app.modules.chat_thread.exceptions import ChatThreadNotFound
from app.modules.chat_thread.repository import ChatThreadRepository

from .schema import ChatRequest
from .tool_results import extract_competitions_from_tool_message


class ChatService:
    def __init__(self, session: AsyncSession, agent: CompiledStateGraph):
        self.agent = agent
        self.repository = ChatThreadRepository(session)

    async def chat_stream(self, user_id: int, request: ChatRequest):
        """流式对话：正文逐段推送，工具返回的赛事数据作为 additional_info 事件单独下发。"""
        chat_thread = await self.repository.required_owner(user_id, request.thread_id)
        if chat_thread is None:
            raise ChatThreadNotFound()

        _input = {"messages": [HumanMessage(content=request.message)]}
        config = {"configurable": {"thread_id": str(request.thread_id)}}
        competitions: list[dict] = []

        async with await self.agent.astream_events(
            _input,
            config,
            version="v3",
            transformers=[UpdatesTransformer],
        ) as stream:

            async def collect_competitions():
                async for update in stream.updates:
                    competitions.extend(_extract_from_update(update))

            async with asyncio.TaskGroup() as tg:
                tg.create_task(collect_competitions())
                async for message in stream.messages:
                    async for chunk in message.text:
                        if chunk:
                            yield ServerSentEvent(data=chunk, event="message")

        if not competitions:
            competitions.extend(await self._latest_round_competitions(config))

        if competitions:
            # data 必须是 dict：ServerSentEvent 会对 data 再序列化一次，
            # 传已编码的 JSON 字符串会变成双重编码，前端收到的是字符串而非对象。
            yield ServerSentEvent(
                data={"competitions": competitions},
                event="additional_info",
            )
        yield ServerSentEvent(data="END", event="done")

    async def _latest_round_competitions(self, config: dict) -> list[dict]:
        """updates 投影没取到工具结果时兜底：从本轮 state 补齐（只取最后一条用户消息之后的）。"""
        snapshot = await self.agent.aget_state(config)
        current_round: list = []
        for message in reversed(snapshot.values.get("messages", [])):
            if isinstance(message, HumanMessage):
                break
            current_round.append(message)

        competitions: list[dict] = []
        for message in reversed(current_round):
            if isinstance(message, ToolMessage):
                competitions.extend(extract_competitions_from_tool_message(message))
        return competitions


def _extract_from_update(update: dict) -> list[dict]:
    competitions: list[dict] = []
    for node_output in (update or {}).values():
        if not isinstance(node_output, dict):
            continue
        for message in node_output.get("messages", []):
            if isinstance(message, ToolMessage):
                competitions.extend(extract_competitions_from_tool_message(message))
    return competitions
