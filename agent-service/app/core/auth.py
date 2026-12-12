from typing import Annotated

import jwt
from fastapi import Depends, Header
from sqlalchemy import select

from app.core.config import settings
from app.core.exceptions import DisabledAccount, Unauthorized
from app.core.logging import get_logger
from app.infra.portal_database import PortalSessionFactory
from app.modules.student.models import Student

logger = get_logger(__name__)

# jjwt 按密钥长度选择 HS256/HS384/HS512，需按 token header 自适应
ALGORITHMS = ("HS256", "HS384", "HS512")


async def get_current_student(authorization: str | None = Header(default=None)) -> int:
    """校验 Spring 签发的学生 JWT 并核对账号状态，返回学生 ID。"""
    if not authorization or not authorization.startswith("Bearer "):
        raise Unauthorized

    token = authorization[7:]
    try:
        payload = jwt.decode(
            token,
            settings.auth.jwt_secret.encode("utf-8"),
            algorithms=ALGORITHMS,
            options={"require": ["exp", "userId", "tokenType"]},
            leeway=settings.auth.leeway_seconds,
        )
    except jwt.ExpiredSignatureError:
        logger.warning("学生 token 已过期")
        raise Unauthorized
    except jwt.InvalidTokenError as exc:
        logger.warning(f"学生 token 校验失败: {exc}")
        raise Unauthorized

    if payload.get("tokenType") != "student":
        raise Unauthorized

    user_id = payload.get("userId")
    if not isinstance(user_id, int) or isinstance(user_id, bool) or user_id <= 0:
        raise Unauthorized

    # 与 Spring 学生接口保持一致：禁用账号立即失效
    status = await _load_status(user_id)
    if status is None:
        raise Unauthorized
    if status != 1:
        raise DisabledAccount
    return user_id


async def _load_status(user_id: int) -> int | None:
    async with PortalSessionFactory() as session:
        return await session.scalar(select(Student.status).where(Student.id == user_id))


CurrentStudent = Annotated[int, Depends(get_current_student)]
