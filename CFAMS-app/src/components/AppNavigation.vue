<template>
  <view class="navigation-space"></view>
  <view class="app-navigation">
    <button v-for="item in items" :key="item.key" class="navigation-item"
      :class="{ active: active === item.key }" :aria-label="item.text" @click="navigate(item)">
      <image :src="`/static/tabs/${item.key}${active === item.key ? '-active' : ''}.png`" />
      <text>{{ item.text }}</text>
    </button>
  </view>
</template>
<script setup>
import { computed, onMounted } from 'vue'
import { session } from '../store/session'
import { appNavigation } from '../utils/access'
defineProps({ active: String })
const items = computed(() => appNavigation(session.permissions))
function navigate(item) { uni.switchTab({ url: item.url }) }
onMounted(() => { uni.hideTabBar({ animation: false, fail: () => {} }) })
</script>
<style scoped>
.navigation-space { height: calc(56px + env(safe-area-inset-bottom)); }
.app-navigation { position: fixed; bottom: 0; left: 50%; transform: translateX(-50%); width: 100%; max-width: 480px; z-index: 100; display: flex; background: rgba(255,253,248,.96); backdrop-filter: blur(16px); border-top: 1px solid rgba(36,33,31,.12); padding: 0 8px env(safe-area-inset-bottom); }
.navigation-item { flex: 1; min-width: 0; height: 56px; min-height: 56px; padding: 8px 4px; border-radius: 0; display: flex; flex-direction: column; justify-content: center; align-items: center; gap: 4px; font-size: 11px; line-height: 1.4; font-weight: 400; color: var(--color-muted); }
.navigation-item image { width: 20px; height: 20px; flex-shrink: 0; }
.navigation-item.active { color: var(--color-coral-dark); font-weight: 600; }
</style>
