<template><view v-if="pageAllowed" class="page">
  <view class="page-heading"><view class="eyebrow">BORROWING REQUEST</view><view class="title">借用申请</view></view>
  <PageState v-if="!asset" :loading="loading" :error="error" @retry="load" />
  <template v-if="asset">
    <view class="card"><view class="code">{{ asset.assetCode }}</view><view class="card-title">{{ asset.assetName }}</view><text class="muted">{{ asset.locationName }}</text></view>
    <view class="field"><text class="label">借用用途<text class="required">*</text></text><textarea v-model="form.purpose" maxlength="500" placeholder="例如：课程实验、教学展示，请具体说明用途" /></view>
    <DateTimeField v-model="form.plannedStartTime" label="预计领取时间" />
    <DateTimeField v-model="form.plannedEndTime" label="预计归还时间" />
    <view class="notice">提交后由资产管理员审核。审核通过后凭本人电子凭证办理实物交接。</view>
    <view v-if="submitError" class="error">{{ submitError }}</view>
    <button class="primary" :loading="busy" :disabled="busy || submitted" @click="submit">提交借用申请</button>
  </template>
</view><AccessState v-else :loading="accessLoading" :error="accessError" @retry="refreshAccess" /></template>
<script setup>
import AccessState from '../../components/AccessState.vue'
import { usePageAccess } from '../../composables/usePageAccess'
import { APP_USE } from '../../utils/access'
const { pageAllowed, accessLoading, accessError, refreshAccess } = usePageAccess([APP_USE])
import { reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getAsset } from '../../api/assets'
import { createBorrow } from '../../api/borrow'
import { useDetail } from '../../composables/useDetail'
import { borrowError } from '../../utils/validation'
import PageState from '../../components/PageState.vue'
import DateTimeField from '../../components/DateTimeField.vue'
const form = reactive({ assetId: '', purpose: '', plannedStartTime: '', plannedEndTime: '' })
const busy = ref(false), submitted = ref(false), submitError = ref('')
const { data: asset, loading, error, load } = useDetail(() => getAsset(form.assetId))
onLoad(q => { form.assetId = q.assetId || ''; load() })
async function submit() {
  if (busy.value || submitted.value) return
  submitError.value = borrowError(form)
  if (submitError.value) return
  busy.value = true
  try {
    const res = await createBorrow({ ...form, purpose: form.purpose.trim() })
    submitted.value = true
    uni.redirectTo({ url: `/pages/borrow/detail?id=${res.data.borrowId}` })
  } catch (e) { submitError.value = e.message } finally { busy.value = false }
}
</script>
