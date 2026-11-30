<template><view v-if="pageAllowed" class="page">
  <view class="masthead"><text class="masthead-brand">校园资产</text><text class="masthead-caption">CFAMS / CAMPUS ASSETS</text></view>
  <view class="page-heading"><view class="eyebrow">ASSET DIRECTORY</view><view class="title">资产目录</view></view>
  <button class="scan-entry" @click="scan"><image class="scan-icon" src="/static/icons/scan-line.png" mode="aspectFit" /><view class="grow"><text class="scan-title">扫码识别资产</text><text class="scan-subtitle">资产标签 · 信息查询</text></view><image class="icon" src="/static/icons/arrow-up-right.png" mode="aspectFit" /></button>
  <scroll-view scroll-x class="feature-strip"><view class="feature-track">
    <button class="feature-item" @click="go('borrow/index')"><view><text class="eyebrow">BORROWINGS</text><text class="feature-name">我的借用</text></view><image class="icon" src="/static/icons/arrow-up-right.png" mode="aspectFit" /></button>
    <button class="feature-item gold" @click="go('repair/index')"><view><text class="eyebrow">REPAIR RECORDS</text><text class="feature-name">我的报修</text></view><image class="icon" src="/static/icons/arrow-up-right.png" mode="aspectFit" /></button>
  </view></scroll-view>
  <view class="search"><image class="icon" src="/static/icons/search.png" mode="aspectFit" /><input v-model="keyword" confirm-type="search" placeholder="搜索名称或资产编号" @confirm="refresh" /><button class="small" @click="refresh">搜索</button></view>
  <view class="section-heading"><text class="section-title">全部资产<text v-if="!loading && !error" class="result-count">{{ total }}</text></text><button class="small icon-text filter-button" @click="filterOpen = !filterOpen"><image class="icon" src="/static/icons/sliders-horizontal.png" mode="aspectFit" />{{ filterOpen ? '收起' : '筛选' }}</button></view>
  <view v-if="filterOpen" class="filter-panel">
    <OptionField v-model="filters.categoryId" label="资产类别" :options="categoryOptions" />
    <OptionField v-model="filters.locationId" label="所在场所" :options="locationOptions" />
    <OptionField v-model="filters.assetStatus" label="资产状态" :options="statusOptions" />
    <OptionField v-model="filters.conditionStatus" label="完好情况" :options="conditionOptions" />
    <view v-if="optionError" class="error">{{ optionError }}<button class="small" @click="loadOptions">重试选项</button></view>
    <view class="actions"><button class="secondary" @click="reset">重置</button><button class="primary" @click="refresh">应用筛选</button></view>
  </view>
  <view v-for="asset in rows" :key="asset.assetId" class="card story-card asset-card" role="button" tabindex="0" @keydown.enter="go('assets/detail', { id: asset.assetId })" @click="go('assets/detail', { id: asset.assetId })">
    <view class="between asset-meta"><text class="eyebrow">{{ asset.categoryName || '校园资产' }}</text><text class="badge" :class="{ warm: asset.assetStatus === '1' || asset.assetStatus === '2', bad: asset.assetStatus === '3' }">{{ label('asset', asset.assetStatus) }}</text></view>
    <view class="row asset-body"><view class="grow"><view class="card-title">{{ asset.assetName }}</view><view class="code">{{ asset.assetCode }}</view></view><AssetThumbnail :asset-id="asset.assetId" :name="asset.assetName" /></view>
    <view class="between asset-location"><text class="muted">{{ asset.locationName || '未登记场所' }}</text><image class="icon" src="/static/icons/arrow-up-right.png" mode="aspectFit" /></view>
  </view>
  <PageState :loading="loading" :error="error" :count="rows.length" empty="没有找到匹配资产" hint="试试其他关键词或筛选条件" @retry="refresh" />
  <ListEnd :count="rows.length" :total="total" :loading="loading" @more="load()" />
  <AppNavigation active="assets" />
</view><AccessState v-else :loading="accessLoading" :error="accessError" @retry="refreshAccess" /></template>
<script setup>
import AccessState from '../../components/AccessState.vue'
import { usePageAccess } from '../../composables/usePageAccess'
import { APP_USE } from '../../utils/access'
const { pageAllowed, accessLoading, accessError, refreshAccess } = usePageAccess([APP_USE], { redirectHome: true })
import AppNavigation from '../../components/AppNavigation.vue'
import AssetThumbnail from '../../components/AssetThumbnail.vue'
import { reactive, ref, computed } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { listAssets, getOptions } from '../../api/assets'
import { usePagedList } from '../../composables/usePagedList'
import { requireLogin } from '../../store/session'
import { getToken } from '../../utils/session-token'
import { go, label, states } from '../../utils/display'
import PageState from '../../components/PageState.vue'
import ListEnd from '../../components/ListEnd.vue'
import OptionField from '../../components/OptionField.vue'
const keyword = ref(''), filterOpen = ref(false), optionError = ref(''), options = ref({})
const filters = reactive({ categoryId: '', locationId: '', assetStatus: '', conditionStatus: '' })
const { rows, total, loading, error, refresh, load } = usePagedList(listAssets, () => ({ keyword: keyword.value.trim(), ...filters }))
const all = { label: '全部', value: '' }
const categoryOptions = computed(() => [all, ...(options.value.categories || [])])
const locationOptions = computed(() => [all, ...(options.value.locations || [])])
const statusOptions = [all, ...states.asset.map((label, value) => ({ label, value: String(value) }))]
const conditionOptions = [all, ...states.condition.map((label, value) => ({ label, value: String(value) }))]
async function loadOptions() { optionError.value = ''; try { options.value = (await getOptions()).data } catch (e) { optionError.value = e.message } }
function reset() { Object.keys(filters).forEach(k => filters[k] = ''); keyword.value = ''; refresh() }
function scan() { if (requireLogin()) go('scan/index') }
onShow(() => { refresh(); if (getToken()) loadOptions() })
</script>
<style scoped>
.scan-entry{display:flex;align-items:center;gap:16px;text-align:left;padding:18px 0;border-top:1px solid var(--color-line);border-bottom:1px solid var(--color-line);border-radius:0}
.scan-icon{width:36px;height:36px;flex-shrink:0}.scan-title{display:block;font-family:var(--font-serif);font-size:20px}.scan-subtitle{display:block;font-size:11px;color:var(--color-muted);margin-top:5px}
.result-count{font-family:var(--font-sans);font-size:11px;font-weight:400;margin-left:10px;color:var(--color-muted)}.filter-button{padding:8px 0 8px 12px;color:var(--color-muted)}
.filter-panel{border-bottom:1px solid var(--color-line);padding:0 0 24px}.asset-body{align-items:flex-start;margin-top:14px}.asset-body .card-title{margin-top:0}.asset-location{margin-top:12px}.asset-meta{min-height:25px}
</style>
