import request from '@/utils/request'

const urls = {
  login: '/api/system/audit/logins',
  operation: '/api/system/audit/operations'
}

export function listAuditLogs (kind, params) {
  return request({ url: urls[kind], method: 'get', params })
}

export function getAuditLog (kind, id) {
  return request({ url: `${urls[kind]}/${id}`, method: 'get' })
}
