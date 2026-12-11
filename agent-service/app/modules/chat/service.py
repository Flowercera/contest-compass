from fastapi.sse import ServerSentEvent
from langchain_core.messages import AIMessage, HumanMessage
from langgraph.graph.state import CompiledStateGraph
from sqlalchemy.ext.asyncio import AsyncSession

from app.core.exceptions import ApplicationError
from app.core.logging import get_logger
from app.modules.chat_thread.exceptions import ChatThreadNotFound
from app.modules.chat_thread.repository import ChatThreadRepository
from app.modules.error_log.service import record_error

from .schema import ChatRequest

logger = get_logger(__name__)

CHAT_ERROR_MESSAGE = "AI 服务繁忙，请稍后再试"
CHAT_TIMEOUT_MESSAGE = "AI 回复超时，请稍后重试"


class ChatService:
    def __init__(
        self,
        session: AsyncSession,
        agent: CompiledStateGraph,
        request_method: str | None = None,
        request_path: str | None = None,
    ):
        self.agent = agent
        self.repository = ChatThreadRepository(session)
        self.request_method = request_method
        self.request_path = request_path

    async def chat_stream(self, user_id: int, request: ChatRequest):
        """流式对话：先校验会话归属，再把模型输出逐段推给前端。"""
        _input = {"messages": [HumanMessage(content=request.message)]}
        config = {
            "configurable": {
                "thread_id": str(request.thread_id),
                "user_id": user_id,
            }
        }

        sent_delta = False  # 本轮是否已通过流式增量发送过文本
        last_ai_text = None  # 兜底：没有增量时用的完整消息
        # 流一旦开始就无法再改 HTTP 状态码，异常统一转成 error 事件发给前端
        try:
            chat_thread = await self.repository.required_owner(
                user_id, request.thread_id
            )
            if chat_thread is None:
                raise ChatThreadNotFound()

            stream = await self.agent.astream_events(_input, config, version="v3")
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
        except ApplicationError as exc:
            logger.warning(
                "流式对话业务校验失败",
                user_id=user_id,
                thread_id=str(request.thread_id),
                error=exc.message,
            )
            yield ServerSentEvent(data=exc.message, event="error")
        except TimeoutError as exc:
            logger.warning(
                "流式对话超时", user_id=user_id, thread_id=str(request.thread_id)
            )
            await record_error(exc, self.request_method, self.request_path, 504)
            yield ServerSentEvent(data=CHAT_TIMEOUT_MESSAGE, event="error")
        except Exception as exc:
            logger.exception(
                "流式对话失败", user_id=user_id, thread_id=str(request.thread_id)
            )
            await record_error(exc, self.request_method, self.request_path, 500)
            yield ServerSentEvent(data=CHAT_ERROR_MESSAGE, event="error")

        yield ServerSentEvent(data="END", event="done")
