from fastapi import APIRouter, Depends, Request
from fastapi.sse import EventSourceResponse
from sqlalchemy.ext.asyncio import AsyncSession

from app.core.auth import CurrentStudent
from app.infra.database import get_session

from .schema import ChatRequest
from .service import ChatService

router = APIRouter(prefix="/api/v1/chat", tags=["与 AI 的对话接口"])


def get_chat_service(
    http_request: Request,
    session: AsyncSession = Depends(get_session),
) -> ChatService:
    return ChatService(
        session,
        http_request.app.state.agent,
        request_method=http_request.method,
        request_path=http_request.url.path,
    )


@router.post("", response_class=EventSourceResponse)
async def chat(
    request: ChatRequest,
    user_id: CurrentStudent,
    service: ChatService = Depends(get_chat_service),
):
    """流式对话，返回 text/event-stream"""
    async for sse in service.chat_stream(user_id, request):
        yield sse
