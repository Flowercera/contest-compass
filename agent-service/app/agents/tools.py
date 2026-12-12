import asyncio
from datetime import date

from fastapi.encoders import jsonable_encoder
from langchain_core.runnables import RunnableConfig
from langchain_core.tools import tool

from app.core.config import settings
from app.core.logging import get_logger
from app.infra.portal_database import PortalSessionFactory
from app.modules.competition.repository import CompetitionRepository
from app.modules.competition.service import CompetitionService
from app.modules.student.repository import get_profile
from app.modules.student.stage import compute_current_stage

logger = get_logger(__name__)


@tool
async def query_candidate_competitions(
    categories: list[str],
    level: str | None = None,
    deadline_before: date | None = None,
    limit_per_category: int = 5,
):
    """
    根据赛事类别和条件查询可用于推荐的候选赛事。当用户咨询具体赛事或需要赛事推荐时使用。

    Args:
        categories: 赛事类别列表，可选值为 学科竞赛、创新创业、设计创意、文体活动、职业技能、其他。
        level: 赛事级别，可选值为 省级、国家级、国际级；不传表示不限级别。
        deadline_before: 报名截止日期上限，只返回截止日期不晚于该日期的赛事；不传表示不限。
        limit_per_category: 每个类别最多返回的赛事数量，默认 5。
    """
    async with PortalSessionFactory() as session:
        service = CompetitionService(session)
        competitions = await service.list_candidates(
            categories=categories,
            level=level,
            deadline_before=deadline_before,
            limit_per_category=limit_per_category,
        )
        data = jsonable_encoder(competitions)

    for item in data:
        item["detail_url"] = f"/detail/{item['id']}"
    return data


@tool
async def retriever_competition_doc(query: str, competition_id: int, k: int = 4):
    """
    查询指定赛事的章程、参赛规则、赛制、报名要求、评奖办法等条款资料。当用户询问具体赛事的规则细节时使用。

    Args:
        query: 需要从赛事资料中查询的问题。
        competition_id: 赛事 ID，必须取自 query_candidate_competitions 返回的 id。
        k: 返回的资料块数量，默认 4。
    """
    async with PortalSessionFactory() as session:
        knowledge_file = await CompetitionRepository(session).get_knowledge_file(competition_id)
    if not knowledge_file:
        logger.info("赛事未配置知识库文件，跳过检索", competition_id=competition_id)
        return []

    # 延迟导入，避免 Agent 初始化时连接 Milvus
    from app.rag import retriever

    # 检索包含 embedding 与 Milvus 查询，超时后交由对话层统一兜底
    async with asyncio.timeout(settings.rag.timeout_seconds):
        chunks = await retriever.retrieve(query, k, competition_id)
    return [
        f"section_path: {chunk.section_path}\ncontent: {chunk.content}"
        for chunk in chunks
    ]


@tool
async def query_student_profile(config: RunnableConfig):
    """查询当前登录学生的专业、年级、身份、在读阶段和“我的现状”（self_description）。当用户请求推荐赛事、但未在对话中说明专业或年级时调用，不要直接询问用户。current_stage 已按当前时间由程序算好，直接使用即可。"""
    user_id = config.get("configurable", {}).get("user_id")
    if not isinstance(user_id, int) or isinstance(user_id, bool) or user_id <= 0:
        return {}
    profile = await get_profile(user_id)
    if profile:
        profile["current_stage"] = compute_current_stage(
            profile.get("grade", ""), profile.get("education", "")
        )
    return profile
