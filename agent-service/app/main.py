from contextlib import asynccontextmanager

import uvicorn
from fastapi import FastAPI, Request
from fastapi.exceptions import RequestValidationError
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse

from app.agents.orchestrator import init_competition_agent
from app.common.models import Base
from app.core.config import settings
from app.core.exceptions import ApplicationError
from app.core.logging import configure_logging, get_logger
from app.infra.checkpointer import close_checkpointer, init_checkpointer
from app.infra.database import check_database, close_database, engine
from app.infra.portal_database import close_portal_database
from app.modules.chat.router import router as chat_router
from app.modules.chat_thread.models import ChatThread  # noqa: F401  确保模型注册到 metadata
from app.modules.chat_thread.router import router as chat_thread_router
from app.modules.competition.router import router as competition_router
from app.modules.error_log.service import record_error

configure_logging(settings.logging.level)
logger = get_logger(__name__)


async def create_tables() -> None:
    async with engine.begin() as connection:
        await connection.run_sync(Base.metadata.create_all)
    logger.info("数据库表结构检查完成")


@asynccontextmanager
async def lifespan(app: FastAPI):
    logger.info(f"【{settings.app.name}】应用启动中，正在初始化...")
    # 导入即初始化 Milvus，并注册 parent_chunks 表
    from app.rag import close_rag

    try:
        await check_database()
        await create_tables()
        checkpointer = await init_checkpointer()
        app.state.agent = await init_competition_agent(checkpointer)
        yield
    finally:
        logger.info("应用关闭中...")
        close_rag()
        await close_portal_database()
        await close_database()
        await close_checkpointer()


app = FastAPI(
    title=settings.app.name,
    debug=settings.app.debug,
    lifespan=lifespan,
)

app.include_router(competition_router)
app.include_router(chat_thread_router)
app.include_router(chat_router)

app.add_middleware(
    CORSMiddleware,
    allow_origins=settings.cors.origins,
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


@app.get("/healthy", summary="健康检测接口")
async def healthy() -> dict[str, str]:
    return {"status": "healthy"}


@app.exception_handler(ApplicationError)
def handle_exception(request: Request, exc: ApplicationError):
    logger.error(f"处理异常, 请求路径: {request.url}, 异常信息: {exc}")
    return JSONResponse(
        status_code=exc.status_code,
        content={"code": exc.code, "message": exc.message},
    )


@app.exception_handler(RequestValidationError)
async def handle_validation_exception(request: Request, exc: RequestValidationError):
    logger.warning(f"请求参数校验失败, 请求路径: {request.url}, 错误: {exc.errors()}")
    return JSONResponse(
        status_code=422,
        content={"code": "VALIDATION_ERROR", "message": "请求参数有误，请检查后重试"},
    )


@app.exception_handler(Exception)
async def handle_unexpected_exception(request: Request, exc: Exception):
    logger.exception(f"未处理异常, 请求路径: {request.url}")
    await record_error(exc, request.method, request.url.path, 500)
    return JSONResponse(
        status_code=500,
        content={"code": "INTERNAL_ERROR", "message": "服务暂时不可用，请稍后再试"},
    )


if __name__ == "__main__":
    import sys

    uvicorn.run(
        "app.main:app",
        host=settings.app.host,
        port=settings.app.port,
        reload=False,
        loop="asyncio:SelectorEventLoop" if sys.platform == "win32" else "auto",
    )
