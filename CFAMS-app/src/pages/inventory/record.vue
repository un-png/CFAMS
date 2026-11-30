<template><view v-if="pageAllowed" class="page">
  <PageState v-if="!item" :loading="loading" :error="error" @retry="init" />
  <template v-if="item">
    <view class="eyebrow">INVENTORY · ON SITE</view><view class="title">{{ item.assetName }}</view><view class="code">{{ item.assetCode }}</view>
    <view v-if="item.reviewNote" class="notice">复核意见：{{ item.reviewNote }}</view>
    <view class="card"><view class="card-title">基准信息</view><view class="kv"><text class="key">登记场所</text><text>{{ baseLocation }}</text></view><view class="kv"><text class="key">完好情况</text><text>{{ label('condition', snapshot.conditionStatus) }}</text></view></view>
    <view v-if="!editable" class="notice">当前明细已提交、已复核或任务不可执行，仅可查看。</view>
    <view v-if="editable" class="card">
      <view class="between"><view><view class="label">现场未找到资产</view><text class="muted">仅在实际查找后标记疑似丢失</text></view><switch :checked="form.missingFlag === '1'" color="#e97b61" @change="form.missingFlag = $event.detail.value ? '1' : '0'" /></view>
      <view v-if="form.missingFlag !== '1'">
        <view class="notice">{{ qrToken ? '已读取资产标签，提交时将由服务端核对匹配。' : '记录找到的资产前，请先扫码核对。' }}</view>
        <button class="small secondary" @click="go('scan/index', { mode: 'inventory', id: taskId })">重新扫码核对</button>
      </view>
    </view>
    <OptionField v-if="form.missingFlag !== '1'" v-model="form.observedLocationId" label="现场实际位置" required :disabled="!editable" :options="locations" />
    <OptionField v-if="form.missingFlag !== '1'" v-model="form.observedCondition" label="现场完好情况" required :disabled="!editable" :options="conditions" />
    <view v-if="optionError" class="error">{{ optionError }}<button class="small" @click="loadOptions">重试场所选项</button></view>
    <view class="field"><text class="label">现场说明{{ abnormal ? ' *' : '' }}</text><textarea v-model="form.checkNote" :disabled="!editable" maxlength="1000" placeholder="说明位置变化、损坏或查找情况；支持同时记录多项异常" /></view>
    <AttachmentGallery biz-type="INVENTORY_ITEM" :biz-id="item.itemId" />
    <PhotoPicker v-if="editable" ref="photoPicker" v-model="photos" :disabled="busy" />
    <view v-if="submitError" class="error">{{ submitError }}</view>
    <view v-if="editable" class="actions"><button class="secondary" :disabled="busy" :loading="busy && !submitting" @click="save(false)">保存现场草稿</button><button class="primary" :disabled="busy" :loading="busy && submitting" @click="save(true)">提交现场结果</button></view>
    <view class="notice">保存草稿仍属于未提交。提交结果后锁定现场记录，管理员退回重盘时才可继续修改。</view>
  </template>
</view><AccessState v-else :loading="accessLoading" :error="accessError" @retry="refreshAccess" /></template>
<script setup>
import AccessState from '../../components/AccessState.vue'
import { usePageAccess } from '../../composables/usePageAccess'
import { INVENTORY_EXECUTE } from '../../utils/access'
const { pageAllowed, accessLoading, accessError, refreshAccess } = usePageAccess([INVENTORY_EXECUTE])
import { ref, reactive, computed } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { findItem, getTask, saveItem, submitItem } from '../../api/inventory'
import { getOptions } from '../../api/assets'
import { can, session, loadProfile } from '../../store/session'
import { inventoryError } from '../../utils/validation'
import { parseSnapshot } from '../../utils/inventory'
import { label, go, notify, confirm } from '../../utils/display'
import PageState from '../../components/PageState.vue'
import OptionField from '../../components/OptionField.vue'
import PhotoPicker from '../../components/PhotoPicker.vue'
import AttachmentGallery from '../../components/AttachmentGallery.vue'
const taskId = ref(''), itemId = ref(''), qrToken = ref(''), item = ref(null), task = ref(null), locations = ref([]), loading = ref(false), error = ref(''), optionError = ref(''), busy = ref(false), submitting = ref(false), submitError = ref(''), photos = ref([]), photoPicker = ref(null)
const form = reactive({ observedLocationId: '', observedCondition: '', missingFlag: '0', checkNote: '' })
const conditions = ['正常', '损坏', '待核验'].map((label, i) => ({ label, value: String(i) }))
const snapshot = computed(() => parseSnapshot(item.value?.baseSnapshot))
const baseLocation = computed(() => snapshot.value.locationName || locations.value.find(o => String(o.value) === String(snapshot.value.locationId))?.label || '—')
const editable = computed(() => can('campus:inventory:execute') && String(task.value?.status) === '1' && String(item.value?.assignedUserId) === String(session.user?.userId) && String(item.value?.reviewStatus) !== '1' && (!item.value?.checkedTime || String(item.value?.reviewStatus) === '2'))
const changed = computed(() => form.observedLocationId && String(form.observedLocationId) !== String(snapshot.value.locationId))
const abnormal = computed(() => changed.value || form.missingFlag === '1' || (form.observedCondition && form.observedCondition !== '0'))
async function loadOptions() { optionError.value = ''; try { locations.value = (await getOptions()).data.locations } catch (e) { optionError.value = e.message } }
async function init() {
  loading.value = true; error.value = ''
  try {
    const [record, currentTask] = await Promise.all([findItem(taskId.value, itemId.value), getTask(taskId.value), loadProfile()])
    item.value = record.data; task.value = currentTask.data
    Object.assign(form, { observedLocationId: item.value.observedLocationId || snapshot.value.locationId || '', observedCondition: item.value.observedCondition || '', missingFlag: item.value.missingFlag || '0', checkNote: item.value.checkNote || '' })
    await loadOptions()
  } catch (e) { item.value = null; error.value = e.message } finally { loading.value = false }
}
onLoad(q => { taskId.value = q.taskId || ''; itemId.value = q.itemId || ''; qrToken.value = q.qrToken || ''; init() })
async function save(submit) {
  if (busy.value || !editable.value) return
  submitError.value = inventoryError({ ...form, locationChanged: changed.value })
  if (submitError.value) return
  if (form.missingFlag !== '1' && !qrToken.value) { submitError.value = '请先扫描该资产标签，再记录找到的资产'; return }
  if (submit && !(await confirm('提交后现场记录将锁定，等待管理员复核。确认提交？'))) return
  busy.value = true; submitting.value = submit
  try {
    const missing = form.missingFlag === '1'
    await saveItem(itemId.value, { qrToken: missing ? null : qrToken.value, observedLocationId: missing ? null : form.observedLocationId, observedCondition: missing ? null : form.observedCondition, missingFlag: form.missingFlag, checkNote: form.checkNote.trim() })
    await photoPicker.value.flush('INVENTORY_ITEM', itemId.value)
    if (submit) { await submitItem(itemId.value); await init() }
    notify(submit ? '现场结果已提交' : '草稿已保存，尚未提交')
  } catch (e) { submitError.value = e.message } finally { busy.value = false }
}
</script>
