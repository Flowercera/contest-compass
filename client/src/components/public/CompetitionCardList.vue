<template>
  <div v-loading="loading">
    <div v-if="competitions.length" class="card-grid">
      <CompetitionCard
        v-for="item in competitions"
        :key="item.id"
        :competition="item"
      />
    </div>
    <el-empty v-else-if="!loading" description="暂无赛事信息" />
  </div>
</template>

<script setup>
import CompetitionCard from './CompetitionCard.vue'

defineProps({
  competitions: {
    type: Array,
    default: () => []
  },
  loading: {
    type: Boolean,
    default: false
  }
})
</script>

<style scoped>
.card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 16px;
}
</style>
