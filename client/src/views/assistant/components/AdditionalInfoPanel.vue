<template>
  <div v-if="sourceRefs.length || competitionGroups.length" class="additional-panel">
    <div v-if="sourceRefs.length" class="source-block">
      <strong class="block-title">引用来源</strong>
      <div class="source-list">
        <button
          v-for="item in sourceRefs"
          :key="item.source.source_id"
          type="button"
          class="source-item"
          @click="emit('open-source', item.source)"
        >
          <span class="source-index">[{{ item.number }}]</span>
          <el-icon><Document /></el-icon>
          <span class="source-label">{{ sourceLabel(item.source) }}</span>
        </button>
      </div>
    </div>

    <div v-for="(group, groupIndex) in competitionGroups" :key="groupIndex" class="competition-block">
      <strong class="block-title">{{ group.title }}</strong>
      <div class="competition-grid">
        <article
          v-for="(competition, index) in group.competitions"
          :key="competition.id ?? index"
          class="competition-info-card"
          :class="{ 'is-clickable': detailIdOf(competition) }"
          @click="openDetail(competition)"
        >
          <div class="card-top">
            <h4 class="text-ellipsis">{{ competitionTitle(competition) }}</h4>
            <div class="card-tags">
              <el-tag
                v-if="levelLabel(competition)"
                size="small"
                effect="light"
                :type="levelColorOf(competition)"
              >
                {{ levelLabel(competition) }}
              </el-tag>
              <el-tag v-if="categoryLabel(competition)" size="small" effect="plain" type="info">
                {{ categoryLabel(competition) }}
              </el-tag>
            </div>
          </div>
          <p v-if="competition.organizer" class="organizer text-ellipsis">
            <el-icon><OfficeBuilding /></el-icon>
            {{ competition.organizer }}
          </p>
          <p v-if="reasonOf(competition)" class="reason text-ellipsis-2">{{ reasonOf(competition) }}</p>
          <div class="card-footer">
            <span v-if="competition.deadline" class="deadline" :class="deadlineClassOf(competition)">
              <el-icon><Clock /></el-icon>
              {{ deadlineText(competition) }}
            </span>
            <span v-if="registrationLabel(competition)" class="registration">
              {{ registrationLabel(competition) }}
            </span>
          </div>
        </article>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { Clock, Document, OfficeBuilding } from '@element-plus/icons-vue'
import { levelMap, levelColors, categoryMap, isUrgent, isExpired } from '@/utils/contest'

const props = defineProps({
  info: { type: Array, default: () => [] },
  sourceRefs: { type: Array, default: () => [] }
})

const emit = defineEmits(['open-source'])

const router = useRouter()

const competitionGroups = computed(() =>
  props.info.filter((item) => item.type === 'competitions')
)

function textOf(value) {
  if (value === null || value === undefined) return ''
  return typeof value === 'string' ? value : String(value)
}

function competitionTitle(competition) {
  return textOf(competition.title ?? competition.name ?? competition.competition_name ?? '赛事')
}

function reasonOf(competition) {
  return textOf(
    competition.reason ??
      competition.recommendation_reason ??
      competition.description ??
      ''
  )
}

function levelLabel(competition) {
  const value = competition.level
  if (value === null || value === undefined || value === '') return ''
  return levelMap[value] ?? textOf(value)
}

function levelColorOf(competition) {
  return levelColors[competition.level] ?? 'info'
}

function categoryLabel(competition) {
  const value = competition.category
  if (value === null || value === undefined || value === '') return ''
  return categoryMap[value] ?? textOf(value)
}

function registrationLabel(competition) {
  return textOf(
    competition.registration_method ??
      competition.registration ??
      competition.signup_method ??
      ''
  )
}

function deadlineText(competition) {
  const deadline = textOf(competition.deadline)
  if (!deadline) return ''
  return isExpired(deadline) ? `已截止 · ${deadline}` : `截止 ${deadline}`
}

function deadlineClassOf(competition) {
  const deadline = competition.deadline
  if (!deadline) return ''
  if (isExpired(deadline)) return 'expired'
  if (isUrgent(deadline)) return 'urgent'
  return ''
}

function detailIdOf(competition) {
  const id = competition.id ?? competition.competition_id
  return /^\d+$/.test(textOf(id)) ? textOf(id) : null
}

function openDetail(competition) {
  const id = detailIdOf(competition)
  if (id) router.push(`/detail/${id}`)
}

function sourceLabel(source) {
  const name = source.clause_name || source.document_name || source.source_id
  return source.clause_no ? `${name}（${source.clause_no}）` : name
}
</script>

<style scoped>
.additional-panel {
  margin-top: 14px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.block-title {
  display: block;
  font-size: 13px;
  color: var(--color-text-regular);
  margin-bottom: 8px;
}

.source-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.source-item {
  display: flex;
  align-items: center;
  gap: 6px;
  width: 100%;
  padding: 8px 10px;
  border: 1px solid var(--color-border);
  border-radius: 6px;
  background: var(--color-bg-card);
  color: var(--color-text-regular);
  font-size: 13px;
  text-align: left;
  cursor: pointer;
  transition: border-color 0.2s, color 0.2s;
}

.source-item:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.source-index {
  color: var(--color-primary);
  font-weight: 600;
}

.source-label {
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.competition-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 12px;
}

.competition-info-card {
  background: var(--color-bg-card);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-card);
  padding: 12px 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  box-shadow: var(--shadow-card);
}

.competition-info-card.is-clickable {
  cursor: pointer;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.competition-info-card.is-clickable:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-card-hover);
}

.card-top {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.card-top h4 {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-main);
}

.card-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.organizer {
  margin: 0;
  font-size: 13px;
  color: var(--color-text-regular);
  display: flex;
  align-items: center;
  gap: 4px;
}

.reason {
  margin: 0;
  font-size: 13px;
  color: var(--color-text-secondary);
}

.card-footer {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  border-top: 1px dashed var(--color-border);
  padding-top: 8px;
  font-size: 13px;
}

.deadline {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: var(--color-text-regular);
}

.deadline.urgent {
  color: var(--color-urgent);
  font-weight: 600;
}

.deadline.expired {
  color: var(--color-expired);
}

.registration {
  color: var(--color-text-secondary);
}
</style>
