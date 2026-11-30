<template>
  <view v-if="photos.length || error" class="card">
    <text class="label">附件照片</text><view class="row gallery"><image v-for="(photo, i) in photos" :key="photo.id" :src="photo.url" mode="aspectFill" @click="preview(i)" /></view>
    <view v-if="error" class="error">{{ error }}<button class="small" @click="load">重新读取照片</button></view>
  </view>
</template>
<script setup>
import { ref, watch } from 'vue'
import { listAttachments, getAttachmentUrl } from '../api/attachments'
const props = defineProps({ bizType: String, bizId: [String, Number] })
const photos = ref([]), error = ref('')
async function load() {
  if (!props.bizId) return
  error.value = ''; photos.value = []
  try {
    const res = await listAttachments(props.bizType, props.bizId)
    const items = res.rows || res.data || []
    const results = await Promise.all(items.map(async item => {
      const link = await getAttachmentUrl(item.attachmentId)
      return { id: item.attachmentId, url: typeof link.data === 'string' ? link.data : link.data.url }
    }))
    photos.value = results
  } catch (e) { error.value = e.message }
}
const preview = i => uni.previewImage({ current: i, urls: photos.value.map(p => p.url) })
watch(() => [props.bizId, props.bizType], load, { immediate: true })
</script>
<style scoped>.gallery{flex-wrap:wrap}.gallery image{width:calc((100% - 12px) / 2);height:132px;border-radius:12px}</style>
