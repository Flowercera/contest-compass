// 将后端 additional_info 事件归一化为可渲染的卡片数据。
// 阵营：competitions（赛事推荐）/ clause_sources（赛事资料引用）

export function normalizeAdditionalInfo(raw) {
  if (!raw) return []

  if (Array.isArray(raw)) {
    const items = raw.filter(isObject)
    if (items.length === 0) return []
    if (items.every(isNormalizedInfo)) return items
    if (items.some(isWrapper)) return items.flatMap((item) => normalizeAdditionalInfo(item))
    if (items.some(looksLikeCompetition)) {
      return competitionInfo(items, inferCompetitionTitle(items))
    }
    return sourceInfo(items)
  }

  if (!isObject(raw)) return []

  const sources = raw.clause_sources ?? raw.sources
  if (sources) return sourceInfo(sources)

  const competitions =
    raw.competitions ??
    raw.recommendations ??
    raw.candidate_competitions ??
    raw.candidates_competitions
  if (competitions) {
    return competitionInfo(competitions, inferCompetitionTitle(competitions))
  }

  if (looksLikeCompetition(raw)) return competitionInfo([raw], '推荐赛事')

  return sourceInfo(raw)
}

export function attachInfoToLastAssistantMessage(messages, info) {
  if (info.length === 0) return messages
  for (let index = messages.length - 1; index >= 0; index -= 1) {
    if (messages[index].role === 'assistant') {
      const next = messages.slice()
      next[index] = {
        ...messages[index],
        additionalInfo: [...(messages[index].additionalInfo ?? []), ...info]
      }
      return next
    }
  }
  return messages
}

function sourceInfo(raw) {
  const sources = normalizeSources(raw)
  return sources.length ? [{ type: 'clause_sources', sources }] : []
}

function competitionInfo(raw, title) {
  const competitions = Array.isArray(raw) ? raw.filter(isObject) : []
  return competitions.length ? [{ type: 'competitions', title, competitions }] : []
}

function normalizeSources(raw) {
  const entries = Array.isArray(raw)
    ? raw.map((item) => [undefined, item])
    : Object.entries(isObject(raw) ? raw : {})
  return entries
    .filter(([, item]) => isObject(item))
    .map(([sourceId, item]) => ({
      ...item,
      source_id: String(item.source_id ?? sourceId ?? '')
    }))
    .filter((item) => item.source_id)
}

function isObject(value) {
  return Boolean(value) && typeof value === 'object' && !Array.isArray(value)
}

function isNormalizedInfo(item) {
  return item.type === 'clause_sources' || item.type === 'competitions'
}

function isWrapper(item) {
  return (
    'sources' in item ||
    'clause_sources' in item ||
    'competitions' in item ||
    'recommendations' in item ||
    'candidate_competitions' in item ||
    'candidates_competitions' in item
  )
}

function looksLikeCompetition(record) {
  return Boolean(
    record.title ||
      record.competition_name ||
      record.organizer ||
      record.deadline ||
      record.registration_method ||
      record.registration_at
  )
}

function inferCompetitionTitle(items) {
  const first = items.find(isObject)
  return first?.competition_id ? '候选赛事' : '推荐赛事'
}
