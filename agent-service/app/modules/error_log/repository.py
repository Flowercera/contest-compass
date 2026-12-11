from sqlalchemy import text
from sqlalchemy.ext.asyncio import AsyncSession

# agent 服务对门户库默认只读；写入 error_log 是唯一例外，供管理端排查未捕获异常。
_UPSERT_SQL = text(
    """
    INSERT INTO portal.error_log
        (fingerprint, service, exception_type, message, stack_trace,
         request_method, request_path, status_code)
    VALUES
        (:fingerprint, :service, :exception_type, :message, :stack_trace,
         :request_method, :request_path, :status_code)
    ON CONFLICT (fingerprint) DO UPDATE
    SET occurrence_count = portal.error_log.occurrence_count + 1,
        last_seen = CURRENT_TIMESTAMP,
        is_read = FALSE,
        stack_trace = EXCLUDED.stack_trace
    """
)


class ErrorLogRepository:
    def __init__(self, session: AsyncSession):
        self.session = session

    async def upsert(self, values: dict) -> None:
        await self.session.execute(_UPSERT_SQL, values)
        await self.session.commit()
