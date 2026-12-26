export const eventNames = {
  LOGIN_SUCCESS: '登录成功',
  LOGIN_FAILURE: '登录失败',
  LOGOUT: '主动登出',
  SESSION_REPLACED: '会话替换',
  FORCED_LOGOUT: '强制下线',
  LEGACY_RENEWAL: '历史续期',
  LEGACY: '历史事件'
}

export const loginResults = { SUCCESS: '成功', FAILURE: '失败' }
export const operationResults = {
  SUCCESS: '成功',
  BUSINESS_FAILURE: '业务失败',
  VALIDATION_FAILURE: '参数异常',
  ACCESS_DENIED: '权限不足',
  SYSTEM_ERROR: '系统异常'
}

export const failureReasons = {
  ...operationResults,
  ACCOUNT_NOT_FOUND: '账号不存在',
  INVALID_PASSWORD: '密码错误',
  ACCOUNT_FROZEN: '账号被冻结',
  NO_ROLE: '未分配角色',
  NO_ENABLED_ROLE: '没有已启用的角色',
  NO_PERMISSION: '未分配有效权限',
  INVALID_REQUEST: '请求参数异常',
  SESSION_CONFLICT: '会话状态已变化'
}

export const fieldNames = {
  nickname: '昵称',
  email: '邮箱',
  contact: '联系电话',
  address: '地址',
  description: '说明',
  name: '名称',
  status: '状态',
  roleIds: '角色 ID',
  permissionIds: '权限 ID',
  dependencyIds: '依赖权限',
  entity: '权限码',
  title: '标题',
  parentId: '上级 ID',
  permissionId: '权限 ID',
  sort: '排序',
  path: '路径',
  url: '接口地址',
  method: '请求方法',
  component: '组件',
  icon: '图标',
  hidden: '隐藏菜单',
  cacheable: '页面缓存',
  hiddenHeader: '隐藏页头',
  hiddenChildrenInMenu: '隐藏子菜单'
}

export function location (row, full = false) {
  const parts = [full && row.country, row.province, row.city, full && row.district]
  const names = parts.filter(value => value && value !== 'unknown' && value !== '0')
  return [...new Set(names)].join(' · ') || (row.country !== 'unknown' && row.country) || '—'
}

export function queryParams (form, pagination) {
  const { dates, ...params } = form
  if (dates && dates.length === 2) {
    params.start = dates[0].format('YYYY-MM-DD')
    params.end = dates[1].format('YYYY-MM-DD')
  }
  return { ...params, page: pagination.current, size: pagination.pageSize }
}

export function parseChanges (text) {
  if (!text) return []
  try {
    const values = JSON.parse(text)
    if (Array.isArray(values)) return values
    if (values.truncated) return [{ field: '变更内容超出记录上限' }]
  } catch (ignored) {
    return [{ field: '无法解析变更内容' }]
  }
  return []
}
