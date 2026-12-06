from datetime import date

from sqlalchemy import BigInteger, Date, SmallInteger, String, Text
from sqlalchemy.orm import DeclarativeBase, Mapped, mapped_column


class PortalBase(DeclarativeBase):
    """与 agent 自有库分离的基类，避免被 create_all 建到 agent 库。"""


class Competition(PortalBase):
    """Spring 主库中的赛事（只读映射）"""

    __tablename__ = "competition"
    __table_args__ = {"schema": "portal"}

    id: Mapped[int] = mapped_column(BigInteger, primary_key=True)
    title: Mapped[str] = mapped_column(String(200))
    organizer: Mapped[str] = mapped_column(String(200))
    level: Mapped[int] = mapped_column(SmallInteger)
    category: Mapped[int] = mapped_column(SmallInteger)
    status: Mapped[int] = mapped_column(SmallInteger)
    description: Mapped[str | None] = mapped_column(Text)
    signup_method: Mapped[str | None] = mapped_column(String(500))
    deadline: Mapped[date | None] = mapped_column(Date)
    official_url: Mapped[str | None] = mapped_column(String(500))
    audience: Mapped[str | None] = mapped_column(String(200))
    knowledge_file: Mapped[str | None] = mapped_column(String(200))
