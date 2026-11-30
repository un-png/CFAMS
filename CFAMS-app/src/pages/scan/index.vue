<template><view v-if="pageAllowed" class="page">
  <view class="eyebrow">SCAN · IDENTIFY</view><view class="title">{{ mode === 'pickup' ? '扫码登记领取' : mode === 'inventory' ? '扫码核对清单' : '识别校园资产' }}</view>
  <view class="scanner"><image class="scan-corners" src="/static/icons/scan-line.png" mode="aspectFit" /><view class="subtitle">对准资产上的二维码标签</view></view>
  <!-- #ifndef H5 -->
  <button class="primary" :disabled="busy" @click="scan">打开相机扫码</button>
  <!-- #endif -->
  <!-- #ifdef H5 -->
  <view class="notice">浏览器版本不提供原生扫码。请在微信小程序中扫码，或输入二维码原始内容。</view>
  <!-- #endif -->
  <view class="card"><text class="label">输入二维码内容</text><input v-model="token" maxlength="1024" placeholder="粘贴或输入标签原始内容" /><view class="actions"><button class="primary" :loading="busy" :disabled="busy || !token.trim()" @click="resolve">识别资产</button></view></view>
  <view v-if="error" class="error">{{ error }}</view>
  <view class="notice">扫码仅定位资产。领取和盘点仍会校验本人单据、任务分配与当前状态。</view>
</view><AccessState v-else :loading="accessLoading" :error="accessError" @retry="refreshAccess" /></template>
<script setup>
import { ref, computed } from 'vue'
import AccessState from '../../components/AccessState.vue'
import { usePageAccess } from '../../composables/usePageAccess'
import { APP_USE, INVENTORY_EXECUTE, BUSINESS_PERMISSIONS } from '../../utils/access'
import { onLoad } from '@dcloudio/uni-app'
import { resolveAsset } from '../../api/assets'
import { findItem } from '../../api/inventory'
import { registerPickup } from '../../api/borrow'
import { confirm, notify } from '../../utils/display'
const token = ref(''), mode = ref('asset'), id = ref(''), busy = ref(false), error = ref('')
const required = computed(() => mode.value === 'pickup' ? [APP_USE] : mode.value === 'inventory' ? [INVENTORY_EXECUTE] : BUSINESS_PERMISSIONS)
const { pageAllowed, accessLoading, accessError, refreshAccess } = usePageAccess(required)
const requestKey = `pickup-${Date.now()}-${Math.random().toString(36).slice(2)}`
onLoad(q => { mode.value = q.mode || 'asset'; id.value = q.id || '' })
function scan() {
  uni.scanCode({ scanType: ['qrCode'], success: r => { token.value = r.result; resolve() }, fail: e => { if (!e.errMsg?.includes('cancel')) error.value = '无法打开扫码，请检查相机权限或手动输入' } })
}
async function resolve() {
  if (busy.value || !token.value.trim()) return
  busy.value = true; error.value = ''
  try {
    const asset = (await resolveAsset(token.value.trim())).data
    if (mode.value === 'pickup') {
      if (!(await confirm(`确认登记领取「${asset.assetName}」？登记后仍需管理员确认实物交接。`))) return
      await registerPickup(id.value, { qrToken: token.value.trim(), requestKey, note: '本人扫码领取登记' })
      notify('已登记，等待管理员确认')
      uni.redirectTo({ url: `/pages/borrow/detail?id=${encodeURIComponent(id.value)}` })
    } else if (mode.value === 'inventory') {
      const item = (await findItem(id.value, null, asset.assetId)).data
      uni.redirectTo({ url: `/pages/inventory/record?taskId=${encodeURIComponent(id.value)}&itemId=${item.itemId}&qrToken=${encodeURIComponent(token.value.trim())}` })
    } else uni.redirectTo({ url: `/pages/assets/detail?id=${asset.assetId}` })
  } catch (e) { error.value = e.message } finally { busy.value = false }
}
</script>
<style scoped>.scanner{text-align:center;padding:32px 0;margin:24px 0;border-top:1px solid var(--color-line);border-bottom:1px solid var(--color-line)}.scan-corners{width:88px;height:88px;margin-bottom:16px}</style>
