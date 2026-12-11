from pathlib import Path

from pydantic import Field, computed_field, PostgresDsn
from pydantic_settings import BaseSettings, SettingsConfigDict

APP_ROOT = Path(__file__).resolve().parents[2]


class EnvSettings(BaseSettings):
    """公共 settings，配置 .env 文件位置"""

    model_config = SettingsConfigDict(
        env_file=(APP_ROOT / ".env",),
        env_file_encoding="utf-8",
        extra="ignore",
    )


class AppSettings(EnvSettings):
    """应用相关设置"""

    name: str = Field(alias="APP_NAME")
    host: str = Field(alias="APP_HOST", default="127.0.0.1")
    port: int = Field(alias="APP_PORT", default=8001)
    debug: bool = Field(alias="APP_DEBUG", default=True, description="是否开启 FastAPI 的 DEBUG 模式")


class DatabaseSettings(EnvSettings):
    """数据库相关设置"""

    host: str = Field(alias="DB_HOST", default="127.0.0.1")
    port: int = Field(alias="DB_PORT", default=5432)
    name: str = Field(alias="DB_NAME", default="competition_agent")
    user: str = Field(alias="DB_USER", default="agent")
    password: str = Field(alias="DB_PASSWORD", default="change-me")
    echo: bool = Field(alias="DB_ECHO", default=False)
    pool_size: int = Field(alias="DB_POOL_SIZE", default=5)
    max_overflow: int = Field(alias="DB_MAX_OVERFLOW", default=10)
    pool_recycle: int = Field(alias="DB_POOL_RECYCLE", default=1800)

    def build_url(self, scheme: str) -> str:
        return PostgresDsn.build(
            scheme=scheme,
            host=self.host,
            port=self.port,
            username=self.user,
            password=self.password,
            path=self.name,
        ).encoded_string()

    @computed_field
    @property
    def url(self) -> str:
        return self.build_url("postgresql+asyncpg")

    @computed_field
    @property
    def checkpoint_url(self) -> str:
        return self.build_url("postgresql")


class PortalDatabaseSettings(EnvSettings):
    """Spring 主库只读设置，用于查询门户赛事数据"""

    host: str = Field(alias="PORTAL_DB_HOST", default="127.0.0.1")
    port: int = Field(alias="PORTAL_DB_PORT", default=5432)
    name: str = Field(alias="PORTAL_DB_NAME", default="competition_portal")
    user: str = Field(alias="PORTAL_DB_USER", default="postgres")
    password: str = Field(alias="PORTAL_DB_PASSWORD", default="postgres")
    echo: bool = Field(alias="PORTAL_DB_ECHO", default=False)

    @computed_field
    @property
    def url(self) -> str:
        return PostgresDsn.build(
            scheme="postgresql+asyncpg",
            host=self.host,
            port=self.port,
            username=self.user,
            password=self.password,
            path=self.name,
        ).encoded_string()


class AuthSettings(EnvSettings):
    """学生 JWT 校验设置，密钥须与 Spring 的 jwt.student-secret 一致"""

    jwt_secret: str = Field(alias="JWT_SECRET")
    leeway_seconds: int = Field(alias="JWT_LEEWAY_SECONDS", default=60)


class LLMSettings(EnvSettings):
    """模型相关配置"""

    api_key: str = Field(alias="DEEPSEEK_API_KEY")
    chat_model: str = Field(alias="CHAT_MODEL", default="deepseek-v4-flash")
    dashscope_api_key: str = Field(alias="DASHSCOPE_API_KEY")
    dashscope_base_url: str | None = Field(alias="DASHSCOPE_BASE_URL", default=None)
    timeout_seconds: float = Field(alias="LLM_TIMEOUT_SECONDS", default=60)
    max_retries: int = Field(alias="LLM_MAX_RETRIES", default=1)


class LoggingSettings(EnvSettings):
    """日志相关配置"""

    level: str = Field(alias="LOGGING_LEVEL", default="INFO")


class RAGSettings(EnvSettings):
    """RAG 向量库相关配置"""

    # 生产可用本地文件路径（Milvus Lite），如 /data/milvus_lite.db；为空时回退到 host/port。
    # 不要用 MILVUS_URI：pymilvus 会读取该环境变量并只接受 http(s) 地址。
    milvus_uri: str | None = Field(alias="MILVUS_CONN_URI", default=None)
    milvus_host: str = Field(alias="MILVUS_HOST", default="127.0.0.1")
    milvus_port: int = Field(alias="MILVUS_PORT", default=19530)
    collection_name: str = Field(alias="MILVUS_COLLECTION", default="competition_materials")
    timeout_seconds: float = Field(alias="RAG_TIMEOUT_SECONDS", default=20)

    @computed_field
    @property
    def milvus_url(self) -> str:
        if self.milvus_uri:
            return self.milvus_uri
        return f"http://{self.milvus_host}:{self.milvus_port}"


class CORSSettings(EnvSettings):
    """跨域来源，逗号分隔"""

    origins_raw: str = Field(
        alias="CORS_ORIGINS",
        default="http://localhost:5173,http://127.0.0.1:5173",
    )

    @property
    def origins(self) -> list[str]:
        return [origin.strip() for origin in self.origins_raw.split(",") if origin.strip()]


class Settings(BaseSettings):
    app: AppSettings = Field(default_factory=AppSettings)
    db: DatabaseSettings = Field(default_factory=DatabaseSettings)
    portal_db: PortalDatabaseSettings = Field(default_factory=PortalDatabaseSettings)
    auth: AuthSettings = Field(default_factory=AuthSettings)
    llm: LLMSettings = Field(default_factory=LLMSettings)
    logging: LoggingSettings = Field(default_factory=LoggingSettings)
    rag: RAGSettings = Field(default_factory=RAGSettings)
    cors: CORSSettings = Field(default_factory=CORSSettings)


settings = Settings()
