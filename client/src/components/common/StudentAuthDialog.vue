<template>
  <el-dialog
    v-model="visible"
    width="440px"
    align-center
    :show-close="true"
    class="student-auth-dialog"
  >
    <div class="auth-header">
      <el-icon :size="38" color="#2563eb"><ChatDotRound /></el-icon>
      <h2>{{ isRegister ? '注册学生账号' : '欢迎回来' }}</h2>
      <p>{{ isRegister ? '注册后可收藏赛事、接收截止提醒' : '登录后可使用收藏、站内信与 AI 助手' }}</p>
    </div>

    <el-tabs v-model="mode" stretch>
      <el-tab-pane label="登录" name="login">
        <el-form
          ref="loginFormRef"
          :model="loginForm"
          :rules="loginRules"
          label-position="top"
          @submit.prevent="submitLogin"
        >
          <el-form-item label="邮箱" prop="email">
            <el-input v-model="loginForm.email" size="large" autocomplete="username">
              <template #prefix><el-icon><Message /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="loginForm.password"
              type="password"
              show-password
              size="large"
              autocomplete="current-password"
            >
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-button
            type="primary"
            size="large"
            class="submit-btn"
            :loading="submitting"
            native-type="submit"
          >
            登录
          </el-button>
        </el-form>
      </el-tab-pane>

      <el-tab-pane label="注册" name="register">
        <el-form
          ref="registerFormRef"
          :model="registerForm"
          :rules="registerRules"
          label-position="top"
          @submit.prevent="submitRegister"
        >
          <el-form-item label="邮箱" prop="email">
            <el-input v-model="registerForm.email" size="large" autocomplete="email">
              <template #prefix><el-icon><Message /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item label="验证码" prop="code">
            <div class="code-row">
              <el-input v-model="registerForm.code" size="large" maxlength="6" inputmode="numeric" />
              <el-button
                size="large"
                :disabled="codeCountdown > 0"
                :loading="sendingCode"
                @click="sendCode"
              >
                {{ codeCountdown > 0 ? `${codeCountdown}s 后重发` : '获取验证码' }}
              </el-button>
            </div>
            <div class="code-tip">演示环境验证码：{{ DEMO_CODE }}</div>
          </el-form-item>
          <el-form-item label="昵称" prop="nickname">
            <el-input v-model="registerForm.nickname" size="large" maxlength="20">
              <template #prefix><el-icon><Postcard /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="registerForm.password"
              type="password"
              show-password
              size="large"
              autocomplete="new-password"
            >
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input
              v-model="registerForm.confirmPassword"
              type="password"
              show-password
              size="large"
              autocomplete="new-password"
            >
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item label="专业" prop="major">
            <el-input v-model="registerForm.major" size="large" maxlength="100" />
          </el-form-item>
          <el-form-item label="年级" prop="grade">
            <el-select v-model="registerForm.grade" size="large" placeholder="请选择年级" style="width: 100%">
              <el-option v-for="g in GRADE_OPTIONS" :key="g" :label="g" :value="g" />
            </el-select>
          </el-form-item>
          <el-form-item label="身份" prop="education">
            <el-select v-model="registerForm.education" size="large" placeholder="请选择身份" style="width: 100%">
              <el-option v-for="e in EDUCATION_OPTIONS" :key="e" :label="e" :value="e" />
            </el-select>
          </el-form-item>
          <el-button
            type="primary"
            size="large"
            class="submit-btn"
            :loading="submitting"
            native-type="submit"
          >
            注册并登录
          </el-button>
        </el-form>
      </el-tab-pane>
    </el-tabs>
  </el-dialog>
</template>

