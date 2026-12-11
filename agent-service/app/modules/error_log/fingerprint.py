import hashlib
import re

MESSAGE_FIRST_LINE_LIMIT = 200
_LINE_BREAK = re.compile(r"[\r\n]")


def build_fingerprint(
    service: str,
    exception_type: str,
    request_method: str | None,
    request_path: str | None,
    message: str | None,
) -> str:
    """与 server 的 ErrorFingerprint 保持同一规则（跨语言契约）。

    首行：在首个 \\r 或 \\n 处截断；仅裁剪首尾 ASCII 空格与制表符；
    Python 切片按 Unicode 码点计，与 Java 的码点截断一致。
    """
    first_line = _LINE_BREAK.split(message or "", maxsplit=1)[0].strip(" \t")[
        :MESSAGE_FIRST_LINE_LIMIT
    ]
    raw = (
        f"{service or ''}|{exception_type or ''}|"
        f"{request_method or ''} {request_path or ''}|{first_line}"
    )
    return hashlib.sha256(raw.encode("utf-8")).hexdigest()
