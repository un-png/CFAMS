<template><view v-if="pageAllowed" class="page">
  <PageState v-if="!task" :loading="taskLoading" :error="taskError" @retry="loadAll" />
  <template v-if="task">
    <view class="hero"><view class="eyebrow">{{ task.taskNo }}</view><view class="title">{{ task.taskName }}</view><view class="subtitle">{{ label('inventory', task.status) }} · 截止 {{ dateText(task.endTime) }}</view></view>
    <view class="card"><view class="between"><text class="card-title">我的现场清单</text><text class="badge">{{ total }} 件</text></view><view class="muted">已提交 {{ task.checkedCount || 0 }} 件。未提交与疑似丢失分别记录。</view><view v-if="task.remark" class="notice">{{ task.remark }}</view></view>
    <button v-if="executable" class="primary" @click="go('scan/index', { mode: 'inventory', id })">扫码定位并盘点</button>
    <view class="notice">现场记录不会直接变更正式台账。位置变化、损坏可以同时登记；未找到资产时，请在对应明细中如实记录。</view>
    <view v-for="item in rows" :key="item.itemId" class="card" @click="go('inventory/record', { taskId: id, itemId: item.itemId })">
      <view class="between"><text class="code">{{ item.assetCode }}</text><text class="badge" :class="{ warm: item.reviewStatus === '2' }">{{ itemState(item) }}</text></view><view class="card-title">{{ item.assetName }}</view><view class="between"><text class="muted">{{ item.missingFlag === '1' ? '已记录疑似丢失' : item.checkedTime ? '现场结果已提交' : '等待现场核对' }}</text><text class="arrow">›</text></view>
    </view>
    <PageState :loading="loading" :error="error" :count="rows.length" empty="暂无分配给你的明细" @retry="refresh" />
    <ListEnd :count="rows.length" :total="total" :loading="loading" @more="load()" />
  </template>
</view><AccessState v-else :loading="accessLoading" :error="accessError" @retry="refreshAccess" /></template>
<script setup>
import AccessState from '../../components/AccessState.vue'
import { usePageAccess } from '../../composables/usePageAccess'
import { INVENTORY_EXECUTE } from '../../utils/access'
const { pageAllowed, accessLoading, accessError, refreshAccess } = usePageAccess([INVENTORY_EXECUTE])
import { ref, computed } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { getTask, listItems } from '../../api/inventory'
import { useDetail } from '../../composables/useDetail'
import { usePagedList } from '../../composables/usePagedList'
import { can, loadProfile } from '../../store/session'
import { label, dateText, go } from '../../utils/display'
import PageState from '../../components/PageState.vue'
import ListEnd from '../../components/ListEnd.vue'
const id = ref('')
const { data: task, loading: taskLoading, error: taskError, load: loadTask } = useDetail(() => getTask(id.value))
const { rows, total, loading, error, load, refresh } = usePagedList(query => listItems(id.value, query))
const executable = computed(() => can('campus:inventory:execute') && String(task.value?.status) === '1')
function itemState(item) { return String(item.reviewStatus) === '2' ? '退回重盘' : String(item.reviewStatus) === '1' ? '已复核' : item.checkedTime ? '待复核' : '未提交' }
async function loadAll() { await Promise.allSettled([loadTask(), refresh(), loadProfile()]) }
onLoad(q => id.value = q.id || '')
onShow(() => { if (id.value) loadAll() })
</script>
