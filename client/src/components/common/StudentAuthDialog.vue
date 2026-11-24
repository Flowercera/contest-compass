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
          <el-form-item label="用户名" prop="username">
            <el-input v-model="loginForm.username" size="large" autocomplete="username">
              <template #prefix><el-icon><User /></el-icon></template>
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
          <el-form-item label="用户名" prop="username">
            <el-input v-model="registerForm.username" size="large" autocomplete="username">
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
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
          <el-divider content-position="left">选填资料</el-divider>
          <el-form-item label="学校">
            <el-input v-model="registerForm.school" size="large" maxlength="100" />
          </el-form-item>
          <el-form-item label="专业">
            <el-input v-model="registerForm.major" size="large" maxlength="100" />
          </el-form-item>
          <el-form-item label="年级">
            <el-input v-model="registerForm.grade" size="large" maxlength="20" />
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
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { ChatDotRound, User, Lock, Postcard } from '@element-plus/icons-vue'
import { useStudentAuth } from '@/store/studentAuth'

const props = defineProps({
  modelValue: { type: Boolean, default: false }
})

const emit = defineEmits(['update:modelValue', 'success'])

const auth = useStudentAuth()

const mode = ref('login')
const submitting = ref(false)
const loginFormRef = ref()
const registerFormRef = ref()

const loginForm = reactive({ username: '', password: '' })
const registerForm = reactive({
  username: '',
  nickname: '',
  password: '',
  confirmPassword: '',
  school: '',
  major: '',
  grade: ''
})

const isRegister = computed(() => mode.value === 'register')

const loginRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const registerRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    {
      pattern: /^[A-Za-z0-9_]{3,20}$/,
      message: '用户名需为 3-20 位字母、数字或下划线',
      trigger: 'blur'
    }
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
  ]
}

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

async function submitLogin() {
  if (submitting.value) return
  const valid = await loginFormRef.value?.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    await auth.login({ username: loginForm.username.trim(), password: loginForm.password })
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
      username: registerForm.username.trim(),
      nickname: registerForm.nickname.trim(),
      password: registerForm.password,
      school: registerForm.school.trim(),
      major: registerForm.major.trim(),
      grade: registerForm.grade.trim()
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
</style>
