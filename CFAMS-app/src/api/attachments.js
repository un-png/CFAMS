import { request, upload } from '../utils/request'
export const listAttachments = (bizType, bizId) => request('/app/attachments', 'GET', { bizType, bizId })
export const getAttachmentUrl = id => request(`/app/attachments/${id}/url`)
export const uploadAttachment = (bizType, bizId, filePath) => upload('/app/attachments', filePath, { bizType, bizId })
