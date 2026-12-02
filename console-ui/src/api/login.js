import request from '@/utils/request'

const userApi = {
  Login: '/api/auth/login',
  Logout: '/api/auth/logout',
  // 当前用户信息(含权限码集合)
  UserInfo: '/api/user',
  // 当前用户可见的前端菜单
  UserMenu: '/api/auth/menus',
  // 短信验证码(手机号登录暂未实现)
  SendSms: '/account/sms'
}

/**
 * 登录
 * @param parameter { account, password }
 * @returns {*} 载荷: { access_token, expires_in, token_type }
 */
export function login (parameter) {
  return request({
    url: userApi.Login,
    method: 'post',
    data: parameter
  })
}

export function getSmsCaptcha (parameter) {
  return request({
    url: userApi.SendSms,
    method: 'post',
    data: parameter
  })
}

/**
 * 获取当前登录用户信息(含权限码), 页面加载时调用
 */
export function getInfo () {
  return request({
    url: userApi.UserInfo,
    method: 'get',
    headers: {
      'Content-Type': 'application/json;charset=UTF-8'
    }
  })
}

/**
 * 获取当前用户可见的前端菜单, 页面刷新/路由初始化时调用
 */
export function getCurrentUserNav () {
  return request({
    url: userApi.UserMenu,
    method: 'get'
  })
}

export function logout () {
  return request({
    url: userApi.Logout,
    method: 'post',
    headers: {
      'Content-Type': 'application/json;charset=UTF-8'
    }
  })
}
