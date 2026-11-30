import { request } from '../utils/request'
export const wxLogin = code => request('/app/auth/login', 'POST', { code }, { anonymous: true })
export const bindIdentity = data => request('/app/auth/bind', 'POST', data, { anonymous: true })
export const getProfile = () => request('/app/profile')
export const updateProfile = data => request('/app/profile', 'PUT', data)
export const getTodos = () => request('/app/profile/todos')
export const logout = () => request('/app/auth/logout', 'POST')
