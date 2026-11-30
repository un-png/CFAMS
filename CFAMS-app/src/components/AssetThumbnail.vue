<template>
  <view class="asset-thumbnail">
    <image v-if="url" class="asset-photo" :src="url" mode="aspectFill" :alt="name" @error="url = ''" />
    <view v-else class="asset-placeholder"><image src="/static/icons/package.png" mode="aspectFit" /><text>ASSET</text></view>
  </view>
</template>
<script setup>
import { ref, watch } from 'vue'
import { listAttachments, getAttachmentUrl } from '../api/attachments'
const props = defineProps({ assetId: [String, Number], name: String })
const url = ref('')
let revision = 0
watch(() => props.assetId, async id => {
  const current = ++revision
  url.value = ''
  if (!id) return
  try {
    const response = await listAttachments('ASSET', id)
    const photo = (response.data || []).find(item => item.contentType?.startsWith('image/'))
    if (!photo || current !== revision) return
    const signed = await getAttachmentUrl(photo.attachmentId)
    if (current === revision) url.value = signed.data || ''
  } catch {
    // 照片不可用不影响资产查询，不用无关图片替代实际资产。
  }
}, { immediate: true })
</script>
<style scoped>
.asset-thumbnail{width:88px;height:66px;flex-shrink:0;border-radius:8px;overflow:hidden;background:rgba(197,216,193,.3)}
.asset-photo{width:100%;height:100%}.asset-placeholder{height:100%;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:3px}
.asset-placeholder image{width:28px;height:28px;opacity:.6}.asset-placeholder text{font-size:8px;color:var(--color-muted)}
</style>
