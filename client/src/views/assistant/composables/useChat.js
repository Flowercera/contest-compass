import { ref } from 'vue'
import {
  ApiError,
  createChatThread,
  deleteChatThread,
  getChatHistory,
  listChatThreads,
  renameChatThread,
  streamChat
} from '@/api/agent'
import { attachInfoToLastAssistantMessage, normalizeAdditionalInfo } from '@/utils/additionalInfo'

const DEFAULT_THREAD_TITLE = '赛事咨询'

export function useChat({ onUnauthorized } = {}) {
  const threads = ref([])
  const activeThreadId = ref(null)
  const messages = ref([])
  const input = ref('')
  const loadingThreads = ref(false)
  const loadingMessages = ref(false)
  const sending = ref(false)
  const error = ref('')
  const pendingInterrupt = ref(null)

  let controller = null
  let initialized = false

  function handleError(reason, fallback) {
    if (reason?.name === 'AbortError') return
    if (reason instanceof ApiError && reason.status === 401) {
      onUnauthorized?.()
      return
    }
    if (reason?.name === 'TimeoutError') {
      error.value = 'AI 回复超时，请稍后重试'
      return
    }
    if (reason instanceof TypeError) {
      error.value = '网络异常，请检查网络后重试'
      return
    }
    error.value = reason instanceof Error && reason.message ? reason.message : fallback
  }

  async function init() {
    if (initialized) return
    initialized = true
    loadingThreads.value = true
    error.value = ''
    try {
      const loaded = await listChatThreads()
      if (!loaded.length) {
        const thread = await createChatThread()
        threads.value = [thread]
        activeThreadId.value = thread.id
        messages.value = []
        pendingInterrupt.value = null
        return
      }
      threads.value = loaded
      activeThreadId.value = loaded[0].id
      await loadMessages(loaded[0].id)
    } catch (reason) {
      handleError(reason, '会话加载失败')
    } finally {
      loadingThreads.value = false
    }
  }

  async function loadMessages(threadId) {
    loadingMessages.value = true
    error.value = ''
    try {
      const history = await getChatHistory(threadId)
      messages.value = normalizeHistoryMessages(history.messages)
      pendingInterrupt.value = normalizeInterrupt(history.interrupt)
    } catch (reason) {
      handleError(reason, '会话历史加载失败')
    } finally {
      loadingMessages.value = false
    }
  }

  async function openThread(threadId) {
    if (threadId === activeThreadId.value || sending.value) return
    activeThreadId.value = threadId
    messages.value = []
    pendingInterrupt.value = null
    await loadMessages(threadId)
  }

  async function createThread() {
    if (sending.value) return null
    error.value = ''
    try {
      const thread = await createChatThread()
      threads.value = [thread, ...threads.value]
      activeThreadId.value = thread.id
      messages.value = []
      pendingInterrupt.value = null
      return thread
    } catch (reason) {
      handleError(reason, '新建会话失败')
      return null
    }
  }

  async function autoTitleThread(threadId, text) {
    const thread = threads.value.find((item) => item.id === threadId)
    if (!thread || thread.title !== DEFAULT_THREAD_TITLE) return
    const title = text.slice(0, 20)
    threads.value = threads.value.map((item) =>
      item.id === threadId ? { ...item, title } : item
    )
    try {
      await renameChatThread(threadId, title)
    } catch {
      // 标题持久化失败不影响当前对话，刷新后仍会回落到默认名称
    }
  }

  async function renameThread({ threadId, title }) {
    error.value = ''
    try {
      const updated = await renameChatThread(threadId, title)
      threads.value = threads.value.map((thread) =>
        thread.id === updated.id ? { ...thread, ...updated } : thread
      )
    } catch (reason) {
      handleError(reason, '重命名会话失败')
    }
  }

  async function deleteThread(threadId) {
    error.value = ''
    try {
      await deleteChatThread(threadId)
      const nextThreads = threads.value.filter((thread) => thread.id !== threadId)
      threads.value = nextThreads
      if (activeThreadId.value === threadId) {
        const next = nextThreads[0]
        activeThreadId.value = next?.id ?? null
        messages.value = []
        pendingInterrupt.value = null
        if (next) await loadMessages(next.id)
      }
    } catch (reason) {
      handleError(reason, '删除会话失败')
    }
  }

  async function send(content) {
    const text = String(content ?? '').trim()
    if (!text || sending.value) return
    error.value = ''
    pendingInterrupt.value = null
    input.value = ''
    sending.value = true
    controller = new AbortController()

    try {
      let threadId = activeThreadId.value
      if (!threadId) {
        const thread = await createChatThread()
        threads.value = [thread, ...threads.value]
        activeThreadId.value = thread.id
        threadId = thread.id
      }
      messages.value = [
        ...messages.value,
        { role: 'user', content: text },
        { role: 'assistant', content: '' }
      ]
      await streamChat(threadId, { message: text }, createHandlers(), controller.signal)
      await autoTitleThread(threadId, text)
    } catch (reason) {
      removeEmptyAssistantMessage()
      handleError(reason, '消息发送失败')
    } finally {
      sending.value = false
      controller = null
    }
  }

  async function decide({ action, reason }) {
    if (sending.value || !activeThreadId.value) return
    error.value = ''
    pendingInterrupt.value = null
    sending.value = true
    controller = new AbortController()

    const decision =
      action === 'approve'
        ? { action: 'approve' }
        : { action: 'reject', reject_reason: String(reason ?? '').trim() || '用户未填写原因' }
    const userText =
      action === 'approve' ? '确认提交报名' : `继续调整：${String(reason ?? '').trim() || '无'}`

    messages.value = [
      ...messages.value,
      { role: 'user', content: userText },
      { role: 'assistant', content: '' }
    ]

    try {
      await streamChat(activeThreadId.value, { decision }, createHandlers(), controller.signal)
    } catch (err) {
      removeEmptyAssistantMessage()
      handleError(err, '操作提交失败')
    } finally {
      sending.value = false
      controller = null
    }
  }

  function stop() {
    controller?.abort()
  }

  function createHandlers() {
    return {
      onMessage(chunk) {
        const last = messages.value[messages.value.length - 1]
        if (last?.role === 'assistant') last.content += chunk
      },
      onAdditionalInfo(raw) {
        const info = normalizeAdditionalInfo(raw)
        if (info.length) {
          messages.value = attachInfoToLastAssistantMessage(messages.value, info)
        }
      },
      onInterrupt(interrupt) {
        pendingInterrupt.value = interrupt
        removeEmptyAssistantMessage()
      },
      onError(message) {
        removeEmptyAssistantMessage()
        error.value = message || 'AI 服务暂时不可用，请稍后重试'
      }
    }
  }

  function removeEmptyAssistantMessage() {
    const last = messages.value[messages.value.length - 1]
    if (last?.role === 'assistant' && !last.content) {
      messages.value = messages.value.slice(0, -1)
    }
  }

  function reset() {
    controller?.abort()
    controller = null
    initialized = false
    threads.value = []
    activeThreadId.value = null
    messages.value = []
    input.value = ''
    loadingThreads.value = false
    loadingMessages.value = false
    sending.value = false
    error.value = ''
    pendingInterrupt.value = null
  }

  return {
    threads,
    activeThreadId,
    messages,
    input,
    loadingThreads,
    loadingMessages,
    sending,
    error,
    pendingInterrupt,
    init,
    openThread,
    createThread,
    renameThread,
    deleteThread,
    send,
    decide,
    stop,
    reset
  }
}

function normalizeHistoryMessages(list) {
  return (list ?? []).map((message) => ({
    role: message.role,
    content: message.content ?? '',
    additionalInfo: normalizeAdditionalInfo(message.additional_info)
  }))
}

function normalizeInterrupt(interrupt) {
  if (!interrupt || typeof interrupt !== 'object') return null
  return {
    plan: interrupt.plan,
    confirm_info: interrupt.confirm_info ?? '请确认操作',
    action: Array.isArray(interrupt.action) ? interrupt.action : ['approve', 'reject']
  }
}
