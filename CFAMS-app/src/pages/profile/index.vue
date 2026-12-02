<template><view class="page">
  <view class="masthead"><text class="masthead-brand">我的校园</text><text class="masthead-caption">PERSONAL ARCHIVE</text></view>
  <view class="profile-heading"><view class="eyebrow">MY PROFILE</view><view class="row"><view class="grow"><view class="title">{{ session.user?.realName || '尚未登录' }}</view><view class="subtitle">{{ session.user ? session.user.deptName || '校园账号' : '登录校园账号' }}</view></view><view class="avatar">{{ (session.user?.realName || '你').slice(0,1) }}</view></view><text v-if="session.user" class="badge identity-badge">{{ personTypeLabel(session.user.personType) }}</text></view>
  <button v-if="!session.token" class="primary" @click="go('auth/login')">登录校园账号</button>
  <template v-else>
    <view v-if="error" class="error">{{ error }}<button class="small" @click="load">重新加载</button></view>
    <view v-if="session.user" class="stats"><view v-if="can(APP_USE)" @click="go('borrow/index')"><text class="stat-number">{{ todos.borrowCount ?? '—' }}</text><text class="muted">借用待办</text></view><view v-if="hasTasks" @click="tasks"><text class="stat-number">{{ taskCount }}</text><text class="muted">现场任务</text></view><view @click="messages"><text class="stat-number">{{ todos.unreadCount ?? '—' }}</text><text class="muted">未读消息</text></view></view>
    <view v-if="can(APP_USE) || hasTasks" class="profile-section"><view class="section-heading"><text class="section-title">业务记录</text><text class="eyebrow">RECORDS</text></view><button v-if="can(APP_USE)" class="entry" @click="go('borrow/index')"><view class="row"><image class="icon" src="/static/icons/book-open.png" />我的借用</view><image class="icon" src="/static/icons/chevron-right.png" /></button><button v-if="can(APP_USE)" class="entry" @click="go('repair/index')"><view class="row"><image class="icon" src="/static/icons/wrench.png" />我的报修</view><image class="icon" src="/static/icons/chevron-right.png" /></button><button v-if="hasTasks" class="entry" @click="tasks"><view class="row"><image class="icon" src="/static/icons/clipboard-list.png" />{{ can('campus:repair:execute') && !can('campus:inventory:execute') ? '我的维修任务' : '我的现场任务' }}</view><image class="icon" src="/static/icons/chevron-right.png" /></button></view>
    <view v-if="session.user && !can(APP_USE) && !hasTasks" class="notice">当前人员类型未开通业务，请联系管理员核对人员名册。</view>
    <view class="profile-section"><view class="section-heading"><text class="section-title">校园身份</text><text class="eyebrow">IDENTITY</text></view><view class="kv"><text class="key">人员类型</text><text>{{ personTypeLabel(session.user?.personType) }}</text></view><view class="kv"><text class="key">学工号</text><text>{{ session.user?.personNo || '—' }}</text></view><view class="kv"><text class="key">所属部门</text><text>{{ session.user?.deptName || '—' }}</text></view><button class="entry" @click="go('profile/edit')"><text>联系方式</text><image class="icon" src="/static/icons/chevron-right.png" /></button></view>
    <view class="notice">校园身份与权限由学校统一维护。如需更正姓名、部门或绑定信息，请联系管理员。</view>
    <button class="outline icon-text" :disabled="busy" :loading="busy" @click="signOut"><image v-if="!busy" class="icon" src="/static/icons/log-out.png" />退出登录</button>
  </template><view class="footer-note">CFAMS / 校园固定资产管理系统</view>
  <AppNavigation active="profile" />
</view></template>
<script setup>
import AppNavigation from '../../components/AppNavigation.vue'
import { ref, computed } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { session, can, loadProfile, clearSession } from '../../store/session'
import { getTodos, logout } from '../../api/auth'
import { personTypeLabel, APP_USE } from '../../utils/access'
import { go, confirm } from '../../utils/display'
const todos = ref({}), error = ref(''), busy = ref(false)
const hasTasks = computed(() => can('campus:repair:execute') || can('campus:inventory:execute'))
const taskCount = computed(() => todos.value.repairCount == null ? '—' : Number(todos.value.repairCount) + Number(todos.value.inventoryCount || 0))
const tasks = () => { if (hasTasks.value) uni.switchTab({ url: '/pages/tasks/index' }) }
const messages = () => uni.switchTab({ url: '/pages/messages/index' })
async function load() {
  error.value = ''; todos.value = {}
  if (!session.token) return
  const results = await Promise.allSettled([loadProfile(), getTodos()])
  if (results[1].status === 'fulfilled') todos.value = results[1].value.data
  error.value = results.filter(r => r.status === 'rejected').map(r => r.reason.message).join('；')
}
async function signOut() {
  if (busy.value || !(await confirm('确认退出当前校园账号？'))) return
  busy.value = true; error.value = ''
  try { await logout(); clearSession(); todos.value = {}; uni.reLaunch({ url: '/pages/auth/login' }) }
  catch (e) { error.value = `退出请求失败：${e.message}，请重试` } finally { busy.value = false }
}
onShow(load)
</script>
<style scoped>
.profile-heading{padding:4px 0 24px}.profile-heading .row{align-items:flex-start}.profile-heading .title{margin-top:12px}.identity-badge{margin-top:12px;background:rgba(215,196,232,.35)}
.avatar{width:56px;height:56px;flex-shrink:0;border-radius:50%;background:var(--color-sage);color:var(--color-ink);text-align:center;line-height:56px;font-family:var(--font-serif);font-size:24px;margin-top:10px}
.stats{display:flex;justify-content:space-around;text-align:center;padding:20px 0;border-top:1px solid var(--color-ink);border-bottom:1px solid var(--color-line);gap:8px}.stats>view{flex:1;min-width:0;display:flex;flex-direction:column;gap:4px}.stats>view+view{border-left:1px solid var(--color-line)}.stat-number{font-family:var(--font-serif);font-size:30px;line-height:1.3;color:var(--color-ink)}
.profile-section .entry{border-radius:0;text-align:left;padding-left:0;padding-right:0}.profile-section .section-heading{margin-top:28px}
</style>
