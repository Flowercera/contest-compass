class ApplicationError(Exception):
    """应用错误基类"""

    status_code: int = 500
    code: str = "APPLICATION_ERROR"
    message: str = "服务器内部错误"


class Unauthorized(ApplicationError):
    """学生身份缺失或无效"""

    status_code: int = 401
    code: str = "UNAUTHORIZED"
    message: str = "未登录或登录已过期"
