<template>
  <div class="competition-form-page">
    <el-card v-loading="pageLoading" class="form-card">
      <template #header>
        <span class="form-title">{{ isEdit ? '编辑赛事' : '新建赛事' }}</span>
      </template>
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="90px"
        class="competition-form"
      >
        <el-divider content-position="left">基本信息</el-divider>
        <el-form-item label="赛事名称" prop="title">
          <el-input v-model="form.title" placeholder="请输入赛事名称" maxlength="200" show-word-limit />
        </el-form-item>
        <el-form-item label="主办单位" prop="organizer">
          <el-input v-model="form.organizer" placeholder="请输入主办单位" maxlength="200" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :xs="24" :sm="8">
            <el-form-item label="主办类型" prop="organizerType">
              <el-select v-model="form.organizerType" placeholder="请选择" clearable class="full-width">
                <el-option
                  v-for="(label, value) in organizerTypeMap"
                  :key="value"
                  :label="label"
                  :value="Number(value)"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="8">
            <el-form-item label="赛事级别" prop="level">
              <el-select v-model="form.level" placeholder="请选择" class="full-width">
                <el-option v-for="(label, value) in levelMap" :key="value" :label="label" :value="Number(value)" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="8">
            <el-form-item label="赛事类别" prop="category">
              <el-select v-model="form.category" placeholder="请选择" class="full-width">
                <el-option v-for="(label, value) in categoryMap" :key="value" :label="label" :value="Number(value)" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="学科领域" prop="subjects">
          <el-select v-model="form.subjects" multiple placeholder="可多选" class="full-width">
            <el-option v-for="subject in subjectOptions" :key="subject" :label="subject" :value="subject" />
          </el-select>
        </el-form-item>
        <el-form-item label="标签" prop="tags">
          <el-select
            v-model="form.tags"
            multiple
            filterable
            allow-create
            default-first-option
            placeholder="输入后回车添加标签"
            class="full-width"
          />
        </el-form-item>

        <el-divider content-position="left">时间信息</el-divider>
        <el-row :gutter="16">
          <el-col :xs="24" :sm="12">
            <el-form-item label="报名开始" prop="signupStart">
              <el-date-picker
                v-model="form.signupStart"
                type="date"
                placeholder="未公布可留空"
                value-format="YYYY-MM-DD"
                class="full-width"
              />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="报名截止" prop="deadline">
              <el-date-picker
                v-model="form.deadline"
                type="date"
                placeholder="未公布可留空"
                value-format="YYYY-MM-DD"
                class="full-width"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :xs="24" :sm="12">
            <el-form-item label="比赛开始" prop="contestStart">
              <el-date-picker
                v-model="form.contestStart"
                type="date"
                placeholder="未公布可留空"
                value-format="YYYY-MM-DD"
                class="full-width"
              />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="比赛结束" prop="contestEnd">
              <el-date-picker
                v-model="form.contestEnd"
                type="date"
                placeholder="未公布可留空"
                value-format="YYYY-MM-DD"
                class="full-width"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">参赛信息</el-divider>
        <el-form-item label="面向对象" prop="audience">
          <el-input v-model="form.audience" placeholder="如：全国高校在校生" maxlength="200" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :xs="24" :sm="12">
            <el-form-item label="年级限制" prop="gradeLimit">
              <el-input v-model="form.gradeLimit" placeholder="如：大二及以上" maxlength="200" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="专业限制" prop="majorLimit">
              <el-input v-model="form.majorLimit" placeholder="如：不限专业" maxlength="200" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :xs="24" :sm="12">
            <el-form-item label="组队要求" prop="teamSize">
              <el-input v-model="form.teamSize" placeholder="如：每队3人 / 个人" maxlength="50" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="报名费" prop="fee">
              <el-input v-model="form.fee" placeholder="如：免费 / 300元/人" maxlength="100" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="赛事介绍" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="4"
            placeholder="请输入赛事介绍（选填）"
            maxlength="2000"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="参赛要求" prop="requirements">
          <el-input
            v-model="form.requirements"
            type="textarea"
            :rows="4"
            placeholder="请输入参赛要求（选填），用换行分隔条目"
            maxlength="2000"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="报名方式" prop="signupMethod">
          <el-input v-model="form.signupMethod" placeholder="请输入报名方式（选填）" maxlength="500" />
        </el-form-item>

        <el-divider content-position="left">AI 知识库</el-divider>
        <el-form-item label="知识库文件" prop="knowledgeFile">
          <el-input
            v-model="form.knowledgeFile"
            placeholder="如 cumcm-rules.md（agent-service/docs/knowledge 下的文件名，留空表示暂无详细资料）"
            maxlength="200"
          />
        </el-form-item>

        <el-divider content-position="left">链接信息</el-divider>
        <el-form-item label="赛事官网" prop="officialUrl">
          <el-input v-model="form.officialUrl" placeholder="https://" maxlength="500" />
        </el-form-item>
        <el-form-item label="报名入口" prop="signupUrl">
          <el-input v-model="form.signupUrl" placeholder="https://（为空时前端回退到赛事官网）" maxlength="500" />
        </el-form-item>
        <el-form-item label="数据来源" prop="sourceUrl">
          <el-input v-model="form.sourceUrl" placeholder="采集溯源页（选填）" maxlength="500" />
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
import {
  getAdminCompetitionDetail,
  createCompetition,
  updateCompetition
} from '@/api/competition'
import { levelMap, categoryMap, organizerTypeMap, subjectOptions } from '@/utils/contest'

