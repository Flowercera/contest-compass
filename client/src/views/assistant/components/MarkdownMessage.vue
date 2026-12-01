<template>
  <div class="markdown-message">
    <template v-for="(block, index) in blocks" :key="index">
      <component
        :is="headingTag(block.level)"
        v-if="block.type === 'heading'"
        class="md-heading"
      >
        <InlineText :nodes="block.nodes" :render-citation="handleCitation" />
      </component>
      <p v-else-if="block.type === 'paragraph'" class="md-paragraph">
        <InlineText :nodes="block.nodes" :render-citation="handleCitation" />
      </p>
      <blockquote v-else-if="block.type === 'quote'" class="md-quote">
        <InlineText :nodes="block.nodes" :render-citation="handleCitation" />
      </blockquote>
      <ol
        v-else-if="block.type === 'list' && block.ordered"
        class="md-list"
        :start="block.start"
      >
        <li v-for="(item, itemIndex) in block.items" :key="itemIndex" :value="item.number">
          <InlineText :nodes="item.nodes" :render-citation="handleCitation" />
        </li>
      </ol>
      <ul v-else-if="block.type === 'list'" class="md-list">
        <li v-for="(item, itemIndex) in block.items" :key="itemIndex">
          <InlineText :nodes="item.nodes" :render-citation="handleCitation" />
        </li>
      </ul>
      <pre v-else-if="block.type === 'code'" class="md-code"><code>{{ block.text }}</code></pre>
      <div v-else-if="block.type === 'table'" class="md-table-wrap">
        <table>
          <thead>
            <tr>
              <th v-for="(header, headerIndex) in block.headers" :key="headerIndex">
                <InlineText :nodes="header" :render-citation="handleCitation" />
              </th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(row, rowIndex) in block.rows" :key="rowIndex">
              <td v-for="(cell, cellIndex) in row" :key="cellIndex">
                <InlineText :nodes="cell" :render-citation="handleCitation" />
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, h } from 'vue'

const props = defineProps({
  content: { type: String, default: '' },
  sourceRefs: { type: Array, default: () => [] }
})

const emit = defineEmits(['source-click'])

// 纯文本节点渲染，不使用 v-html，避免恶意 HTML 被执行
function renderNodes(nodes, renderCitation) {
  return (nodes ?? []).map((node, index) => {
    switch (node.type) {
      case 'strong':
        // 加粗内部可能包裹链接（模型常输出 **[赛事名](/detail/9)**），需要递归渲染
        return h(
          'strong',
          { key: index },
          node.nodes ? renderNodes(node.nodes, renderCitation) : node.text
        )
      case 'code':
        return h('code', { key: index, class: 'md-inline-code' }, node.text)
      case 'link':
        return h(
          'a',
          { key: index, href: node.href, target: '_blank', rel: 'noreferrer' },
          node.text
        )
      case 'citation':
        return h(
          'button',
          {
            key: index,
            type: 'button',
            class: 'source-citation',
            onClick: () => renderCitation?.(node.sourceId)
          },
          `[${node.number}]`
        )
      default:
        return node.text
    }
  })
}

function InlineText(inlineProps) {
  return renderNodes(inlineProps.nodes, inlineProps.renderCitation)
}

InlineText.props = ['nodes', 'renderCitation']

const blocks = computed(() => {
  const refs = props.sourceRefs
  return parseBlocks(props.content).map((block) => {
    if (block.type === 'heading' || block.type === 'paragraph' || block.type === 'quote') {
      return { ...block, nodes: parseInline(block.text, refs) }
    }
    if (block.type === 'list') {
      return {
        ...block,
        items: block.items.map((item) => ({
          number: item.number,
          nodes: parseInline(item.text, refs)
        }))
      }
    }
    if (block.type === 'table') {
      return {
        ...block,
        headers: block.headers.map((header) => parseInline(header, refs)),
        rows: block.rows.map((row) =>
          block.headers.map((_, cellIndex) => parseInline(row[cellIndex] ?? '', refs))
        )
      }
    }
    return block
  })
})

function headingTag(level) {
  return `h${Math.min(level + 2, 6)}`
}

