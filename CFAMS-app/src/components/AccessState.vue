<template>
  <view class="page access-state">
    <view class="card-title">{{ loading ? '正在加载账号权限' : error || '当前账号未获此功能授权' }}</view>
    <template v-if="!loading">
      <button class="primary" @click="home">{{ session.token ? '返回首页' : '登录校园账号' }}</button>
      <button v-if="error && session.token" class="outline" @click="$emit('retry')">重新加载</button>
    </template>
  </view>
</template>
<script setup>
import { session, openHome } from '../store/session'
defineProps({ loading: Boolean, error: String })
defineEmits(['retry'])
const home = () => session.token ? openHome() : uni.navigateTo({ url: '/pages/auth/login' })
</script>
<style scoped>.access-state{padding-top:64px;text-align:center}.access-state button{margin:16px auto 0;max-width:260px}</style>
