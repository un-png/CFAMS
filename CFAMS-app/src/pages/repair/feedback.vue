<template><view v-if="pageAllowed" class="page">
  <view class="eyebrow">REPAIR · FIELD NOTES</view><view class="title">{{ mode === 'complete' ? '提交完工反馈' : '记录维修进度' }}</view>
  <PageState v-if="!repair" :loading="loading" :error="error" @retry="loadAll" />
  <template v-if="repair">
    <view class="card"><view class="card-title">{{ repair.assetName }}</view><text class="code">{{ repair.repairNo }}</text></view>
    <view v-if="!allowed && !recordId" class="notice">仅当前被指派且具有维修执行权限的人员，可在维修中状态提交反馈。</view>
    <template v-if="allowed || recordId">
      <view v-if="recordId" class="notice">反馈已保存，请完成该条过程记录的照片上传。重复点击不会重复提交反馈。</view>
      <view class="field"><text class="label">维修方案 *</text><textarea v-model="form.repairPlan" :disabled="!!recordId" maxlength="2000" placeholder="填写采用的维修方案" /></view>
      <view class="field"><text class="label">{{ mode === 'complete' ? '完工说明 *' : '进度说明 *' }}</text><textarea v-model="form.content" :disabled="!!recordId" maxlength="2000" placeholder="说明处理情况、发现的问题及结果" /></view>
      <view class="field"><text class="label">累计总费用（元） *</text><input v-model="form.repairCost" :disabled="!!recordId" type="digit" maxlength="16" placeholder="0.00" /></view>
      <OptionField v-if="mode === 'complete'" v-model="form.repairResult" label="维修结果" required :disabled="!!recordId" :options="[{ label: '已修复', value: '1' }, { label: '无法修复', value: '2' }]" />
      <PhotoPicker v-if="mode === 'complete'" ref="photoPicker" v-model="photos" :disabled="busy" label="完工照片" />
      <view class="notice">费用为本单累计总额。完工反馈提交后仍需管理员核验；无法修复也不能直接注销资产。</view>
      <view v-if="submitError" class="error">{{ submitError }}</view>
      <button class="primary" :loading="busy" :disabled="busy || finished" @click="submit">{{ recordId ? '继续上传照片并完成' : mode === 'complete' ? '提交管理员核验' : '保存进度' }}</button>
    </template>
  </template>
</view><AccessState v-else :loading="accessLoading" :error="accessError" @retry="refreshAccess" /></template>
<script setup>
import AccessState from '../../components/AccessState.vue'
import { usePageAccess } from '../../composables/usePageAccess'
import { REPAIR_EXECUTE } from '../../utils/access'
const { pageAllowed, accessLoading, accessError, refreshAccess } = usePageAccess([REPAIR_EXECUTE])
import { ref, reactive, computed } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getRepair, saveProgress, completeRepair } from '../../api/repair'
import { session, can, loadProfile } from '../../store/session'
import { useDetail } from '../../composables/useDetail'
import { costError } from '../../utils/validation'
import PageState from '../../components/PageState.vue'
import OptionField from '../../components/OptionField.vue'
import PhotoPicker from '../../components/PhotoPicker.vue'
const id = ref(''), mode = ref('progress'), recordId = ref(null), photos = ref([]), photoPicker = ref(null), busy = ref(false), finished = ref(false), submitError = ref('')
const form = reactive({ repairPlan: '', content: '', repairCost: '0', repairResult: '' })
const { data: repair, loading, error, load } = useDetail(() => getRepair(id.value))
const allowed = computed(() => can('campus:repair:execute') && String(repair.value?.repairerUserId) === String(session.user?.userId) && String(repair.value?.status) === '2')
async function loadAll() {
  await Promise.allSettled([load(), loadProfile()])
  if (repair.value) { form.repairPlan = repair.value.repairPlan || ''; form.repairCost = String(repair.value.repairCost ?? 0) }
}
onLoad(q => { id.value = q.id || ''; mode.value = q.mode === 'complete' ? 'complete' : 'progress'; loadAll() })
async function submit() {
  if (busy.value || finished.value || (!allowed.value && !recordId.value)) return
  submitError.value = ''
  if (!recordId.value) {
    if (!form.repairPlan.trim() || !form.content.trim()) { submitError.value = '请填写维修方案与处理说明'; return }
    submitError.value = costError(form.repairCost)
    if (submitError.value) return
    if (mode.value === 'complete' && !form.repairResult) { submitError.value = '请选择维修结果'; return }
  }
  busy.value = true
  try {
    if (!recordId.value) {
      const payload = { repairPlan: form.repairPlan.trim(), content: form.content.trim(), repairCost: form.repairCost }
      if (mode.value === 'complete') payload.repairResult = form.repairResult
      const res = await (mode.value === 'complete' ? completeRepair : saveProgress)(id.value, payload)
      recordId.value = res.data.recordId
    }
    if (mode.value === 'complete') await photoPicker.value.flush('REPAIR_RECORD', recordId.value)
    finished.value = true
    uni.redirectTo({ url: `/pages/repair/detail?id=${id.value}` })
  } catch (e) { submitError.value = recordId.value ? `反馈已保存，照片上传未完成：${e.message}` : e.message } finally { busy.value = false }
}
</script>
