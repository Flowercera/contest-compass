from sqlalchemy import BigInteger, SmallInteger, String
from sqlalchemy.orm import Mapped, mapped_column

from app.modules.competition.models import PortalBase


class Student(PortalBase):
    """Spring 主库中的学生（只读映射）"""

    __tablename__ = "student"
    __table_args__ = {"schema": "portal"}

    id: Mapped[int] = mapped_column(BigInteger, primary_key=True)
    email: Mapped[str] = mapped_column(String(254))
    nickname: Mapped[str] = mapped_column(String(50))
    major: Mapped[str | None] = mapped_column(String(100))
    grade: Mapped[str | None] = mapped_column(String(20))
    education: Mapped[str | None] = mapped_column(String(10))
    status: Mapped[int] = mapped_column(SmallInteger)
    self_description: Mapped[str | None] = mapped_column(String(500))
