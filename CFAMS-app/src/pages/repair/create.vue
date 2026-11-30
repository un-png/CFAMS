<template><view v-if="pageAllowed" class="page">
  <view class="page-heading"><view class="eyebrow">REPAIR REQUEST</view><view class="title">故障报修</view></view>
  <PageState v-if="!asset" :loading="loading" :error="error" @retry="load" />
  <template v-if="asset">
    <view class="card"><view class="code">{{ asset.assetCode }}</view><view class="card-title">{{ asset.assetName }}</view><text class="muted">{{ asset.locationName }}</text></view>
    <view v-if="createdId" class="notice">报修单已创建。请完成照片上传，无需重复提交报修。</view>
    <OptionField v-model="form.faultType" label="故障类型" required :options="faultTypes" :disabled="!!createdId" />
    <view v-if="optionError" class="error">{{ optionError }}<button @click="loadOptions">重试故障类型</button></view>
    <view class="field"><text class="label">故障描述 *</text><textarea v-model="form.faultDescription" :disabled="!!createdId" maxlength="2000" placeholder="描述故障现象与使用情况" /></view>
    <DateTimeField v-if="!createdId" v-model="form.faultTime" label="故障发生时间" />
    <view class="field"><text class="label">故障发生地点 *</text><input v-model="form.faultLocation" :disabled="!!createdId" maxlength="200" placeholder="例如：实验楼 302 教室" /></view>
    <PhotoPicker ref="photoPicker" v-model="photos" :disabled="busy" label="故障照片" />
    <view v-if="submitError" class="error">{{ submitError }}</view>
    <button class="primary" :loading="busy" :disabled="busy || finished" @click="submit">{{ createdId ? '继续上传照片并完成' : '提交报修' }}</button>
  </template>
</view><AccessState v-else :loading="accessLoading" :error="accessError" @retry="refreshAccess" /></template>
<script setup>
import AccessState from '../../components/AccessState.vue'
import { usePageAccess } from '../../composables/usePageAccess'
import { APP_USE } from '../../utils/access'
const { pageAllowed, accessLoading, accessError, refreshAccess } = usePageAccess([APP_USE])
import { reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getAsset, getOptions } from '../../api/assets'
import { createRepair } from '../../api/repair'
import { useDetail } from '../../composables/useDetail'
import PageState from '../../components/PageState.vue'
import OptionField from '../../components/OptionField.vue'
import DateTimeField from '../../components/DateTimeField.vue'
import PhotoPicker from '../../components/PhotoPicker.vue'
const form = reactive({ assetId: '', faultType: '', faultDescription: '', faultTime: '', faultLocation: '' })
const photos = ref([]), photoPicker = ref(null), faultTypes = ref([]), optionError = ref(''), submitError = ref(''), busy = ref(false), createdId = ref(null), finished = ref(false)
const { data: asset, loading, error, load } = useDetail(() => getAsset(form.assetId))
async function loadOptions() { optionError.value = ''; try { faultTypes.value = (await getOptions()).data.faultTypes } catch (e) { optionError.value = e.message } }
onLoad(q => { form.assetId = q.assetId || ''; load(); loadOptions() })
async function submit() {
  if (busy.value || finished.value) return
  submitError.value = ''
  if (!createdId.value) {
    if (!form.faultType || !form.faultDescription.trim() || !form.faultLocation.trim() || !form.faultTime) { submitError.value = '请填写故障类型、描述、发生时间和地点'; return }
    const time = new Date(form.faultTime.replace(/-/g, '/')).getTime()
    if (!Number.isFinite(time) || time > Date.now()) { submitError.value = '故障时间必须有效且不晚于当前时间'; return }
  }
  busy.value = true
  try {
    if (!createdId.value) createdId.value = (await createRepair({ ...form, faultDescription: form.faultDescription.trim(), faultLocation: form.faultLocation.trim() })).data.repairId
    await photoPicker.value.flush('REPAIR', createdId.value)
    finished.value = true
    uni.redirectTo({ url: `/pages/repair/detail?id=${createdId.value}` })
  } catch (e) { submitError.value = createdId.value ? `报修已创建，照片尚未全部上传：${e.message}` : e.message }
  finally { busy.value = false }
}
</script>
