import { request } from '../utils/request'
export const listAssets = query => request('/app/assets', 'GET', query)
export const getAsset = id => request(`/app/assets/${encodeURIComponent(id)}`)
export const resolveAsset = token => request('/app/assets/scan', 'GET', { token })
export const getOptions = () => request('/app/options')
