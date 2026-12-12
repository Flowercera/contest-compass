<template>
  <div class="changelog-form-page">
    <el-card v-loading="pageLoading" class="form-card">
      <template #header>
        <span class="form-title">{{ isEdit ? '编辑更新日志' : '新建更新日志' }}</span>
      </template>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="标题" prop="title">
          <el-input
            v-model="form.title"
            placeholder="如：个人资料与 AI 升级"
            maxlength="200"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="发布日期" prop="releaseDate">
          <el-date-picker
            v-model="form.releaseDate"
            type="date"
            placeholder="选择发布日期"
            value-format="YYYY-MM-DD"
            class="date-picker"
          />
        </el-form-item>
        <el-form-item label="更新内容" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="8"
            placeholder="每行一条要点，例如：新增「我的资料」：可在「我的」页编辑个人资料"
            maxlength="2000"
            show-word-limit
          />
        </el-form-item>
        <el-form-item>
          <div class="form-actions">
            <el-button type="primary" :loading="saving" @click="onSave">保存草稿</el-button>
            <el-button link @click="onCancel">取消</el-button>
          </div>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getAdminChangelogDetail, createChangelog, updateChangelog } from '@/api/changelog'

const route = useRoute()
const router = useRouter()

const formRef = ref()
const saving = ref(false)
const pageLoading = ref(false)

const isEdit = computed(() => !!route.params.id)

const form = reactive({
  title: '',
  releaseDate: '',
  content: ''
})

const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  releaseDate: [{ required: true, message: '请选择发布日期', trigger: 'change' }],
  content: [{ required: true, message: '请输入更新内容', trigger: 'blur' }]
}

function buildPayload() {
  return {
    title: form.title,
    releaseDate: form.releaseDate,
    content: form.content
  }
}

async function onSave() {
  await formRef.value.validate()
  saving.value = true
  try {
    if (isEdit.value) {
      await updateChangelog(route.params.id, buildPayload())
    } else {
      await createChangelog(buildPayload())
    }
    ElMessage.success('草稿已保存')
    router.push('/admin/changelogs')
  } catch {
    // 校验失败或请求失败，提示已由表单/拦截器处理
  } finally {
    saving.value = false
  }
}

function onCancel() {
  router.push('/admin/changelogs')
}

async function fetchDetail() {
  pageLoading.value = true
  try {
    const res = await getAdminChangelogDetail(route.params.id)
    const data = res.data || {}
    form.title = data.title || ''
    form.releaseDate = data.releaseDate || ''
    form.content = data.content || ''
  } catch {
    // 错误提示已由拦截器统一处理
  } finally {
    pageLoading.value = false
  }
}

onMounted(() => {
  if (isEdit.value) fetchDetail()
})
</script>

<style scoped>
.form-card {
  max-width: 760px;
  margin: 0 auto;
}

.form-title {
  font-size: 16px;
  font-weight: 600;
}

.date-picker {
  width: 220px;
}

.form-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

@media (max-width: 575px) {
  .date-picker {
    width: 100%;
  }

  .changelog-form-page :deep(.el-form-item__label) {
    width: 80px !important;
  }
}
</style>
