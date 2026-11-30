<template>
  <view v-if="count" class="end"><button v-if="count < total" class="small outline" :disabled="loading" @click="$emit('more')">{{ loading ? '加载中…' : '加载更多' }}</button><text v-else>已显示全部 {{ total }} 条</text></view>
</template>
<script setup>
defineProps({ count: Number, total: Number, loading: Boolean })
defineEmits(['more'])
</script>
<style scoped>.end{text-align:center;color:var(--color-muted);font-size:11px;margin:24px 0}.end button{display:inline-block;min-width:120px}</style>
