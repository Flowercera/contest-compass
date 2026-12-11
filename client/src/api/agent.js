import { useStudentAuth } from '@/store/studentAuth'

export const API_BASE = '/api/v1'

// 当前阶段 Python agent 服务尚未接入，默认启用内置 mock 以便独立演示；
// 后端就绪后设置 VITE_AGENT_MOCK=false（或在 .env 中配置）即可切换到真实接口。
const USE_MOCK = import.meta.env.VITE_AGENT_MOCK !== 'false'

export class ApiError extends Error {
  constructor(message, status) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

const REQUEST_TIMEOUT_MS = 15000
// 首字节要等意图识别 + 推荐 Agent 首次输出，给足余量；需小于 nginx 的 300s
const STREAM_IDLE_TIMEOUT_MS = 120000

// 把浏览器的底层网络异常转成用户看得懂的中文；用户主动停止（AbortError）原样抛出
function friendlyFetchError(reason, timeoutMessage = '请求超时，请稍后重试') {
  if (reason instanceof ApiError) return reason
  if (reason?.name === 'AbortError') return reason
  if (reason?.name === 'TimeoutError') return new ApiError(timeoutMessage, 0)
  if (reason instanceof TypeError) return new ApiError('网络异常，请检查网络后重试', 0)
  return new ApiError('服务暂时不可用，请稍后再试', 0)
}

// 学生 JWT 的唯一取值点，由 agent-service 验签后取 userId
function currentToken() {
  const token = useStudentAuth().token
  if (!token) {
    throw new ApiError('请先登录', 401)
  }
  return token
}

async function request(path, init = {}) {
  const timeout = AbortSignal.timeout(REQUEST_TIMEOUT_MS)
  let response
  try {
    response = await fetch(`${API_BASE}${path}`, {
      ...init,
      signal: init.signal ? AbortSignal.any([init.signal, timeout]) : timeout,
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${currentToken()}`,
        ...init.headers
      }
    })
  } catch (reason) {
    throw friendlyFetchError(reason)
  }
  if (!response.ok) {
    const error = await response.json().catch(() => null)
    throw new ApiError(
      error?.detail ?? error?.message ?? '请求失败，请稍后重试',
      response.status
    )
  }
  if (response.status === 204) return undefined
  return response.json()
}

export function listChatThreads() {
  return USE_MOCK ? mockListThreads() : request('/chat-threads')
}

export function createChatThread(title = '赛事咨询') {
  return USE_MOCK
    ? mockCreateThread(title)
    : request('/chat-threads', { method: 'POST', body: JSON.stringify({ title }) })
}

export function getChatHistory(threadId) {
  return USE_MOCK
    ? mockGetHistory(threadId)
    : request(`/chat-threads/${encodeURIComponent(threadId)}/messages`)
}

export function renameChatThread(threadId, title) {
  return USE_MOCK
    ? mockRenameThread(threadId, title)
    : request(`/chat-threads/${encodeURIComponent(threadId)}`, {
        method: 'PATCH',
        body: JSON.stringify({ title })
      })
}

export async function deleteChatThread(threadId) {
  if (USE_MOCK) return mockDeleteThread(threadId)
  await request(`/chat-threads/${encodeURIComponent(threadId)}`, { method: 'DELETE' })
}

/**
 * 流式对话。handlers: { onMessage, onAdditionalInfo, onInterrupt, onError }
 * 传入 signal 可中途停止（AbortController）。
 */
export async function streamChat(threadId, input, handlers, signal) {
  if (USE_MOCK) return mockStream(threadId, input, handlers, signal)

  // 内部 controller 用于空闲超时；与用户手动停止的 signal 合并
  const controller = new AbortController()
  const combinedSignal = signal ? AbortSignal.any([signal, controller.signal]) : controller.signal
  let timedOut = false
  let idleTimer = null
  const resetIdleTimer = () => {
    clearTimeout(idleTimer)
    idleTimer = setTimeout(() => {
      timedOut = true
      controller.abort()
    }, STREAM_IDLE_TIMEOUT_MS)
  }

  try {
    resetIdleTimer()
    const response = await fetch(`${API_BASE}/chat`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${currentToken()}`
      },
      body: JSON.stringify({ thread_id: threadId, ...input }),
      signal: combinedSignal
    })
    if (!response.ok || !response.body) {
      const error = await response.json().catch(() => null)
      throw new ApiError(
        error?.detail ?? error?.message ?? '消息发送失败，请稍后重试',
        response.status
      )
    }
    await readSseStream(response.body, handlers, resetIdleTimer)
  } catch (reason) {
    if (timedOut) throw new ApiError('AI 回复超时，请稍后重试', 0)
    throw friendlyFetchError(reason, 'AI 回复超时，请稍后重试')
  } finally {
    clearTimeout(idleTimer)
  }
}