function handleCitation(sourceId) {
  emit('source-click', sourceId)
}

function parseBlocks(markdown) {
  const lines = String(markdown).replace(/\r\n/g, '\n').split('\n')
  const blocks = []
  let paragraph = []
  let list = null
  let code = null

  function flushParagraph() {
    if (paragraph.length === 0) return
    blocks.push({ type: 'paragraph', text: paragraph.join('\n') })
    paragraph = []
  }

  function flushList() {
    if (!list) return
    blocks.push({ type: 'list', ordered: list.ordered, items: list.items })
    list = null
  }

  for (let index = 0; index < lines.length; index += 1) {
    const line = lines[index]
    if (line.trim().startsWith('```')) {
      flushParagraph()
      flushList()
      if (code) {
        blocks.push({ type: 'code', text: code.join('\n') })
        code = null
      } else {
        code = []
      }
      continue
    }
    if (code) {
      code.push(line)
      continue
    }

    if (!line.trim()) {
      flushParagraph()
      flushList()
      continue
    }

    const table = parseTable(lines, index)
    if (table) {
      flushParagraph()
      flushList()
      blocks.push({ type: 'table', headers: table.headers, rows: table.rows })
      index = table.nextIndex - 1
      continue
    }

    const heading = /^(#{1,6})\s+(.+)$/.exec(line)
    if (heading) {
      flushParagraph()
      flushList()
      blocks.push({ type: 'heading', level: heading[1].length, text: heading[2] })
      continue
    }

    const unordered = /^\s*[-*]\s+(.+)$/.exec(line)
    const ordered = /^\s*(\d+)[.)]\s+(.+)$/.exec(line)
    if (unordered || ordered) {
      flushParagraph()
      const isOrdered = Boolean(ordered)
      if (!list || list.ordered !== isOrdered) {
        flushList()
        list = {
          ordered: isOrdered,
          items: [],
          start: isOrdered ? Number(ordered[1]) : 1
        }
      }
      list.items.push(
        isOrdered
          ? { text: ordered[2], number: Number(ordered[1]) }
          : { text: unordered[1], number: null }
      )
      continue
    }

    const quote = /^\s*>\s?(.+)$/.exec(line)
    if (quote) {
      flushParagraph()
      flushList()
      blocks.push({ type: 'quote', text: quote[1] })
      continue
    }

    flushList()
    paragraph.push(line)
  }

  if (code) blocks.push({ type: 'code', text: code.join('\n') })
  flushParagraph()
  flushList()
  return blocks
}

function parseInline(text, sourceRefs = []) {
  const nodes = []
  const sourcePattern = sourceRefs.length
    ? sourceRefs.map((item) => escapeRegExp(item.sourceId)).join('|')
    : ''
  const pattern = new RegExp(
    `(\\[[^\\]]+\\]\\([^)]+\\)|\\*\\*[^*]+\\*\\*|\`[^\`]+\`${sourcePattern ? `|\\[?(?:${sourcePattern})\\]?` : ''})`,
    'g'
  )
  let lastIndex = 0
  for (const match of text.matchAll(pattern)) {
    if (match.index > lastIndex) {
      nodes.push({ type: 'text', text: text.slice(lastIndex, match.index) })
    }
    const token = match[0]
    const link = /^\[([^\]]+)\]\(([^)]+)\)$/.exec(token)
    if (link) {
      const href = sanitizeHref(link[2])
      if (href) {
        nodes.push({ type: 'link', text: link[1], href })
      } else {
        nodes.push({ type: 'text', text: token })
      }
    } else if (token.startsWith('**')) {
      nodes.push({ type: 'strong', nodes: parseInline(token.slice(2, -2), sourceRefs) })
    } else if (token.startsWith('`')) {
      nodes.push({ type: 'code', text: token.slice(1, -1) })
    } else {
      const sourceId = token.replace(/^\[/, '').replace(/\]$/, '')
      const source = sourceRefs.find((item) => item.sourceId === sourceId)
      if (source) {
        nodes.push({ type: 'citation', sourceId: source.sourceId, number: source.number })
      } else {
        nodes.push({ type: 'text', text: token })
      }
    }
    lastIndex = match.index + token.length
  }
  if (lastIndex < text.length) {
    nodes.push({ type: 'text', text: text.slice(lastIndex) })
  }
  return nodes
}

