<template><view v-if="pageAllowed" class="page">
  <view class="masthead"><text class="masthead-brand">校园消息</text><text class="masthead-caption">CAMPUS INBOX</text></view>
  <view class="page-heading"><view class="eyebrow">NOTIFICATIONS</view><view class="title">我的消息</view></view>
  <view class="chips"><button class="chip" :class="{ active: readStatus === '' }" @click="filter('')">全部消息</button><button class="chip" :class="{ active: readStatus === '0' }" @click="filter('0')">未读消息</button></view>
  <view v-for="message in rows" :key="message.messageId" class="card story-card" role="button" tabindex="0" @keydown.enter="go('messages/detail', { id: message.messageId })" @click="go('messages/detail', { id: message.messageId })">
    <view class="between"><view class="card-title"><text v-if="String(message.readFlag) === '0'" class="dot"></text>{{ message.title }}</view><text class="arrow">›</text></view>
    <view class="muted preview">{{ message.content }}</view><view class="between"><text class="code">{{ dateText(message.createTime) }}</text><text class="badge">{{ String(message.readFlag) === '0' ? '未读' : '已读' }}</text></view>
  </view>
  <PageState :loading="loading" :error="error" :count="rows.length" empty="消息都在这里，暂时没有新动态" hint="业务状态更新后可下拉刷新" @retry="refresh" />
  <ListEnd :count="rows.length" :total="total" :loading="loading" @more="load()" />
  <AppNavigation active="messages" />
</view><AccessState v-else :loading="accessLoading" :error="accessError" @retry="refreshAccess" /></template>
<script setup>
import AccessState from '../../components/AccessState.vue'
import { usePageAccess } from '../../composables/usePageAccess'
const { pageAllowed, accessLoading, accessError, refreshAccess } = usePageAccess()
import AppNavigation from '../../components/AppNavigation.vue'
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { listMessages } from '../../api/messages'
import { usePagedList } from '../../composables/usePagedList'
import { go, dateText } from '../../utils/display'
import PageState from '../../components/PageState.vue'
import ListEnd from '../../components/ListEnd.vue'
const readStatus = ref('')
const { rows, total, loading, error, load, refresh } = usePagedList(listMessages, () => ({ readStatus: readStatus.value }))
function filter(value) { readStatus.value = value; refresh() }
onShow(refresh)
</script>
<style scoped>.dot{display:inline-block;width:6px;height:6px;background:var(--color-coral);border-radius:50%;margin-right:8px;vertical-align:middle}.preview{display:-webkit-box;-webkit-line-clamp:3;-webkit-box-orient:vertical;overflow:hidden;margin-bottom:12px}</style>
