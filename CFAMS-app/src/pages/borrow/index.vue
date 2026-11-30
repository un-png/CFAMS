<template><view v-if="pageAllowed" class="page">
  <view class="page-heading"><view class="eyebrow">BORROWING ARCHIVE</view><view class="title">我的借用</view></view>
  <view class="search"><input v-model="keyword" placeholder="搜索单号、资产" confirm-type="search" @confirm="refresh" /><button class="small primary" @click="refresh">搜索</button></view>
  <scroll-view scroll-x><view class="tabs"><button v-for="tab in tabs" :key="tab.value" class="chip" :class="{ active: status === tab.value }" @click="filter(tab.value)">{{ tab.label }}</button></view></scroll-view>
  <view v-for="row in rows" :key="row.borrowId" class="card story-card" @click="go('borrow/detail', { id: row.borrowId })">
    <view class="between"><view class="code">{{ row.borrowNo }}</view><text class="badge">{{ label('borrow', row.status) }}</text></view>
    <view class="card-title">{{ row.assetName }}</view><view class="muted">{{ row.purpose }}</view>
    <view class="divider"></view><view class="between"><text class="muted">预计归还 {{ dateText(row.plannedEndTime) }}</text><text class="arrow">›</text></view>
  </view>
  <PageState :loading="loading" :error="error" :count="rows.length" empty="暂无借用记录" hint="在资产详情中发起第一次借用" @retry="refresh" />
  <ListEnd :count="rows.length" :total="total" :loading="loading" @more="load()" />
</view><AccessState v-else :loading="accessLoading" :error="accessError" @retry="refreshAccess" /></template>
<script setup>
import AccessState from '../../components/AccessState.vue'
import { usePageAccess } from '../../composables/usePageAccess'
import { APP_USE } from '../../utils/access'
const { pageAllowed, accessLoading, accessError, refreshAccess } = usePageAccess([APP_USE])
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { listBorrows } from '../../api/borrow'
import { usePagedList } from '../../composables/usePagedList'
import { go, label, dateText, states } from '../../utils/display'
import PageState from '../../components/PageState.vue'
import ListEnd from '../../components/ListEnd.vue'
const status = ref(''), keyword = ref('')
const tabs = [{ value: '', label: '全部' }, ...states.borrow.map((label, i) => ({ value: String(i), label }))]
const { rows, total, loading, error, load, refresh } = usePagedList(listBorrows, () => ({ status: status.value, keyword: keyword.value }))
function filter(value) { status.value = value; refresh() }
onShow(refresh)
</script>
<style scoped>.tabs{display:flex;gap:0;white-space:nowrap;border-bottom:1px solid var(--color-line);margin-bottom:8px}.tabs button{flex-shrink:0;white-space:nowrap}</style>
