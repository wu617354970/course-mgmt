<template>
  <div class="login">
    <!-- 左：品牌区 -->
    <section class="brand-side">
      <div class="brand-top">
        <div class="logo">
          <el-icon :size="22"><School /></el-icon>
        </div>
        <div class="brand-name">课程管理</div>
      </div>

      <div class="pitch">
        <h1>排课、点名、课时对账<br />一套搞定</h1>
        <p class="sub">单校区培训机构的日常教务台 · 到课即结算，账目可追溯</p>
      </div>

      <ul class="points">
        <li v-for="p in points" :key="p.title">
          <div class="p-icon"><el-icon :size="16"><component :is="p.icon" /></el-icon></div>
          <div>
            <div class="p-title">{{ p.title }}</div>
            <div class="p-desc">{{ p.desc }}</div>
          </div>
        </li>
      </ul>

      <div class="brand-foot">v1.0 · 课程管理系统</div>
    </section>

    <!-- 右：登录表单 -->
    <section class="form-side">
      <div class="form-box">
        <h2>欢迎回来</h2>
        <p class="hint">请使用机构分配的账号登录</p>

        <el-form :model="form" label-position="top" @keyup.enter="onSubmit">
          <el-form-item label="用户名">
            <el-input
              v-model="form.username"
              size="large"
              :placeholder="isDev ? 'admin / chelizi / wty' : '请输入登录名'"
              :prefix-icon="User"
            />
          </el-form-item>
          <el-form-item label="密码">
            <el-input
              v-model="form.password"
              size="large"
              type="password"
              show-password
              placeholder="请输入密码"
              :prefix-icon="Lock"
            />
          </el-form-item>
          <el-button type="primary" size="large" class="submit" :loading="loading" @click="onSubmit">
            登录
          </el-button>
        </el-form>

        <div v-if="isDev" class="demo">
          <div class="demo-title">演示账号（仅开发环境显示）</div>
          <div class="demo-list">
            <button v-for="d in demos" :key="d.u" class="demo-item" type="button" @click="fill(d.u, d.p)">
              <span class="d-role">{{ d.role }}</span>
              <span class="d-acc">{{ d.u }} / {{ d.p }}</span>
            </button>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Checked, Lock, School, User, View, Wallet } from '@element-plus/icons-vue'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const router = useRouter()
const loading = ref(false)
const isDev = import.meta.env.DEV

// 仅开发环境预填，生产环境留空
const form = reactive({
  username: isDev ? 'admin' : '',
  password: isDev ? 'admin123' : ''
})

const points = [
  { title: '课时分账', desc: '一门课一个课时包，单价与余额各自独立', icon: Wallet },
  { title: '点名即结算', desc: '到课自动扣课时，改判与取消都有冲正流水', icon: Checked },
  { title: '家长看得懂', desc: '余额、考勤、请假、流水，一屏看完', icon: View }
]

// 与当前库中的真实账号保持一致，避免点选后登录失败
const demos = [
  { role: '管理员', u: 'admin', p: 'admin123' },
  { role: '车厘子', u: 'chelizi', p: '123456' },
  { role: '梁教练', u: 'liang', p: '123456' },
  { role: 'Jenny', u: 'jenny', p: '123456' },
  { role: '吴天宇', u: 'wty', p: '123456' }
]

function fill(u: string, p: string) {
  form.username = u
  form.password = p
}

