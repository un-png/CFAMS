import { request } from '../utils/request'
export const listTasks = query => request('/app/inventory-tasks', 'GET', query)
export const getTask = id => request(`/app/inventory-tasks/${id}`)
export const listItems = (id, query) => request(`/app/inventory-tasks/${id}/items`, 'GET', query)
export const saveItem = (itemId, data) => request(`/app/inventory-items/${itemId}`, 'PUT', data)
export const submitItem = itemId => request(`/app/inventory-items/${itemId}/submit`, 'POST')
// 契约没有明细详情路由；按服务端分页寻找本人明细，不能假造接口。
export async function findItem(taskId, itemId, assetId) {
  let pageNum = 1
  while (true) {
    const res = await listItems(taskId, { pageNum, pageSize: 100 })
    const item = res.rows.find(row => itemId ? String(row.itemId) === String(itemId) : String(row.assetId) === String(assetId))
    if (item) return { code: 200, data: item }
    if (!res.rows.length || pageNum * 100 >= res.total) throw new Error('该资产不在分配给你的盘点清单内')
    pageNum++
  }
}
