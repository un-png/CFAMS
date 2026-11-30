<template><view v-if="pageAllowed" class="page">
  <PageState v-if="!borrow" :loading="loading" :error="error" @retry="loadAll" />
  <template v-if="borrow">
    <view class="hero"><view class="eyebrow">{{ borrow.borrowNo }}</view><view class="title">{{ label('borrow', borrow.status) }}</view><view class="subtitle">{{ borrow.assetName }}</view></view>
    <view v-if="borrow.voucherToken" class="voucher">
      <view class="eyebrow">BORROWING VOUCHER</view><view class="card-title">本人借用电子凭证</view>
      <view class="voucher-code">{{ borrow.voucherToken }}</view><button class="small outline" @click="copy">复制凭证</button>
      <view class="muted">交接时向管理员出示；凭证不替代本人身份核验。</view>
    </view>
    <view class="card">
      <view class="kv"><text class="key">借用资产</text><text class="value">{{ borrow.assetName }} / {{ borrow.assetCode }}</text></view>
      <view class="kv"><text class="key">申请用途</text><text class="value">{{ borrow.purpose }}</text></view>
      <view class="kv"><text class="key">预计领取</text><text>{{ dateText(borrow.plannedStartTime) }}</text></view>
      <view class="kv"><text class="key">预计归还</text><text>{{ dateText(borrow.plannedEndTime) }}</text></view>
      <view class="kv"><text class="key">实际领取</text><text>{{ dateText(borrow.actualPickupTime) }}</text></view>
      <view class="kv"><text class="key">实际归还</text><text>{{ dateText(borrow.actualReturnTime) }}</text></view>
      <view v-if="borrow.auditOpinion" class="notice">审核意见：{{ borrow.auditOpinion }}</view>
    </view>
    <view v-if="String(borrow.status) === '2'" class="notice">扫码登记后，需等待管理员确认领取。请前往指定地点办理实物交接。</view>
    <button v-if="String(borrow.status) === '2' && !pendingPickup" class="primary" @click="go('scan/index', { mode: 'pickup', id })">扫码登记领取</button>
    <view v-if="pendingPickup" class="notice">领取登记已提交，等待管理员确认。</view>
    <view v-if="String(borrow.status) === '3' && !pendingReturn" class="card"><text class="label">归还说明</text><textarea v-model="returnNote" maxlength="500" placeholder="说明资产完好情况和交接事项" /><view class="actions"><button class="primary" :loading="busy" :disabled="busy" @click="submitReturn">申请归还</button></view></view>
    <view v-if="String(borrow.status) === '4' || pendingReturn" class="notice">归还申请已提交。管理员确认实物归还前，仍保留借用责任及逾期提醒。</view>
    <view v-if="actionError" class="error">{{ actionError }}</view>
    <view class="section-title">交接记录</view>
    <view v-for="entry in handovers" :key="entry.handoverId" class="card"><view class="between"><text>{{ entry.handoverType === '1' ? '领取登记' : '归还申请' }}</text><text class="badge">{{ ['待确认','已确认','已拒绝'][entry.status] || '状态待确认' }}</text></view><view class="muted">{{ dateText(entry.requestTime) }}</view><view>{{ entry.confirmNote || entry.requestNote || entry.note }}</view></view>
    <view v-if="handoverError" class="error">{{ handoverError }}<button class="small" @click="loadHandovers">重试交接记录</button></view>
    <view v-else-if="!handovers.length" class="muted">尚无交接记录</view>
  </template>
</view><AccessState v-else :loading="accessLoading" :error="accessError" @retry="refreshAccess" /></template>
<script setup>
import AccessState from '../../components/AccessState.vue'
import { usePageAccess } from '../../composables/usePageAccess'
import { APP_USE } from '../../utils/access'
const { pageAllowed, accessLoading, accessError, refreshAccess } = usePageAccess([APP_USE])
import { ref, computed } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { getBorrow, getHandovers, requestReturn } from '../../api/borrow'
import { useDetail } from '../../composables/useDetail'
import { label, dateText, go, notify, confirm } from '../../utils/display'
import PageState from '../../components/PageState.vue'
const id = ref(''), handovers = ref([]), handoverError = ref(''), actionError = ref(''), busy = ref(false), returnNote = ref('')
const requestKey = `return-${Date.now()}-${Math.random().toString(36).slice(2)}`
const { data: borrow, loading, error, load } = useDetail(() => getBorrow(id.value))
const pendingPickup = computed(() => handovers.value.some(x => String(x.handoverType) === '1' && String(x.status) === '0'))
const pendingReturn = computed(() => handovers.value.some(x => String(x.handoverType) === '2' && String(x.status) === '0'))
async function loadHandovers() { handoverError.value = ''; try { handovers.value = (await getHandovers(id.value)).data || [] } catch (e) { handoverError.value = e.message } }
async function loadAll() { await Promise.allSettled([load(), loadHandovers()]) }
function copy() { uni.setClipboardData({ data: borrow.value.voucherToken }) }
async function submitReturn() {
  if (busy.value) return
  if (!(await confirm('提交归还申请后，请携带实物办理交接；管理员确认前仍由你保管。'))) return
  busy.value = true; actionError.value = ''
  try { await requestReturn(id.value, { requestKey, note: returnNote.value.trim() }); notify('归还申请已提交'); await loadAll() }
  catch (e) { actionError.value = e.message } finally { busy.value = false }
}
onLoad(q => id.value = q.id || '')
onShow(() => { if (id.value) loadAll() })
</script>
<style scoped>.voucher{background:rgba(233,215,169,.25);border:1px solid rgba(36,33,31,.15);padding:24px 20px;border-radius:12px;text-align:center;margin-bottom:24px}.voucher-code{font-family:monospace;font-size:16px;letter-spacing:0;word-break:break-all;margin:16px 0}.voucher button{display:inline-block;margin-bottom:16px}</style>
