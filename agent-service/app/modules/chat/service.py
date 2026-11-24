from fastapi.sse import ServerSentEvent
from langchain_core.messages import HumanMessage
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
        config = {"configurable": {"thread_id": str(request.thread_id)}}

        stream = await self.agent.astream_events(_input, config, version="v3")
        async for message in stream.messages:
            async for chunk in message.text:
                yield ServerSentEvent(data=chunk, event="message")

        yield ServerSentEvent(data="END", event="done")
