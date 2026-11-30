import { request } from '../utils/request'
export const listMessages = query => request('/app/messages', 'GET', query)
export const getMessage = id => request(`/app/messages/${id}`)
export const readMessage = id => request('/app/messages/read', 'PUT', [id])
