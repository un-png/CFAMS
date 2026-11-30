import { request } from '../utils/request'
export const listRepairs = query => request('/app/repairs', 'GET', query)
export const listRepairTasks = query => request('/app/repair-tasks', 'GET', query)
export const getRepair = id => request(`/app/repairs/${id}`)
export const getRepairRecords = id => request(`/app/repairs/${id}/records`)
export const createRepair = data => request('/app/repairs', 'POST', data)
export const acceptRepair = id => request(`/app/repair-tasks/${id}/accept`, 'POST')
export const saveProgress = (id, data) => request(`/app/repair-tasks/${id}/progress`, 'POST', data)
export const completeRepair = (id, data) => request(`/app/repair-tasks/${id}/complete`, 'POST', data)