const route = useRoute()
const router = useRouter()

const formRef = ref()
const saving = ref(false)
const pageLoading = ref(false)

const isEdit = computed(() => !!route.params.id)

const form = reactive({
  title: '',
  organizer: '',
  organizerType: null,
  level: null,
  category: null,
  subjects: [],
  tags: [],
  audience: '',
  gradeLimit: '',
  majorLimit: '',
  teamSize: '',
  fee: '',
  description: '',
  requirements: '',
  signupMethod: '',
  signupStart: '',
  deadline: '',
  contestStart: '',
  contestEnd: '',
  sourceUrl: '',
  officialUrl: '',
  signupUrl: '',
  knowledgeFile: ''
})

function urlValidator(label) {
  return (rule, value, callback) => {
    if (!value || /^https?:\/\//i.test(value.trim())) {
      callback()
      return
    }
    callback(new Error(`${label}仅支持 http:// 或 https:// 链接`))
  }
}

function knowledgeFileValidator(rule, value, callback) {
  const trimmed = (value || '').trim()
  if (!trimmed) {
    callback()
    return
  }
  if (!/^[^/\\]+\.md$/i.test(trimmed)) {
    callback(new Error('请填写 .md 文件名，不要包含路径'))
    return
  }
  callback()
}

const rules = {
  title: [{ required: true, message: '请输入赛事名称', trigger: 'blur' }],
  organizer: [{ required: true, message: '请输入主办单位', trigger: 'blur' }],
  level: [{ required: true, message: '请选择赛事级别', trigger: 'change' }],
  category: [{ required: true, message: '请选择赛事类别', trigger: 'change' }],
  officialUrl: [{ validator: urlValidator('赛事官网'), trigger: 'blur' }],
  signupUrl: [{ validator: urlValidator('报名入口'), trigger: 'blur' }],
  sourceUrl: [{ validator: urlValidator('数据来源'), trigger: 'blur' }],
  knowledgeFile: [{ validator: knowledgeFileValidator, trigger: 'blur' }]
}

function dateOrNull(value) {
  return value ? value : null
}

function buildPayload() {
  return {
    title: form.title,
    organizer: form.organizer,
    organizerType: form.organizerType,
    level: form.level,
    category: form.category,
    subjects: form.subjects,
    tags: form.tags,
    audience: form.audience,
    gradeLimit: form.gradeLimit,
    majorLimit: form.majorLimit,
    teamSize: form.teamSize,
    fee: form.fee,
    description: form.description,
    requirements: form.requirements,
    signupMethod: form.signupMethod,
    signupStart: dateOrNull(form.signupStart),
    deadline: dateOrNull(form.deadline),
    contestStart: dateOrNull(form.contestStart),
    contestEnd: dateOrNull(form.contestEnd),
    sourceUrl: form.sourceUrl,
    officialUrl: form.officialUrl,
    signupUrl: form.signupUrl,
    knowledgeFile: form.knowledgeFile
  }
}

async function onSave() {
  await formRef.value.validate()
  saving.value = true
  try {
    if (isEdit.value) {
      await updateCompetition(route.params.id, buildPayload())
    } else {
      await createCompetition(buildPayload())
    }
    ElMessage.success('草稿已保存')
    router.push('/admin/competitions')
  } catch {
    // 校验失败或请求失败，提示已由表单/拦截器处理
  } finally {
    saving.value = false
  }
}

function onCancel() {
  router.push('/admin/competitions')
}

async function fetchDetail() {
  pageLoading.value = true
  try {
    const res = await getAdminCompetitionDetail(route.params.id)
    const data = res.data || {}
    form.title = data.title || ''
    form.organizer = data.organizer || ''
    form.organizerType = data.organizerType ?? null
    form.level = data.level ?? null
    form.category = data.category ?? null
    form.subjects = data.subjects || []
    form.tags = data.tags || []
    form.audience = data.audience || ''
    form.gradeLimit = data.gradeLimit || ''
    form.majorLimit = data.majorLimit || ''
    form.teamSize = data.teamSize || ''
    form.fee = data.fee || ''
    form.description = data.description || ''
    form.requirements = data.requirements || ''
    form.signupMethod = data.signupMethod || ''
    form.signupStart = data.signupStart || ''
    form.deadline = data.deadline || ''
    form.contestStart = data.contestStart || ''
    form.contestEnd = data.contestEnd || ''
    form.sourceUrl = data.sourceUrl || ''
    form.officialUrl = data.officialUrl || ''
    form.signupUrl = data.signupUrl || ''
    form.knowledgeFile = data.knowledgeFile || ''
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
  max-width: 860px;
  margin: 0 auto;
}

.form-title {
  font-size: 16px;
  font-weight: 600;
}

.full-width {
  width: 100%;
}

.form-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

@media (max-width: 575px) {
  .competition-form :deep(.el-form-item__label) {
    width: 80px !important;
  }
}
</style>
