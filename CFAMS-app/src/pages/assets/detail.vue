<template><view v-if="pageAllowed" class="page">
  <PageState v-if="!asset" :loading="loading" :error="error" :count="0" @retry="load" />
  <template v-if="asset">
    <view class="hero"><view class="eyebrow">{{ asset.assetCode }}</view><view class="title">{{ asset.assetName }}</view><view class="subtitle">{{ asset.categoryName || '校园固定资产' }}</view></view>
    <view class="card"><view class="between"><text class="card-title">资产档案</text><text class="badge">{{ label('asset', asset.assetStatus) }}</text></view>
      <view v-for="field in fields" :key="field.key" class="kv"><text class="key">{{ field.title }}</text><text class="value">{{ show(asset[field.key]) }}</text></view>
      <view class="kv"><text class="key">完好情况</text><text>{{ label('condition', asset.conditionStatus) }}</text></view>
    </view>
    <AttachmentGallery biz-type="ASSET" :biz-id="asset.assetId" />
    <view class="notice">开放借用不代表当前可交付；实际可用时段和领取条件由管理员核验。</view>
    <view v-if="can(APP_USE)" class="actions"><button v-if="asset.assetStatus !== '3'" class="secondary" @click="go('repair/create', { assetId: asset.assetId })">故障报修</button><button v-if="asset.borrowEnabled === '1' && asset.assetStatus !== '3'" class="primary" @click="go('borrow/apply', { assetId: asset.assetId })">申请借用</button></view>
  </template>
</view><AccessState v-else :loading="accessLoading" :error="accessError" @retry="refreshAccess" /></template>
<script setup>
import AccessState from '../../components/AccessState.vue'
import { usePageAccess } from '../../composables/usePageAccess'
import { APP_USE, BUSINESS_PERMISSIONS } from '../../utils/access'
import { can } from '../../store/session'
const { pageAllowed, accessLoading, accessError, refreshAccess } = usePageAccess(BUSINESS_PERMISSIONS)
import { ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { getAsset } from '../../api/assets'
import { useDetail } from '../../composables/useDetail'
import { go, label, show } from '../../utils/display'
import PageState from '../../components/PageState.vue'
import AttachmentGallery from '../../components/AttachmentGallery.vue'
const id = ref('')
const { data: asset, loading, error, load } = useDetail(() => getAsset(id.value))
const fields = [{ key: 'specification', title: '品牌 / 规格' }, { key: 'locationName', title: '登记场所' }, { key: 'deptName', title: '所属部门' }, { key: 'keeperName', title: '责任人' }, { key: 'remark', title: '补充说明' }]
onLoad(q => id.value = q.id || '')
onShow(() => { if (id.value) load() })
</script>
