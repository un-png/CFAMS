<template>
  <div v-loading="loading">
    <el-alert v-if="error" :title="error" type="warning" :closable="false">
      <el-button link type="primary" @click="getList">重新加载附件</el-button>
    </el-alert>
    <el-table :data="attachmentList" size="small">
      <el-table-column label="文件名称" prop="fileName" show-overflow-tooltip />
      <el-table-column label="大小（字节）" prop="fileSize" width="120" align="center" />
      <el-table-column label="操作" width="120" align="center">
        <template #default="scope">
          <el-button
            link type="primary" :icon="isImage(scope.row) ? 'View' : 'Download'"
            :loading="openingId === scope.row.attachmentId"
            :disabled="openingId !== null"
            @click="handleView(scope.row)"
          >{{ isImage(scope.row) ? '预览' : '打开文件' }}</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-image-viewer
      v-if="previewUrl"
      :url-list="[previewUrl]"
      teleported
      @close="closePreview"
    >
      <template #viewer-error>
        <div class="attachment-preview-error">
          <p>图片加载失败，请重新获取照片。</p>
          <el-button type="primary" @click="handleView(previewRow)">重新加载</el-button>
        </div>
      </template>
    </el-image-viewer>
  </div>
</template>

<script setup>
import { ref, watch, onBeforeUnmount } from 'vue'
import { ElMessage } from 'element-plus'
import { listAttachments, getAttachmentUrl } from '@/api/campus/attachment'

const props = defineProps({ bizType: { type: String, required: true }, bizId: [Number, String] })
const attachmentList = ref([])
const loading = ref(false)
const error = ref('')
const openingId = ref(null)
const previewUrl = ref('')
const previewRow = ref(null)
let requestId = 0

function closePreview() {
  previewUrl.value = ''
  previewRow.value = null
}

function isImage(row) {
  const type = (row.contentType || '').toLowerCase()
  return type.startsWith('image/')
    || ((!type || type === 'application/octet-stream') && /\.(png|jpe?g|gif|webp|bmp|avif)$/i.test(row.fileName || ''))
}

async function getList() {
  const current = ++requestId
  closePreview()
  openingId.value = null
  attachmentList.value = []
  error.value = ''
  if (!props.bizId) { loading.value = false; return }
  loading.value = true
  try {
    const response = await listAttachments(props.bizType, props.bizId)
    if (current === requestId) attachmentList.value = response.data || []
  } catch (err) {
    if (current === requestId) error.value = err.message || '附件加载失败'
  } finally {
    if (current === requestId) loading.value = false
  }
}

async function handleView(row) {
  if (!row || openingId.value !== null) return
  const current = requestId
  const image = isImage(row)
  openingId.value = row.attachmentId
  closePreview()
  // 图片通过预览组件展示；仅非图片文件沿用独立窗口。
  const preview = image ? null : window.open('about:blank', '_blank')
  if (preview) preview.opener = null
  try {
    const response = await getAttachmentUrl(row.attachmentId)
    if (current !== requestId) {
      preview?.close()
      return
    }
    if (!response.data || typeof response.data !== 'string') {
      preview?.close()
      ElMessage.error('附件地址获取失败，请重试')
      return
    }
    if (image) {
      previewRow.value = row
      previewUrl.value = response.data
    } else if (preview) preview.location = response.data
    else ElMessage.warning('请允许浏览器打开附件窗口')
  } catch {
    preview?.close()
  } finally {
    if (current === requestId) openingId.value = null
  }
}

watch(() => [props.bizType, props.bizId], getList, { immediate: true })
onBeforeUnmount(() => { requestId++ })
defineExpose({ getList })
</script>

<style scoped>
.attachment-preview-error {
  position: relative;
  z-index: 1;
  color: #fff;
  text-align: center;
}
</style>
