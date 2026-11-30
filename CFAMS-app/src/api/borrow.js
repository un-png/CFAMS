import { request } from '../utils/request'
export const listBorrows = query => request('/app/borrows', 'GET', query)
export const getBorrow = id => request(`/app/borrows/${id}`)
export const createBorrow = data => request('/app/borrows', 'POST', data)
export const getHandovers = id => request(`/app/borrows/${id}/handovers`)
export const registerPickup = (id, data) => request(`/app/borrows/${id}/pickup`, 'POST', data)
export const requestReturn = (id, data) => request(`/app/borrows/${id}/return`, 'POST', data)
