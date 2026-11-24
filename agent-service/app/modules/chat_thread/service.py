from uuid import UUID

from langchain_core.messages import AIMessage, HumanMessage, ToolMessage
from langgraph.graph.state import CompiledStateGraph
from sqlalchemy.ext.asyncio import AsyncSession

from app.modules.chat.tool_results import extract_competitions_from_tool_message

from .exceptions import ChatThreadNotFound
from .models import ChatThread
from .repository import ChatThreadRepository
from .schemas import ChatHistoryResponse, ChatMessageResponse


def parse_thread_id(value: str) -> UUID:
    try:
        return UUID(value)
    except (ValueError, AttributeError) as exc:
        raise ChatThreadNotFound() from exc


class ChatThreadService:
    def __init__(self, session: AsyncSession, agent: CompiledStateGraph):
        self.session = session
        self.agent = agent
        self.repository = ChatThreadRepository(session)

    async def add(self, user_id: int, title: str) -> ChatThread:
        async with self.session.begin():
            chat_thread = ChatThread(user_id=user_id, title=title)
            await self.repository.add(chat_thread)
            await self.session.flush()
            await self.session.refresh(chat_thread)
            return chat_thread

    async def list_by_user(self, user_id: int) -> list[ChatThread]:
        return await self.repository.list_by_user_id(user_id)

    async def rename(self, user_id: int, thread_id: str, title: str) -> ChatThread:
        async with self.session.begin():
            chat_thread = await self.repository.required_owner(
                user_id, parse_thread_id(thread_id)
            )
            if chat_thread is None:
                raise ChatThreadNotFound()
            chat_thread.title = title
            await self.session.flush()
            await self.session.refresh(chat_thread)
            return chat_thread

    async def remove(self, thread_id: str, user_id: int) -> None:
        async with self.session.begin():
            thread = await self.repository.required_owner(
                user_id, parse_thread_id(thread_id)
            )
            if thread is None:
                raise ChatThreadNotFound()
            await self.agent.checkpointer.adelete_thread(thread_id)
            await self.repository.remove(thread)

    async def get_chat_history(self, user_id: int, thread_id: str) -> ChatHistoryResponse:
        chat_thread = await self.repository.required_owner(
            user_id, parse_thread_id(thread_id)
        )
        if chat_thread is None:
            raise ChatThreadNotFound()

        config = {"configurable": {"thread_id": thread_id}}
        state_snapshot = await self.agent.aget_state(config)

        messages: list[ChatMessageResponse] = []
        pending_info: list[dict] = []
        for message in state_snapshot.values.get("messages", []):
            if isinstance(message, HumanMessage):
                messages.append(ChatMessageResponse(role="user", content=message.text))
            elif isinstance(message, ToolMessage):
                competitions = extract_competitions_from_tool_message(message)
                if competitions:
                    pending_info.append({"competitions": competitions})
            elif isinstance(message, AIMessage) and message.text:
                messages.append(
                    ChatMessageResponse(
                        role="assistant",
                        content=message.text,
                        additional_info=pending_info or None,
                    )
                )
                pending_info = []

        return ChatHistoryResponse(thread_id=parse_thread_id(thread_id), messages=messages)
