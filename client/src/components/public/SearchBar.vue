<template>
  <el-input
    v-model="keyword"
    class="search-bar"
    placeholder="搜索赛事名称 / 主办单位"
    clearable
    :prefix-icon="Search"
    @input="onInput"
    @clear="onInput"
  />
</template>

<script setup>
import { ref, watch } from 'vue'
import { Search } from '@element-plus/icons-vue'

const props = defineProps({
  modelValue: {
    type: String,
    default: ''
  }
})

const emit = defineEmits(['update:modelValue', 'search'])

const keyword = ref(props.modelValue)
let timer = null

watch(() => props.modelValue, (val) => {
  keyword.value = val
})

function onInput() {
  emit('update:modelValue', keyword.value)
  clearTimeout(timer)
  timer = setTimeout(() => {
    emit('search', keyword.value)
  }, 300)
}
</script>

<style scoped>
.search-bar {
  max-width: 480px;
  width: 100%;
}

@media (max-width: 767px) {
  .search-bar {
    max-width: 100%;
  }
}
</style>
