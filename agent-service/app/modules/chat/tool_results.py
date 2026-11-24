import json

from langchain_core.messages import ToolMessage

COMPETITION_TOOL_NAME = "query_candidate_competitions"


def extract_competitions_from_tool_message(message: ToolMessage) -> list[dict]:
    """从工具消息中取出赛事卡片数据；非赛事工具或解析失败返回空列表。"""
    if message.name != COMPETITION_TOOL_NAME:
        return []
    content = message.content
    if isinstance(content, str):
        try:
            content = json.loads(content)
        except json.JSONDecodeError:
            return []
    if not isinstance(content, list):
        return []
    return [item for item in content if isinstance(item, dict)]
