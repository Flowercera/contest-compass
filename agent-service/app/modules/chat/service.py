from fastapi.sse import ServerSentEvent
from langchain_core.messages import AIMessage, HumanMessage
from langgraph.graph.state import CompiledStateGraph
from sqlalchemy.ext.asyncio import AsyncSession

from app.modules.chat_thread.exceptions import ChatThreadNotFound
from app.modules.chat_thread.repository import ChatThreadRepository

from .schema import ChatRequest


class ChatService:
    def __init__(self, session: AsyncSession, agent: CompiledStateGraph):
        self.agent = agent
        self.repository = ChatThreadRepository(session)

    async def chat_stream(self, user_id: int, request: ChatRequest):
        """流式对话：先校验会话归属，再把模型输出逐段推给前端。"""
        chat_thread = await self.repository.required_owner(user_id, request.thread_id)
        if chat_thread is None:
            raise ChatThreadNotFound()

        _input = {"messages": [HumanMessage(content=request.message)]}
        config = {
            "configurable": {
                "thread_id": str(request.thread_id),
                "user_id": user_id,
            }
        }

        stream = await self.agent.astream_events(_input, config, version="v3")

        sent_delta = False  # 本轮是否已通过流式增量发送过文本
        last_ai_text = None  # 兜底：没有增量时用的完整消息
        async for event in stream:
            if event.get("method") != "messages":
                continue
            data = event["params"]["data"][0]
            # 只转发 content-block-delta 的增量文本，避免与最终完整消息重复
            if isinstance(data, dict) and data.get("event") == "content-block-delta":
                delta = data.get("delta")
                if isinstance(delta, dict) and delta.get("text"):
                    sent_delta = True
                    yield ServerSentEvent(data=delta["text"], event="message")
            # 完整消息先记录，仅在本轮没有任何增量时兜底发送（如固定回复，不经过模型）
            elif isinstance(data, AIMessage) and data.text:
                last_ai_text = data.text

        if not sent_delta and last_ai_text:
            yield ServerSentEvent(data=last_ai_text, event="message")

        yield ServerSentEvent(data="END", event="done")
