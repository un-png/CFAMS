<template><view v-if="pageAllowed" class="page">
  <view class="page-heading"><view class="eyebrow">CONTACT DETAILS</view><view class="title">联系方式</view></view>
  <view v-if="loadError" class="error">{{ loadError }}<button class="small" @click="load">重试</button></view>
  <template v-if="ready">
    <view class="field"><text class="label">手机号</text><input v-model="form.phonenumber" type="text" maxlength="11" placeholder="用于校园业务联系" /></view>
    <view class="field"><text class="label">电子邮箱</text><input v-model="form.email" maxlength="50" placeholder="请输入电子邮箱" /></view>
    <view v-if="error" class="error">{{ error }}</view>
    <button class="primary" :loading="busy" :disabled="busy" @click="save">保存联系方式</button>
  </template><view class="notice">这里只能修改本人联系方式，不会更改校园身份或操作权限。</view>
</view><AccessState v-else :loading="accessLoading" :error="accessError" @retry="refreshAccess" /></template>
<script setup>
import AccessState from '../../components/AccessState.vue'
import { usePageAccess } from '../../composables/usePageAccess'
const { pageAllowed, accessLoading, accessError, refreshAccess } = usePageAccess()
import { reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { updateProfile } from '../../api/auth'
import { loadProfile, session } from '../../store/session'
import { notify } from '../../utils/display'
const form = reactive({ phonenumber: '', email: '' }), busy = ref(false), ready = ref(false), error = ref(''), loadError = ref('')
async function load() {
  loadError.value = ''
  try { await loadProfile(); Object.assign(form, { phonenumber: session.user.phonenumber || '', email: session.user.email || '' }); ready.value = true }
  catch (e) { loadError.value = e.message; ready.value = false }
}
async function save() {
  if (busy.value) return
  error.value = ''
  const payload = { phonenumber: form.phonenumber.trim(), email: form.email.trim() }
  if (!/^[0-9+ -]{0,11}$/.test(payload.phonenumber)) { error.value = '联系电话最多 11 位，仅可包含数字、加号、空格或短横线'; return }
  if (payload.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(payload.email)) { error.value = '请输入有效的电子邮箱'; return }
  busy.value = true
  try { await updateProfile(payload); await loadProfile(); notify('联系方式已保存') }
  catch (e) { error.value = e.message } finally { busy.value = false }
}
onLoad(load)
</script>
