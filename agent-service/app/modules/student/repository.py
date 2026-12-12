from app.infra.portal_database import PortalSessionFactory

from .models import Student


async def get_profile(user_id: int) -> dict[str, str]:
    """查询学生专业与年级，查不到时返回空字典。"""
    async with PortalSessionFactory() as session:
        student = await session.get(Student, user_id)
    if student is None:
        return {}
    return {
        "major": student.major or "",
        "grade": student.grade or "",
        "education": student.education or "",
        "self_description": student.self_description or "",
    }