function parseTable(lines, startIndex) {
  const header = splitTableRow(lines[startIndex])
  const separator = splitTableRow(lines[startIndex + 1] ?? '')
  if (!header || !separator || header.length === 0 || separator.length !== header.length) {
    return null
  }
  if (!separator.every((cell) => /^:?-{3,}:?$/.test(cell.trim()))) return null

  const rows = []
  let nextIndex = startIndex + 2
  while (nextIndex < lines.length) {
    const row = splitTableRow(lines[nextIndex])
    if (!row || row.length === 0) break
    rows.push(row)
    nextIndex += 1
  }
  return { headers: header, rows, nextIndex }
}

function splitTableRow(line) {
  const trimmed = line.trim()
  if (!trimmed.includes('|')) return null
  return trimmed
    .replace(/^\|/, '')
    .replace(/\|$/, '')
    .split('|')
    .map((cell) => cell.trim())
}

function sanitizeHref(href) {
  let value = String(href).trim()
  const isSafeRelative = (v) => v.startsWith('/') && !v.startsWith('//')
  if (
    /^https?:\/\//i.test(value) ||
    /^mailto:/i.test(value) ||
    value.startsWith('#') ||
    isSafeRelative(value)
  ) {
    return value
  }
  // 模型偶尔把字段名一起写进链接地址（如 "detail_url: /detail/31"），提取冒号后的路径
  const prefixed = /^[a-z_][\w-]*\s*[:：=]\s*(.+)$/i.exec(value)
  if (prefixed) value = prefixed[1].trim()
  if (isSafeRelative(value)) return value
  // 模型有时省略前导斜杠（detail/31），补回站内详情路由
  if (/^detail\/\d+$/i.test(value)) return `/${value}`
  return null
}

function escapeRegExp(value) {
  return value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
}
</script>

<style scoped>
.markdown-message {
  font-size: 14px;
  line-height: 1.75;
  color: var(--color-text-main);
  word-break: break-word;
}

.md-paragraph {
  margin: 0 0 10px;
}

.md-paragraph:last-child {
  margin-bottom: 0;
}

.md-heading {
  margin: 14px 0 8px;
  font-size: 15px;
  font-weight: 600;
}

.md-list {
  margin: 0 0 10px;
  padding-left: 22px;
}

.md-list li {
  margin: 2px 0;
}

.md-quote {
  margin: 0 0 10px;
  padding: 8px 12px;
  border-left: 3px solid var(--color-border);
  background: var(--color-bg-page);
  color: var(--color-text-regular);
}

.md-code {
  margin: 0 0 10px;
  padding: 10px 12px;
  border-radius: 6px;
  background: #1f2937;
  color: #e5e7eb;
  overflow-x: auto;
  font-size: 13px;
}

.md-inline-code {
  padding: 1px 5px;
  border-radius: 4px;
  background: rgba(37, 99, 235, 0.08);
  color: var(--color-primary-dark);
  font-size: 13px;
}

.md-table-wrap {
  margin: 0 0 10px;
  overflow-x: auto;
}

.md-table-wrap table {
  border-collapse: collapse;
  width: 100%;
  font-size: 13px;
}

.md-table-wrap th,
.md-table-wrap td {
  border: 1px solid var(--color-border);
  padding: 6px 10px;
  text-align: left;
}

.md-table-wrap th {
  background: var(--color-bg-page);
  font-weight: 600;
}

.markdown-message :deep(a) {
  color: var(--color-primary);
  text-decoration: underline;
}

.source-citation {
  border: none;
  background: rgba(37, 99, 235, 0.1);
  color: var(--color-primary);
  font-size: 12px;
  line-height: 1;
  padding: 2px 5px;
  border-radius: 4px;
  margin: 0 2px;
  vertical-align: 1px;
  cursor: pointer;
}

.source-citation:hover {
  background: rgba(37, 99, 235, 0.2);
}
</style>
