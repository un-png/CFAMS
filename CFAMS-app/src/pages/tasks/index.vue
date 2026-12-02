<template><view v-if="pageAllowed" class="page">
  <view class="masthead"><text class="masthead-brand">现场任务</text><text class="masthead-caption">FIELD NOTES</text></view>
  <view class="page-heading"><view class="eyebrow">ASSIGNED TO ME</view><view class="title">我的任务</view></view>
  <view v-if="profileError" class="error">{{ profileError }}<button class="small" @click="init">重新加载权限</button></view>
  <view class="chips"><button v-if="can('campus:repair:execute')" class="chip" :class="{ active: kind === 'repair' }" @click="switchKind('repair')">维修任务</button><button v-if="can('campus:inventory:execute')" class="chip" :class="{ active: kind === 'inventory' }" @click="switchKind('inventory')">盘点任务</button></view>
  <template v-if="authorized">
    <OptionField v-model="status" label="任务状态" :options="statuses" @update:model-value="refresh" />
    <view v-for="row in rows" :key="kind === 'repair' ? row.repairId : row.taskId" class="card story-card" role="button" tabindex="0" @keydown.enter="open(row)" @click="open(row)">
      <view class="between"><text class="code">{{ row.repairNo || row.taskNo }}</text><text class="badge">{{ label(kind, row.status) }}</text></view>
      <view class="card-title">{{ row.assetName || row.taskName }}</view><view class="muted">{{ kind === 'repair' ? row.faultDescription : row.deptName }}</view>
      <template v-if="kind === 'inventory'"><view class="progress"><view class="progress-fill" :style="{ width: progress(row) + '%' }"></view></view><view class="between"><text class="muted">已提交 {{ row.checkedCount || 0 }} / {{ row.totalCount || 0 }}</text><text class="muted">截止 {{ dateText(row.endTime) }}</text></view></template>
      <view v-else class="muted">派工于 {{ dateText(row.assignTime) }}</view>
    </view>
    <PageState :loading="loading" :error="error" :count="rows.length" empty="目前没有分配任务" hint="新的现场任务将在指派后出现在这里" @retry="refresh" />
    <ListEnd :count="rows.length" :total="total" :loading="loading" @more="load()" />
  </template>
  <PageState v-else :loading="checking" :error="!session.token ? '请先登录校园账号' : ''" empty="暂未开通现场任务权限" hint="维修人员处理维修任务，教职工处理盘点任务；具体任务由管理员分配" @retry="init" />
  <AppNavigation active="tasks" />
</view><AccessState v-else :loading="accessLoading" :error="accessError" @retry="refreshAccess" /></template>
<script setup>
import AccessState from '../../components/AccessState.vue'
import { usePageAccess } from '../../composables/usePageAccess'
import { TASK_PERMISSIONS } from '../../utils/access'
const { pageAllowed, accessLoading, accessError, refreshAccess } = usePageAccess(TASK_PERMISSIONS)
import AppNavigation from '../../components/AppNavigation.vue'
import { ref, computed } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { listRepairTasks } from '../../api/repair'
import { listTasks } from '../../api/inventory'
import { session, can, loadProfile } from '../../store/session'
import { usePagedList } from '../../composables/usePagedList'
import { label, states, dateText, go } from '../../utils/display'
import PageState from '../../components/PageState.vue'
import ListEnd from '../../components/ListEnd.vue'
import OptionField from '../../components/OptionField.vue'
const kind = ref('repair'), status = ref(''), checking = ref(false), profileError = ref('')
const authorized = computed(() => can(`campus:${kind.value}:execute`))
const statuses = computed(() => [{ label: '全部', value: '' }, ...states[kind.value].map((label, i) => ({ label, value: String(i) }))])
const { rows, total, loading, error, refresh, load } = usePagedList(query => {
  if (!authorized.value) return Promise.reject(new Error('没有该任务操作权限'))
  return (kind.value === 'repair' ? listRepairTasks : listTasks)(query)
}, () => ({ status: status.value }))
async function init() {
  checking.value = true; profileError.value = ''
  try {
    await loadProfile()
    if (!can('campus:repair:execute') && can('campus:inventory:execute')) kind.value = 'inventory'
    if (authorized.value) await refresh()
    else { rows.value = []; total.value = 0 }
  } catch (e) { rows.value = []; total.value = 0; profileError.value = e.message } finally { checking.value = false }
}
function switchKind(value) { kind.value = value; status.value = ''; refresh() }
function open(row) { go(kind.value === 'repair' ? 'repair/detail' : 'inventory/detail', { id: row.repairId || row.taskId }) }
function progress(row) { return row.totalCount ? Math.min(100, Math.round(row.checkedCount / row.totalCount * 100)) : 0 }
onShow(init)
</script>