async function readSseStream(body, handlers, onChunk) {
  const reader = body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''
  while (true) {
    const { value, done } = await reader.read()
    if (done) break
    onChunk?.()
    buffer += decoder.decode(value, { stream: true })
    const parts = buffer.split(/\r?\n\r?\n/)
    buffer = parts.pop() ?? ''
    parts.forEach((eventText) => handleSseEvent(eventText, handlers))
  }
  if (buffer.trim()) handleSseEvent(buffer, handlers)
}

function handleSseEvent(eventText, handlers) {
  const lines = eventText.split(/\r?\n/)
  const event = lines.find((line) => line.startsWith('event:'))?.slice(6).trim()
  const data = lines
    .filter((line) => line.startsWith('data:'))
    .map((line) => line.slice(5).trimStart())
    .join('\n')
  if (!data) return

  if (event === 'error') {
    handlers.onError?.(parseSseMessage(data))
    return
  }
  if (event === 'message') {
    handlers.onMessage?.(parseSseMessage(data))
    return
  }
  if (event === 'interrupt') {
    const interrupt = parseInterrupt(data)
    if (interrupt) handlers.onInterrupt?.(interrupt)
    return
  }
  if (event === 'additional_info') {
    handlers.onAdditionalInfo?.(parseJsonLike(data) ?? data)
  }
}

function parseSseMessage(data) {
  try {
    const value = JSON.parse(data)
    return typeof value === 'string' ? value : JSON.stringify(value)
  } catch {
    return data
  }
}

function parseInterrupt(data) {
  const parsed = parseJsonLike(data)
  const value = Array.isArray(parsed) ? parsed[0] : parsed
  if (!value || typeof value !== 'object') return null
  if (!('plan' in value) || typeof value.confirm_info !== 'string') return null
  return {
    plan: value.plan,
    confirm_info: value.confirm_info,
    action: Array.isArray(value.action)
      ? value.action.filter((item) => item === 'approve' || item === 'reject')
      : ['approve', 'reject']
  }
}

function parseJsonLike(data) {
  try {
    return JSON.parse(data)
  } catch {
    return null
  }
}

// ---------------- mock 实现（仅用于无后端演示） ----------------

const mockThreads = []
const mockMessages = {}
let mockSeq = 1

function nowIso() {
  return new Date().toISOString()
}

function mockThread(thread) {
  return { ...thread }
}

function mockListThreads() {
  currentToken()
  return Promise.resolve(mockThreads.map(mockThread))
}

function mockCreateThread(title) {
  currentToken()
  const thread = {
    id: `mock-${mockSeq++}`,
    title,
    created_at: nowIso(),
    updated_at: nowIso()
  }
  mockThreads.unshift(thread)
  mockMessages[thread.id] = []
  return Promise.resolve(mockThread(thread))
}

function mockGetHistory(threadId) {
  currentToken()
  return Promise.resolve({
    thread_id: threadId,
    messages: (mockMessages[threadId] ?? []).map((message) => ({ ...message })),
    interrupt: null
  })
}

function mockRenameThread(threadId, title) {
  const thread = mockThreads.find((item) => item.id === threadId)
  if (!thread) return Promise.reject(new ApiError('会话不存在', 404))
  thread.title = title
  thread.updated_at = nowIso()
  return Promise.resolve(mockThread(thread))
}

function mockDeleteThread(threadId) {
  const index = mockThreads.findIndex((item) => item.id === threadId)
  if (index >= 0) mockThreads.splice(index, 1)
  delete mockMessages[threadId]
  return Promise.resolve()
}

