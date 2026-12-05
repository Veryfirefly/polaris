import request from '@/utils/request'

const systemApi = {
  users: '/api/system/users',
  roles: '/api/system/roles',
  permissions: '/api/system/permissions'
}

// ========== 用户管理 ==========
export function listUsers (params) {
  return request({ url: systemApi.users, method: 'get', params })
}

export function getUser (userId) {
  return request({ url: `${systemApi.users}/${userId}`, method: 'get' })
}

export function createUser (data) {
  return request({ url: systemApi.users, method: 'post', data })
}

export function updateUser (userId, data) {
  return request({ url: `${systemApi.users}/${userId}`, method: 'put', data })
}

export function changeUserStatus (userId, status) {
  return request({ url: `${systemApi.users}/${userId}/status`, method: 'put', data: { status } })
}

export function deleteUser (userId) {
  return request({ url: `${systemApi.users}/${userId}`, method: 'delete' })
}

// ========== 角色管理 ==========
export function listRoles (params) {
  return request({ url: systemApi.roles, method: 'get', params })
}

export function listAllRoles () {
  return request({ url: `${systemApi.roles}/all`, method: 'get' })
}

export function getRole (roleId) {
  return request({ url: `${systemApi.roles}/${roleId}`, method: 'get' })
}

export function createRole (data) {
  return request({ url: systemApi.roles, method: 'post', data })
}

export function updateRole (roleId, data) {
  return request({ url: `${systemApi.roles}/${roleId}`, method: 'put', data })
}

export function changeRoleStatus (roleId, status) {
  return request({ url: `${systemApi.roles}/${roleId}/status`, method: 'put', data: { status } })
}

export function deleteRole (roleId) {
  return request({ url: `${systemApi.roles}/${roleId}`, method: 'delete' })
}

// ========== 权限分配 ==========
export function listPermissions () {
  return request({ url: systemApi.permissions, method: 'get' })
}

export function assignRolePermissions (roleId, permissionIds) {
  return request({
    url: `${systemApi.roles}/${roleId}/permissions`,
    method: 'put',
    data: { permissionIds }
  })
}
