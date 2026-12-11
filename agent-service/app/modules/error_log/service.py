import asyncio
import traceback

from app.core.logging import get_logger
from app.infra.portal_database import PortalSessionFactory

from .fingerprint import build_fingerprint
from .repository import ErrorLogRepository

logger = get_logger(__name__)

SERVICE_NAME = "agent"
EXCEPTION_TYPE_LIMIT = 200
MESSAGE_LIMIT = 1000
STACK_LIMIT = 8000
REQUEST_METHOD_LIMIT = 10
REQUEST_PATH_LIMIT = 500
WRITE_TIMEOUT_SECONDS = 3


async def record_error(
    exc: BaseException,
    request_method: str | None,
    request_path: str | None,
    status_code: int | None,
) -> None:
    """写入门户报错日志；任何失败只打日志，不影响调用方返回错误事件。"""
    try:
        exception_type = type(exc).__name__
        raw_message = str(exc)
        values = {
            "fingerprint": build_fingerprint(
                SERVICE_NAME, exception_type, request_method, request_path, raw_message
            ),
            "service": SERVICE_NAME,
            "exception_type": exception_type[:EXCEPTION_TYPE_LIMIT],
            "message": raw_message[:MESSAGE_LIMIT],
            "stack_trace": "".join(traceback.format_exception(exc))[:STACK_LIMIT],
            "request_method": request_method[:REQUEST_METHOD_LIMIT] if request_method else None,
            # 列宽 500，超长 URI 不截断会导致整条报错写库失败而被吞掉
            "request_path": request_path[:REQUEST_PATH_LIMIT] if request_path else None,
            "status_code": status_code,
        }
        async with asyncio.timeout(WRITE_TIMEOUT_SECONDS):
            async with PortalSessionFactory() as session:
                await ErrorLogRepository(session).upsert(values)
    except Exception:
        logger.exception("写入门户报错日志失败")
