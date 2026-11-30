<template>
  <view class="page login">
    <view class="masthead"><text class="masthead-brand">CFAMS.</text><text class="masthead-caption">CAMPUS ASSETS</text></view>
    <view class="login-heading"><view class="eyebrow">校园固定资产管理系统</view><view class="title">校园资产</view><view class="subtitle">登录校园账号</view></view>
    <view class="identity-sheet"><image src="/static/icons/id-card.png" mode="aspectFit" /><view><text class="label">校园身份认证</text><text class="muted">首次登录请准备学工号与学校发放的绑定凭据。</text></view></view>
    <view class="login-form">
      <view class="check-row" @click="agreed = !agreed"><checkbox :checked="agreed" color="#e97b61" /><text class="muted">我知晓登录将关联微信身份与校园账号，用于资产业务办理。</text></view>
      <!-- #ifdef MP-WEIXIN -->
      <button class="primary" :loading="loading" :disabled="loading || !agreed" @click="login">微信登录</button>
      <!-- #endif -->
      <!-- #ifndef MP-WEIXIN -->
      <view class="notice">请在微信小程序中打开并登录。当前 H5 / App 版本未接入微信开放平台授权，不能直接取得小程序登录凭据。</view>
      <!-- #endif -->
      <view v-if="error" class="error">{{ error }}</view>
    </view>
    <view v-if="devLogin" class="card">
      <text class="label">仅开发环境 · 已授权会话调试</text>
      <view class="muted">仅接受真实后端签发且已绑定账号的 token；校验个人资料后进入。不属于正式登录流程。</view>
      <input v-model="debugToken" password :maxlength="-1" placeholder="输入真实测试会话 token" />
      <button class="secondary" :loading="loading" :disabled="loading || !debugToken" @click="debugSignIn">校验调试会话</button>
    </view>
    <view class="footer-note">CFAMS / 校园固定资产管理系统</view>
  </view>
</template>
<script setup>
import { ref } from 'vue'
import { wxLogin } from '../../api/auth'
import { signIn, session, clearSession, openHome } from '../../store/session'
import { go } from '../../utils/display'
const agreed = ref(false), loading = ref(false), error = ref(''), debugToken = ref('')
const devLogin = import.meta.env.DEV && import.meta.env.VITE_ENABLE_DEBUG_SESSION === 'true'
async function finish(data) {
  if (data.bindRequired) {
    if (!data.bindTicket) throw new Error('未取得身份绑定凭据，请重新登录')
    session.bindingTicket = data.bindTicket
    go('auth/bind')
  } else { await signIn(data.token); openHome() }
}
async function login() {
  if (!agreed.value || loading.value) return
  loading.value = true; error.value = ''
  try {
    const result = await new Promise((resolve, reject) => uni.login({ provider: 'weixin', success: resolve, fail: () => reject(new Error('微信授权失败，请重试')) }))
    if (!result.code) throw new Error('微信未返回登录凭据')
    await finish((await wxLogin(result.code)).data)
  } catch (e) { error.value = e.message }
  finally { loading.value = false }
}
async function debugSignIn() {
  if (!devLogin || loading.value) return
  loading.value = true; error.value = ''
  try { await signIn(debugToken.value.trim()); debugToken.value = ''; openHome() }
  catch (e) { clearSession(); error.value = e.message }
  finally { loading.value = false }
}
</script>
<style scoped>
.login{padding-top:24px}.login-heading{padding:30px 0 32px}.login-heading .title{font-size:38px;margin:16px 0 12px}
.identity-sheet{display:flex;align-items:flex-start;gap:16px;border-top:1px solid var(--color-line);border-bottom:1px solid var(--color-line);padding:24px 0}
.identity-sheet image{width:40px;height:40px;flex-shrink:0}.identity-sheet .label{font-family:var(--font-serif);font-size:20px}
.login-form{padding:8px 0 24px}.login input{margin:16px 0}.login .check-row{margin:24px 0}.login checkbox{flex-shrink:0}
</style>