function sleep(ms, signal) {
  return new Promise((resolve, reject) => {
    if (signal?.aborted) {
      reject(new DOMException('Aborted', 'AbortError'))
      return
    }
    const timer = setTimeout(resolve, ms)
    signal?.addEventListener(
      'abort',
      () => {
        clearTimeout(timer)
        reject(new DOMException('Aborted', 'AbortError'))
      },
      { once: true }
    )
  })
}

function chunkText(text) {
  const chunks = []
  let index = 0
  while (index < text.length) {
    const size = 2 + Math.floor(Math.random() * 3)
    chunks.push(text.slice(index, index + size))
    index += size
  }
  return chunks
}

async function mockStream(threadId, input, handlers, signal) {
  currentToken()
  const history = mockMessages[threadId] ?? (mockMessages[threadId] = [])
  const reply = buildMockReply(input)
  const userText = input.decision
    ? input.decision.action === 'approve'
      ? '确认提交报名'
      : `取消报名：${input.decision.reject_reason || ''}`
    : input.message
  history.push({ role: 'user', content: userText })

  for (const chunk of chunkText(reply.content)) {
    await sleep(18, signal)
    handlers.onMessage?.(chunk)
  }
  for (const info of reply.additionalInfo) {
    await sleep(120, signal)
    handlers.onAdditionalInfo?.(info)
  }
  if (reply.interrupt) {
    await sleep(160, signal)
    handlers.onInterrupt?.(reply.interrupt)
  }

  history.push({
    role: 'assistant',
    content: reply.content,
    additional_info: reply.additionalInfo
  })
}

function buildMockReply(input) {
  if (input.decision) {
    if (input.decision.action === 'approve') {
      return {
        content:
          '已为你提交参赛报名申请，后续请留意学校通知。\n\n如果需要，我还可以帮你整理**备赛时间线**或推荐相关赛事。',
        additionalInfo: []
      }
    }
    return {
      content: `已取消本次报名。\n\n原因记录：${input.decision.reject_reason || '未填写'}。你可以告诉我需要调整的地方，我再帮你重新梳理方案。`,
      additionalInfo: []
    }
  }

  const message = input.message ?? ''
  if (/报名|参赛|提交/.test(message)) {
    return {
      content:
        '我根据你提供的信息整理了一份报名方案，请确认以下内容后再提交。\n\n- 赛事：2026 全国大学生数学建模竞赛\n- 级别：国家级\n- 报名方式：学校统一报名\n\n确认无误后点击下方按钮提交。',
      additionalInfo: [],
      interrupt: {
        plan: {
          name: '参赛报名申请',
          summary: '确认后将提交至赛事组织方，报名截止前可以撤回。',
          items: [
            {
              name: '2026 全国大学生数学建模竞赛',
              description: '三人组队，需一名指导教师'
            }
          ]
        },
        confirm_info: '是否确认提交参赛报名？',
        action: ['approve', 'reject']
      }
    }
  }

  return {
    content:
      '根据你的专业和时间安排，我推荐关注以下赛事：\n\n**2026 全国大学生数学建模竞赛** 适合有一定数学与编程基础的同学，报名截止时间为 2026-12-20。[S1]\n\n- 建议提前 2 周组队并确认指导教师\n- 可先参加校内选拔积累经验\n\n如果你想了解报名流程或备赛计划，可以继续告诉我。',
    additionalInfo: [
      {
        sources: [
          {
            source_id: 'S1',
            document_name: '学科竞赛管理办法（2026）',
            section_path: '第三章 / 报名与参赛',
            clause_no: 'XK-2026-012',
            content:
              '## 报名要求\n\n参赛学生须为全日制在校本科生，以团队形式报名，每队不超过 3 人，并配备 1 名指导教师。\n\n## 时间安排\n\n每年 5 月开始校内报名，6 月完成资格审查。'
          }
        ]
      },
      {
        competitions: [
          {
            id: 1,
            title: '2026 全国大学生数学建模竞赛',
            level: 3,
            category: 1,
            organizer: '教育部高等教育司',
            deadline: '2026-12-20',
            registration_method: '学校统一报名',
            reason: '与你的数学建模兴趣匹配，建议优先关注'
          }
        ]
      }
    ]
  }
}
