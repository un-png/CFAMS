import { getToken, removeToken } from './session-token'
import { cleanQuery } from './query'

export function baseURL() {
  let url = import.meta.env.VITE_DEVICE_API_BASE_URL
  // #ifdef H5
  url = import.meta.env.VITE_API_BASE_URL
  // #endif
  if (!url) throw new Error('尚未配置服务地址，请联系管理员')
  return url.replace(/\/$/, '')
}

export function decodeResponse(status, body) {
  if (status === 401 || body?.code === 401) {
    removeToken()
    uni.$emit('session-expired')
    throw new Error('登录已失效，请重新登录')
  }
  if (status < 200 || status >= 300) throw new Error(body?.msg || `服务请求失败（${status}）`)
  if (!body || typeof body !== 'object' || typeof body.code !== 'number') throw new Error('服务响应格式异常，请稍后重试')
  if (body.code !== 200) throw new Error(body.msg || '操作未完成，请稍后重试')
  return body
}

// 页面 → api/<业务> → uni.request → /app/...；业务模块不直接拼装请求。
export function request(path, method = 'GET', data, { anonymous = false } = {}) {
  return new Promise((resolve, reject) => {
    const token = getToken()
    if (!anonymous && !token) return reject(new Error('请先登录校园账号'))
    uni.request({
      url: baseURL() + path, method, data: method === 'GET' ? cleanQuery(data) : data, timeout: 15000,
      header: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
      success: res => { try { resolve(decodeResponse(res.statusCode, res.data)) } catch (error) { reject(error) } },
      fail: () => reject(new Error('连接服务失败，请检查网络后重试'))
    })
  })
}

export function upload(path, filePath, formData) {
  return new Promise((resolve, reject) => {
    if (!getToken()) return reject(new Error('请先登录校园账号'))
    uni.uploadFile({
      url: baseURL() + path, filePath, name: 'file', formData, timeout: 60000,
      header: { Authorization: `Bearer ${getToken()}` },
      success: res => {
        try { resolve(decodeResponse(res.statusCode, JSON.parse(res.data))) }
        catch (error) { reject(error instanceof SyntaxError ? new Error('上传响应异常，请重试') : error) }
      },
      fail: () => reject(new Error('照片上传失败，请检查网络后重试'))
    })
  })
}
