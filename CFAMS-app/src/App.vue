<script setup>
import { onLaunch, onShow } from '@dcloudio/uni-app'
import { restoreSession, loadProfile, session } from './store/session'
onLaunch(restoreSession)
onShow(() => {
  uni.hideTabBar({ animation: false, fail: () => {} })
  if (session.token) loadProfile().catch(() => {})
})
</script>
<style>
@import './styles/theme.css';
</style>
