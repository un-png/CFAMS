<template>
  <view v-if="loading && !count" class="state"><image class="state-icon loading-icon" src="/static/icons/rotate-cw.png" mode="aspectFit" /><text>正在加载…</text></view>
  <view v-else-if="error" class="state">
    <image class="state-icon" src="/static/icons/circle-alert.png" mode="aspectFit" /><view class="state-title">暂时无法加载</view><view class="muted">{{ error }}</view>
    <button class="small secondary" @click="$emit('retry')">重新加载</button>
    <button v-if="!session.token" class="small primary" @click="go('auth/login')">前往登录</button>
  </view>
  <view v-else-if="!count" class="state"><image class="state-icon" src="/static/icons/inbox.png" mode="aspectFit" /><view class="state-title">{{ empty }}</view><view class="muted">{{ hint }}</view></view>
</template>
<script setup>
import { session } from '../store/session'
import { go } from '../utils/display'
defineProps({ loading: Boolean, error: String, count: { type: Number, default: 0 }, empty: { type: String, default: '这里还没有记录' }, hint: { type: String, default: '新的记录会显示在这里' } })
defineEmits(['retry'])
</script>
<style scoped>
.state{text-align:center;padding:40px 16px;color:var(--color-muted)}.state-icon{display:block;width:32px;height:32px;margin:0 auto 16px;opacity:.65}.state-title{font-family:var(--font-serif);font-size:20px;color:var(--color-ink);margin-bottom:8px}.state button{margin:16px auto 0;max-width:200px}
.loading-icon{animation:turn 1.5s linear infinite}@keyframes turn{to{transform:rotate(360deg)}}@media(prefers-reduced-motion:reduce){.loading-icon{animation:none}}
</style>
