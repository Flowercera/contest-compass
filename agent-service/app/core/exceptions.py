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


class DisabledAccount(Unauthorized):
    """学生账号已被管理员禁用"""

    code: str = "ACCOUNT_DISABLED"
    message: str = "账号已被禁用"
