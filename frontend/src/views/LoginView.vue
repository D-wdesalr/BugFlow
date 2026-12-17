<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { useScopeStore } from '@/stores/scope'
import { DEMO_ACCOUNTS, DEMO_PASSWORD } from '@/utils/constants'

const LOGIN_KEY = 'bugflow.login'

const auth = useAuthStore()
const scope = useScopeStore()
const route = useRoute()
const router = useRouter()

const form = reactive({ username: 'linjh', password: DEMO_PASSWORD })
const demoKey = ref('tester')
const remember = ref(true)
const error = ref('')
const loading = ref(false)

onMounted(() => {
  try {
    const saved = JSON.parse(localStorage.getItem(LOGIN_KEY) || 'null')
    if (saved?.username) {
      form.username = saved.username
      form.password = saved.password || ''
      demoKey.value = saved.demoKey || ''
      remember.value = true
    }
  } catch {
    /* ignore */
  }
})

function applyDemo(key) {
  const account = DEMO_ACCOUNTS.find((item) => item.key === key)
  if (!account) return
  form.username = account.username
  form.password = DEMO_PASSWORD
  error.value = ''
}

async function submit() {
  error.value = ''
  if (!form.username.trim()) {
    error.value = '请输入用户名'
    return
  }
  if (!form.password) {
    error.value = '请输入密码'
    return
  }

  loading.value = true
  try {
    await auth.login({ username: form.username.trim(), password: form.password })

    if (remember.value) {
      localStorage.setItem(
        LOGIN_KEY,
        JSON.stringify({ username: form.username.trim(), password: form.password, demoKey: demoKey.value }),
      )
    } else {
      localStorage.removeItem(LOGIN_KEY)
    }

    scope.reset()
    await scope.ensureReady()

    ElMessage.success(`欢迎回来，${auth.user?.name || form.username}`)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/issues'
    router.replace(redirect)
  } catch (err) {
    error.value = err.message || '登录失败，请稍后重试'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <section class="login-wrap">
    <div class="login-card">
      <div class="login-strip"></div>
      <div class="login-body">
        <div class="brand">
          <div class="logo-mark">
            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#cfe0ff" stroke-width="1.6" stroke-linecap="round">
              <rect x="2.5" y="7" width="19" height="12" rx="3" stroke="#7f9cf5" />
              <path d="M7 11.5h6M7 15h9" />
              <path d="M6 7 4.4 4.8M18 7l1.6-2.2M6 19l-1.6 2.2M18 19l1.6 2.2" stroke="#5f7fbf" />
            </svg>
          </div>
          <div>
            <div class="brand-title">BugFlow 工单管理</div>
            <div class="brand-sub">缺陷跟踪 · 版本协作 · 算法辅助分类</div>
          </div>
        </div>

        <div class="lifecycle" aria-label="工单生命周期">
          <span class="lc-step"><i class="lc-dot"></i>新建</span><i class="lc-line"></i>
          <span class="lc-step"><i class="lc-dot"></i>处理中</span><i class="lc-line"></i>
          <span class="lc-step"><i class="lc-dot"></i>复测</span><i class="lc-line"></i>
          <span class="lc-step"><i class="lc-dot"></i>已关闭</span>
        </div>

        <form class="login-form" novalidate @submit.prevent="submit">
          <div class="field">
            <label for="lg-user">用户名<span style="color: var(--danger); margin-left: 2px">*</span></label>
            <el-input
              id="lg-user"
              v-model="form.username"
              size="large"
              autocomplete="username"
              placeholder="请输入用户名"
              @keyup.enter="submit"
            />
          </div>
          <div class="field">
            <label for="lg-pass">密码<span style="color: var(--danger); margin-left: 2px">*</span></label>
            <el-input
              id="lg-pass"
              v-model="form.password"
              size="large"
              type="password"
              show-password
              autocomplete="current-password"
              placeholder="请输入密码"
              @keyup.enter="submit"
            />
          </div>

          <div class="login-actions">
            <label class="check">
              <input v-model="remember" type="checkbox" style="width: 15px; height: 15px; accent-color: var(--primary)" />
              记住密码
            </label>
            <span class="demo-role">
              演示身份
              <el-select v-model="demoKey" placeholder="选择身份" @change="applyDemo">
                <el-option
                  v-for="item in DEMO_ACCOUNTS"
                  :key="item.key"
                  :value="item.key"
                  :label="item.label"
                />
              </el-select>
            </span>
          </div>

          <p class="form-error" role="alert">{{ error }}</p>

          <button type="submit" class="btn btn-primary btn-login" :disabled="loading">
            {{ loading ? '登录中…' : '登录系统' }}
          </button>
          <p class="login-hint">
            演示账号密码统一为 bugflow2026。登录后由 JWT 与团队成员角色决定可见菜单与操作权限，
            离开团队即失去对应权限，无需退出重登。
          </p>
        </form>
      </div>
      <div class="login-foot">
        <span>© 2026 BugFlow · 内部缺陷跟踪系统</span>
        <span>v1.0</span>
      </div>
    </div>
  </section>
</template>
