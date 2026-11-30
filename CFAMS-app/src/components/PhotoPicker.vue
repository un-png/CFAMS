<template>
  <view class="field"><text class="label">{{ label }}（{{ modelValue.length }}/6）</text>
    <view class="photos">
      <view v-for="(photo, index) in modelValue" :key="photo.path" class="photo">
        <image :src="photo.path" mode="aspectFill" @click="preview(index)" />
        <button v-if="!disabled && !photo.uploaded" class="remove" @click="remove(index)">×</button>
        <text v-if="photo.uploaded" class="uploaded">已上传</text>
      </view>
      <button v-if="modelValue.length < 6 && !disabled" class="add" @click="choose"><image class="camera-icon" src="/static/icons/camera.png" mode="aspectFit" /><text class="add-label">添加照片</text></button>
    </view><text class="muted">最多 6 张，每张不超过 10 MB。请避开无关人员与敏感信息。</text>
    <view v-if="error" class="error">{{ error }}</view>
  </view>
</template>
<script setup>
import { ref } from 'vue'
import { uploadAttachment } from '../api/attachments'
const props = defineProps({ modelValue: { type: Array, default: () => [] }, label: { type: String, default: '现场照片' }, disabled: Boolean })
const emit = defineEmits(['update:modelValue'])
const error = ref('')
function choose() {
  error.value = ''
  uni.chooseImage({
    count: 6 - props.modelValue.length, sizeType: ['compressed'], sourceType: ['album', 'camera'],
    success: res => {
      const files = res.tempFiles
      if (files.some(f => f.size > 10 * 1024 * 1024)) { error.value = '有照片超过 10 MB，请压缩后重试'; return }
      emit('update:modelValue', [...props.modelValue, ...files.map(f => ({ path: f.path, uploaded: false }))])
    },
    fail: e => { if (!e.errMsg?.includes('cancel')) error.value = '无法读取照片，请检查相机或相册权限' }
  })
}
const remove = index => emit('update:modelValue', props.modelValue.filter((_, i) => i !== index))
const preview = index => uni.previewImage({ current: index, urls: props.modelValue.map(p => p.path) })
async function flush(bizType, bizId) {
  for (const photo of props.modelValue) {
    if (photo.uploaded) continue
    await uploadAttachment(bizType, bizId, photo.path)
    photo.uploaded = true
  }
}
defineExpose({ flush })
</script>
<style scoped>
.photos{display:flex;flex-wrap:wrap;gap:12px;margin-bottom:12px}.photo,.add{width:88px;height:88px;border-radius:12px;position:relative;overflow:hidden}.photo image{width:100%;height:100%}.add{display:flex;flex-direction:column;align-items:center;justify-content:center;gap:8px;padding:12px;background:rgba(197,216,193,.3);border:1px dashed rgba(36,33,31,.25)}.camera-icon{width:24px;height:24px}.add-label{display:block;font-size:11px}.remove{position:absolute;right:0;top:0;width:36px;height:36px;min-height:36px;line-height:36px;padding:0;border-radius:0 0 0 8px;background:var(--color-paper);font-size:22px}.uploaded{position:absolute;bottom:0;left:0;right:0;text-align:center;background:var(--color-sage);color:var(--color-ink);font-size:10px}
</style>
