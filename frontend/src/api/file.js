import request from './request'

/** 上传附件（任意已登录角色）：返回 { fileName, fileUrl, fileSize, fileType } */
export function uploadFile(file) {
  const form = new FormData()
  form.append('file', file)
  return request.post('/files/upload', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 60000,
  })
}