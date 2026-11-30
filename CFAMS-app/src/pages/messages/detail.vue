<template><view v-if="pageAllowed" class="page">
  <PageState v-if="!message" :loading="loading" :error="error" @retry="load" />
  <template v-if="message">
    <view class="eyebrow">MESSAGE</view><view class="title">{{ message.title }}</view><view class="muted">{{ dateText(message.createTime) }}</view>
    <view class="card prewrap">{{ message.content }}</view>
    <view v-if="actionError" class="error">{{ actionError }}</view>
    <view class="actions"><button v-if="String(message.readFlag) === '0'" class="secondary" :disabled="busy" @click="markRead">标记已读</button><button v-if="target" class="primary" @click="go(target, { id: message.bizId })">查看关联记录</button></view>
    <view class="notice">已读只更新消息状态，不会确认领取、归还或其他业务操作。</view>
  </template>
</view><AccessState v-else :loading="accessLoading" :error="accessError" @retry="refreshAccess" /></template>
<script setup>
import AccessState from '../../components/AccessState.vue'
import { usePageAccess } from '../../composables/usePageAccess'
import { APP_USE, REPAIR_EXECUTE, INVENTORY_EXECUTE, BUSINESS_PERMISSIONS } from '../../utils/access'
import { can } from '../../store/session'
const { pageAllowed, accessLoading, accessError, refreshAccess } = usePageAccess()
import { ref, computed } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getMessage, readMessage } from '../../api/messages'
import { useDetail } from '../../composables/useDetail'
import { dateText, go } from '../../utils/display'
import PageState from '../../components/PageState.vue'
const id = ref(''), busy = ref(false), actionError = ref('')
const { data: message, loading, error, load } = useDetail(() => getMessage(id.value))
const target = computed(() => {
  if (!message.value?.bizId) return ''
  const routes = {
    BORROW: { page: 'borrow/detail', permissions: [APP_USE] },
    REPAIR: { page: 'repair/detail', permissions: [APP_USE, REPAIR_EXECUTE] },
    INVENTORY: { page: 'inventory/detail', permissions: [INVENTORY_EXECUTE] },
    INVENTORY_TASK: { page: 'inventory/detail', permissions: [INVENTORY_EXECUTE] },
    ASSET: { page: 'assets/detail', permissions: BUSINESS_PERMISSIONS }
  }
  const route = routes[message.value.bizType]
  return route?.permissions.some(can) ? route.page : ''
})
async function markRead() {
  if (busy.value) return
  busy.value = true; actionError.value = ''
  try { await readMessage(id.value); message.value.readFlag = '1' } catch (e) { actionError.value = e.message } finally { busy.value = false }
}
onLoad(q => { id.value = q.id || ''; load() })
</script>
