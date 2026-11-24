<template>
  <div class="home-page">
    <AppHeader />

    <main class="page-container">
      <section class="search-section">
        <SearchBar v-model="keyword" @search="onFilterChange" />
      </section>

      <section class="filter-section">
        <FilterBar
          v-model:level="level"
          v-model:category="category"
          v-model:sortByDeadline="sortByDeadline"
          @change="onFilterChange"
        />
      </section>

      <section class="list-section">
        <CompetitionCardList :competitions="list" :loading="loading" />
      </section>

      <div v-if="total > 0" class="pagination-wrapper">
        <el-pagination
          background
          layout="prev, pager, next, total"
          :total="total"
          :page-size="pageSize"
          :current-page="page"
          @current-change="onPageChange"
        />
      </div>
    </main>

    <AppFooter />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppHeader from '@/components/common/AppHeader.vue'
import AppFooter from '@/components/common/AppFooter.vue'
import SearchBar from '@/components/public/SearchBar.vue'
import FilterBar from '@/components/public/FilterBar.vue'
import CompetitionCardList from '@/components/public/CompetitionCardList.vue'
import { getPublicCompetitions } from '@/api/competition'

const route = useRoute()
const router = useRouter()

const keyword = ref(route.query.keyword || '')
const level = ref(route.query.level ? Number(route.query.level) : '')
const category = ref(route.query.category ? Number(route.query.category) : '')
const sortByDeadline = ref(route.query.sortByDeadline || '')

const page = ref(1)
const pageSize = 12
const total = ref(0)
const list = ref([])
const loading = ref(false)

function buildParams() {
  const params = { page: page.value, pageSize }
  if (keyword.value) params.keyword = keyword.value
  if (level.value) params.level = level.value
  if (category.value) params.category = category.value
  if (sortByDeadline.value) params.sortByDeadline = sortByDeadline.value
  return params
}

function syncQuery() {
  const query = {}
  if (keyword.value) query.keyword = keyword.value
  if (level.value) query.level = String(level.value)
  if (category.value) query.category = String(category.value)
  if (sortByDeadline.value) query.sortByDeadline = sortByDeadline.value
  router.replace({ query })
}

async function fetchList() {
  loading.value = true
  try {
    const res = await getPublicCompetitions(buildParams())
    list.value = res.data.rows || []
    total.value = res.data.total || 0
  } catch {
    // 错误提示已由拦截器统一处理
  } finally {
    loading.value = false
  }
}

function onFilterChange() {
  page.value = 1
  syncQuery()
  fetchList()
}

function onPageChange(p) {
  page.value = p
  fetchList()
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

onMounted(fetchList)
</script>

<style scoped>
.home-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.page-container {
  flex: 1;
  width: 100%;
}

.search-section {
  display: flex;
  justify-content: center;
  margin-bottom: 16px;
}

.filter-section {
  margin-bottom: 20px;
}

.list-section {
  min-height: 300px;
}

.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 28px;
}
</style>