async function onSubmit() {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入用户名与密码')
    return
  }
  loading.value = true
  try {
    const data: any = await auth.login(form.username, form.password)
    const home =
      data.role === 'ADMIN'
        ? '/admin/dashboard'
        : data.role === 'TEACHER'
          ? '/teacher/dashboard'
          : '/student/dashboard'
    router.push(home)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login {
  display: grid;
  grid-template-columns: 1.05fr 1fr;
  min-height: 100vh;
  background: var(--bg-page);
}

/* ---------- 左侧品牌 ---------- */
.brand-side {
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 48px 56px;
  color: #fff;
  background:
    radial-gradient(900px 520px at 12% 8%, rgba(47, 111, 237, 0.55), transparent 60%),
    radial-gradient(700px 480px at 92% 92%, rgba(15, 118, 110, 0.42), transparent 62%),
    linear-gradient(160deg, #16233a 0%, #1b2a45 55%, #14243c 100%);
  overflow: hidden;
}
.brand-side::after {
  content: '';
  position: absolute;
  inset: 0;
  background-image: linear-gradient(rgba(255, 255, 255, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.045) 1px, transparent 1px);
  background-size: 44px 44px;
  mask-image: radial-gradient(circle at 30% 20%, #000 40%, transparent 78%);
  pointer-events: none;
}
.brand-top {
  display: flex;
  align-items: center;
  gap: 12px;
  position: relative;
  z-index: 1;
}
.logo {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background: linear-gradient(135deg, var(--brand-400), var(--brand-600));
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 10px 24px rgba(47, 111, 237, 0.45);
}
.brand-name {
  font-size: var(--fs-lg);
  font-weight: var(--fw-semibold);
  letter-spacing: 0.04em;
}
.pitch {
  margin-top: auto;
  position: relative;
  z-index: 1;
}
.pitch h1 {
  margin: 0;
  font-size: 38px;
  line-height: 1.28;
  font-weight: var(--fw-bold);
  letter-spacing: -0.01em;
}
.pitch .sub {
  margin: 16px 0 0;
  font-size: var(--fs-md);
  color: rgba(255, 255, 255, 0.72);
  line-height: 1.7;
  max-width: 460px;
}
.points {
  list-style: none;
  padding: 0;
  margin: 34px 0 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
  position: relative;
  z-index: 1;
}
.points li {
  display: flex;
  gap: 12px;
  align-items: flex-start;
}
.p-icon {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  background: rgba(255, 255, 255, 0.1);
  color: #cfe0ff;
  display: flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 auto;
  backdrop-filter: blur(4px);
}
.p-title {
  font-size: var(--fs-base);
  font-weight: var(--fw-medium);
}
.p-desc {
  font-size: var(--fs-sm);
  color: rgba(255, 255, 255, 0.6);
  margin-top: 2px;
}
.brand-foot {
  margin-top: auto;
  padding-top: 32px;
  font-size: var(--fs-xs);
  color: rgba(255, 255, 255, 0.4);
  position: relative;
  z-index: 1;
}

/* ---------- 右侧表单 ---------- */
.form-side {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px;
}
.form-box {
  width: 100%;
  max-width: 372px;
}
.form-box h2 {
  margin: 0;
  font-size: var(--fs-2xl);
  font-weight: var(--fw-semibold);
  color: var(--text-1);
  letter-spacing: -0.01em;
}
.hint {
  margin: 8px 0 28px;
  font-size: var(--fs-sm);
  color: var(--text-3);
}
.submit {
  width: 100%;
  margin-top: 6px;
  height: 44px;
  font-size: var(--fs-md);
  border-radius: var(--r-md);
}

/* ---------- 演示账号 ---------- */
.demo {
  margin-top: 28px;
  padding-top: 18px;
  border-top: 1px dashed var(--border-1);
}
.demo-title {
  font-size: var(--fs-xs);
  color: var(--text-muted);
  margin-bottom: 10px;
}
.demo-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.demo-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 7px 10px;
  border: 1px solid var(--border-2);
  border-radius: var(--r-md);
  background: var(--white);
  cursor: pointer;
  text-align: left;
  font-family: inherit;
  transition: border-color var(--dur-fast) var(--ease), background var(--dur-fast) var(--ease);
}
.demo-item:hover {
  border-color: var(--brand-300);
  background: var(--brand-50);
}
.d-role {
  font-size: var(--fs-xs);
  color: var(--brand-600);
  background: var(--brand-50);
  border-radius: var(--r-full);
  padding: 1px 8px;
  flex: 0 0 auto;
}
.d-acc {
  font-size: var(--fs-xs);
  color: var(--text-2);
  font-variant-numeric: tabular-nums;
}

@media (max-width: 900px) {
  .login {
    grid-template-columns: 1fr;
  }
  .brand-side {
    min-height: auto;
    padding: 28px 24px 24px;
  }
  .pitch {
    margin-top: 24px;
  }
  .pitch h1 {
    font-size: 28px;
  }
  .points,
  .brand-foot {
    display: none;
  }
  .form-side {
    padding: 28px 20px 40px;
    align-items: flex-start;
  }
}
</style>