<script setup>
import { computed, onBeforeUnmount, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { ChatDotRound, Lock, Postcard, Message } from '@element-plus/icons-vue'
import { useStudentAuth } from '@/store/studentAuth'
import { sendEmailCode } from '@/api/student'
import { GRADE_OPTIONS, EDUCATION_OPTIONS } from '@/utils/student'

const props = defineProps({
  modelValue: { type: Boolean, default: false }
})

const emit = defineEmits(['update:modelValue', 'success'])

const auth = useStudentAuth()

// 常驻提示用此常量；后端固定码可由 student.register.fixed-code 覆盖，改动后端配置时需同步
const DEMO_CODE = '123456'
const COUNTDOWN_SECONDS = 60

const mode = ref('login')
const submitting = ref(false)
const loginFormRef = ref()
const registerFormRef = ref()

const loginForm = reactive({ email: '', password: '' })
const registerForm = reactive({
  email: '',
  code: '',
  nickname: '',
  password: '',
  confirmPassword: '',
  major: '',
  grade: '',
  education: ''
})

const loginRules = {
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
  ],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const registerRules = {
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
  ],
  code: [
    { required: true, message: '请输入验证码', trigger: 'blur' },
    { len: 6, message: '验证码为 6 位', trigger: 'blur' }
  ],
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度需为 6-32 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== registerForm.password) {
          callback(new Error('两次输入的密码不一致'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ],
  major: [{ required: true, message: '请输入专业', trigger: 'blur' }],
  grade: [{ required: true, message: '请选择年级', trigger: 'change' }],
  education: [{ required: true, message: '请选择身份', trigger: 'change' }]
}

const isRegister = computed(() => mode.value === 'register')

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

const sendingCode = ref(false)
const codeCountdown = ref(0)
let codeTimer = null
let disposed = false

async function sendCode() {
  if (codeCountdown.value > 0 || sendingCode.value) return
  const valid = await registerFormRef.value
    ?.validateField('email')
    .then(() => true)
    .catch(() => false)
  if (!valid) return
  sendingCode.value = true
  try {
    const res = await sendEmailCode(registerForm.email.trim())
    if (disposed) return
    ElMessage.success(`演示环境验证码：${res.data.mockCode}`)
    codeCountdown.value = COUNTDOWN_SECONDS
    codeTimer = setInterval(() => {
      codeCountdown.value -= 1
      if (codeCountdown.value <= 0) {
        clearInterval(codeTimer)
        codeTimer = null
      }
    }, 1000)
  } catch {
    // 错误提示已由拦截器统一处理
  } finally {
    sendingCode.value = false
  }
}

onBeforeUnmount(() => {
  disposed = true
  if (codeTimer) clearInterval(codeTimer)
})

async function submitLogin() {
  if (submitting.value) return
  const valid = await loginFormRef.value?.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    await auth.login({ email: loginForm.email.trim(), password: loginForm.password })
    ElMessage.success('登录成功')
    visible.value = false
    emit('success')
  } catch {
    // 错误提示已由拦截器统一处理
  } finally {
    submitting.value = false
  }
}

async function submitRegister() {
  if (submitting.value) return
  const valid = await registerFormRef.value?.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    await auth.register({
      email: registerForm.email.trim(),
      code: registerForm.code.trim(),
      nickname: registerForm.nickname.trim(),
      password: registerForm.password,
      major: registerForm.major.trim(),
      grade: registerForm.grade,
      education: registerForm.education
    })
    ElMessage.success('注册成功')
    visible.value = false
    emit('success')
  } catch {
    // 错误提示已由拦截器统一处理
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.auth-header {
  text-align: center;
  margin-bottom: 10px;
}

.auth-header h2 {
  margin: 10px 0 4px;
  font-size: 19px;
  color: var(--color-text-main);
}

.auth-header p {
  margin: 0;
  color: var(--color-text-secondary);
  font-size: 13px;
}

.submit-btn {
  width: 100%;
  margin-top: 4px;
}

.code-row {
  display: flex;
  gap: 8px;
  width: 100%;
}

.code-row .el-input {
  flex: 1;
}

.code-tip {
  margin-top: 6px;
  font-size: 12px;
  color: var(--color-text-secondary);
}
</style>
