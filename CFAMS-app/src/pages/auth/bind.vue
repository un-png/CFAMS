<template><view class="page">
  <view class="page-heading"><view class="eyebrow">CAMPUS IDENTITY</view><view class="title">绑定校园身份</view><view class="subtitle">请使用学校名册中的学工号与一次性绑定凭据。</view></view>
  <view class="card">
    <view class="field"><text class="label">学号 / 工号</text><input v-model="personNo" maxlength="64" placeholder="请输入学工号" /></view>
    <view class="field"><text class="label">一次性绑定凭据</text><input v-model="credential" password maxlength="128" placeholder="由学校管理员发放" /></view>
    <view v-if="error" class="error">{{ error }}</view>
    <button class="primary" :loading="busy" :disabled="busy" @click="submit">核验并绑定</button>
    <view class="notice">姓名、部门和任务权限由校园名册统一管理。凭据失效或身份不符时，请联系学校管理员。</view>
  </view>
</view></template>
<script setup>
import { ref } from 'vue'
import { bindIdentity } from '../../api/auth'
import { session, signIn, openHome } from '../../store/session'
const personNo = ref(''), credential = ref(''), error = ref(''), busy = ref(false)
async function submit() {
  if (busy.value) return
  error.value = ''
  if (!session.bindingTicket) { error.value = '绑定会话已失效，请返回微信登录页重新登录'; return }
  if (!personNo.value.trim() || !credential.value.trim()) { error.value = '请填写完整的学工号与绑定凭据'; return }
  busy.value = true
  try {
    const res = await bindIdentity({ bindTicket: session.bindingTicket, personNo: personNo.value.trim(), credential: credential.value.trim() })
    await signIn(res.data.token); session.bindingTicket = ''; credential.value = ''
    openHome()
  } catch (e) { error.value = e.message } finally { busy.value = false }
}
</script>
