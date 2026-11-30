<template><view v-if="pageAllowed" class="page">
  <PageState v-if="!repair" :loading="loading" :error="error" @retry="loadAll" />
  <template v-if="repair">
    <view class="hero"><view class="eyebrow">{{ repair.repairNo }}</view><view class="title">{{ label('repair', repair.status) }}</view><view class="subtitle">{{ repair.assetName }}</view></view>
    <view class="card"><view class="card-title">故障情况</view><view class="prewrap">{{ repair.faultDescription }}</view><view class="divider"></view>
      <view class="kv"><text class="key">发生地点</text><text class="value">{{ repair.faultLocation }}</text></view>
      <view class="kv"><text class="key">发生时间</text><text>{{ dateText(repair.faultTime) }}</text></view>
      <view class="kv"><text class="key">维修人员</text><text>{{ repair.repairerName || '尚未指派' }}</text></view>
      <view v-if="repair.repairPlan" class="kv"><text class="key">维修方案</text><text class="value">{{ repair.repairPlan }}</text></view>
      <view v-if="repair.repairCost != null" class="kv"><text class="key">累计费用</text><text>¥ {{ repair.repairCost }}</text></view>
      <view v-if="repair.verifyOpinion" class="notice">核验意见：{{ repair.verifyOpinion }}</view>
    </view>
    <AttachmentGallery biz-type="REPAIR" :biz-id="repair.repairId" />
    <view v-if="canExecute && String(repair.status) === '1'" class="actions"><button class="primary" :loading="busy" :disabled="busy" @click="accept">接受维修任务</button></view>
    <view v-if="canExecute && String(repair.status) === '2'" class="actions"><button class="secondary" @click="go('repair/feedback', { id, mode: 'progress' })">更新进度</button><button class="primary" @click="go('repair/feedback', { id, mode: 'complete' })">提交完工反馈</button></view>
    <view v-if="String(repair.status) === '3'" class="notice">完工反馈已提交，等待管理员核验。核验通过后才正式结单。</view>
    <view v-if="actionError" class="error">{{ actionError }}</view>
    <view class="section-title">处理时间线</view>
    <view v-if="recordError" class="error">{{ recordError }}<button class="small" @click="loadRecords">重试时间线</button></view>
    <view v-else-if="!records.length" class="muted">暂无处理记录</view>
    <view v-for="record in records" :key="record.recordId" class="timeline">
      <view class="timeline-dot"></view><view class="between"><text class="card-title">{{ actionLabels[record.actionType] || record.actionType }}</text><text class="muted">{{ record.operatorName }}</text></view>
      <view class="muted">{{ dateText(record.actionTime) }}</view><view class="prewrap">{{ record.content }}</view>
      <view v-if="record.costSnapshot != null" class="muted">累计费用 ¥ {{ record.costSnapshot }}</view>
      <AttachmentGallery v-if="record.actionType === 'SUBMIT'" biz-type="REPAIR_RECORD" :biz-id="record.recordId" />
    </view>
  </template>
</view><AccessState v-else :loading="accessLoading" :error="accessError" @retry="refreshAccess" /></template>
<script setup>
import AccessState from '../../components/AccessState.vue'
import { usePageAccess } from '../../composables/usePageAccess'
import { APP_USE, REPAIR_EXECUTE } from '../../utils/access'
const { pageAllowed, accessLoading, accessError, refreshAccess } = usePageAccess([APP_USE, REPAIR_EXECUTE])
import { ref, computed } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { getRepair, getRepairRecords, acceptRepair } from '../../api/repair'
import { useDetail } from '../../composables/useDetail'
import { session, can, loadProfile } from '../../store/session'
import { label, dateText, go, confirm } from '../../utils/display'
import PageState from '../../components/PageState.vue'
import AttachmentGallery from '../../components/AttachmentGallery.vue'
const id = ref(''), records = ref([]), recordError = ref(''), actionError = ref(''), busy = ref(false)
const { data: repair, loading, error, load } = useDetail(() => getRepair(id.value))
const canExecute = computed(() => can('campus:repair:execute') && session.user?.userId != null && String(repair.value?.repairerUserId) === String(session.user.userId))
const actionLabels = { ACCEPT: '受理报修', REJECT: '报修驳回', ASSIGN: '指派维修', START: '维修接单', PROGRESS: '进度更新', SUBMIT: '提交完工反馈', RETURN: '退回重修', VERIFY: '核验通过' }
async function loadRecords() { recordError.value = ''; try { records.value = (await getRepairRecords(id.value)).data || [] } catch (e) { recordError.value = e.message } }
async function loadAll() { await Promise.allSettled([load(), loadRecords(), loadProfile()]) }
async function accept() {
  if (busy.value || !canExecute.value || !(await confirm('确认接受该维修任务并开始处理？'))) return
  busy.value = true; actionError.value = ''
  try { await acceptRepair(id.value); await loadAll() } catch (e) { actionError.value = e.message } finally { busy.value = false }
}
onLoad(q => id.value = q.id || '')
onShow(() => { if (id.value) loadAll() })
</script>
<style scoped>.timeline{position:relative;border-left:1px solid var(--color-line);padding:0 0 24px 20px;margin-left:5px}.timeline-dot{position:absolute;width:7px;height:7px;border-radius:50%;background:var(--color-coral);left:-4px;top:12px}.timeline .card-title{font-size:19px}</style>
