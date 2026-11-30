import { ref } from 'vue'
export function useDetail(fetcher) {
  const data = ref(null), loading = ref(false), error = ref('')
  async function load() {
    loading.value = true
    error.value = ''
    try {
      const res = await fetcher()
      if (!res.data) throw new Error('记录不存在或无权查看')
      data.value = res.data
    } catch (e) { data.value = null; error.value = e.message }
    finally { loading.value = false }
  }
  return { data, loading, error, load }
}
