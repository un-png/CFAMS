import { ref } from 'vue'
import { onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import { getToken } from '../utils/session-token'

export function usePagedList(fetcher, query = () => ({})) {
  const rows = ref([]), total = ref(0), loading = ref(false), error = ref(''), page = ref(0)
  let revision = 0
  async function load(reset = false) {
    if (!getToken()) { rows.value = []; error.value = '请先登录校园账号'; uni.stopPullDownRefresh(); return }
    if (loading.value && !reset) return
    if (!reset && page.value && rows.value.length >= total.value) return
    const current = ++revision
    const nextPage = reset ? 1 : page.value + 1
    loading.value = true
    error.value = ''
    if (reset) { rows.value = []; page.value = 0; total.value = 0 }
    try {
      const res = await fetcher({ ...query(), pageNum: nextPage, pageSize: 12 })
      if (current !== revision) return
      if (!Array.isArray(res.rows) || !Number.isFinite(Number(res.total))) throw new Error('列表响应格式异常')
      rows.value = reset ? res.rows : [...rows.value, ...res.rows]
      total.value = Number(res.total)
      page.value = nextPage
    } catch (e) { if (current === revision) error.value = e.message }
    finally { if (current === revision) loading.value = false; uni.stopPullDownRefresh() }
  }
  const refresh = () => load(true)
  onPullDownRefresh(refresh)
  onReachBottom(() => load())
  return { rows, total, loading, error, load, refresh }
}
