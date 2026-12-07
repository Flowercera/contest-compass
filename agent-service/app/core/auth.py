from typing import Annotated

import jwt
from fastapi import Depends, Header

from app.core.config import settings
from app.core.exceptions import Unauthorized
from app.core.logging import get_logger

logger = get_logger(__name__)

# jjwt 按密钥长度选择 HS256/HS384/HS512，需按 token header 自适应
ALGORITHMS = ("HS256", "HS384", "HS512")


def get_current_student(authorization: str | None = Header(default=None)) -> int:
    """校验 Spring 签发的学生 JWT，返回学生 ID。"""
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
    return user_id


CurrentStudent = Annotated[int, Depends(get_current_student)]
