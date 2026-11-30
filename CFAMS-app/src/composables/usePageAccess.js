import { computed, ref, unref } from 'vue'
import { onHide, onShow } from '@dcloudio/uni-app'
import { can, loadProfile, openHome, session } from '../store/session'
import { getToken } from '../utils/session-token'

// 每次进入页面都刷新授权，直接链接和返回旧页面也需要通过检查。
export function usePageAccess(required = [], { redirectHome = false } = {}) {
  const accessLoading = ref(true), accessError = ref(''), checked = ref(false)
  let revision = 0
  const pageAllowed = computed(() => checked.value && !!session.user &&
    can('campus:app:login') && (!unref(required).length || unref(required).some(can)))
  async function refreshAccess() {
    const current = ++revision
    checked.value = false
    accessLoading.value = true
    accessError.value = ''
    try {
      if (!getToken()) throw new Error('请先登录校园账号')
      await loadProfile()
      if (current !== revision) return
      checked.value = true
      if (!pageAllowed.value && redirectHome) openHome()
    } catch (error) {
      if (current === revision) accessError.value = error.message
    } finally {
      if (current === revision) accessLoading.value = false
    }
  }
  onShow(() => {
    uni.hideTabBar({ animation: false, fail: () => {} })
    refreshAccess()
  })
  onHide(() => { revision++; checked.value = false })
  return { pageAllowed, accessLoading, accessError, refreshAccess }
}
