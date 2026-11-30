<template><view v-if="pageAllowed" class="page">
  <view class="page-heading"><view class="eyebrow">REPAIR ARCHIVE</view><view class="title">我的报修</view></view>
  <view class="search"><input v-model="keyword" placeholder="搜索报修单、资产" confirm-type="search" @confirm="refresh" /><button class="small primary" @click="refresh">搜索</button></view>
  <OptionField v-model="status" label="处理状态" :options="statusOptions" @update:model-value="refresh" />
  <view v-for="row in rows" :key="row.repairId" class="card story-card" @click="go('repair/detail', { id: row.repairId })">
    <view class="between"><text class="code">{{ row.repairNo }}</text><text class="badge">{{ label('repair', row.status) }}</text></view><view class="card-title">{{ row.assetName }}</view><view class="muted">{{ row.faultDescription }}</view><view class="divider"></view><text class="muted">报修于 {{ dateText(row.reportTime) }}</text>
  </view>
  <PageState :loading="loading" :error="error" :count="rows.length" empty="暂无报修记录" hint="在资产详情中记录发现的问题" @retry="refresh" />
  <ListEnd :count="rows.length" :total="total" :loading="loading" @more="load()" />
</view><AccessState v-else :loading="accessLoading" :error="accessError" @retry="refreshAccess" /></template>
<script setup>
import AccessState from '../../components/AccessState.vue'
import { usePageAccess } from '../../composables/usePageAccess'
import { APP_USE } from '../../utils/access'
const { pageAllowed, accessLoading, accessError, refreshAccess } = usePageAccess([APP_USE])
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { listRepairs } from '../../api/repair'
import { usePagedList } from '../../composables/usePagedList'
import { go, label, dateText, states } from '../../utils/display'
import PageState from '../../components/PageState.vue'
import ListEnd from '../../components/ListEnd.vue'
import OptionField from '../../components/OptionField.vue'
const keyword = ref(''), status = ref('')
const statusOptions = [{ label: '全部', value: '' }, ...states.repair.map((label, i) => ({ label, value: String(i) }))]
const { rows, total, loading, error, load, refresh } = usePagedList(listRepairs, () => ({ keyword: keyword.value, status: status.value }))
onShow(refresh)
</script>
