import notification from 'ant-design-vue/es/notification'
import request from '@/utils/request'
import store from '@/store'

jest.mock('@/store', () => ({ commit: jest.fn() }))
jest.mock('ant-design-vue/es/notification', () => ({ error: jest.fn() }))

const rejectRequest = (url, status, message) => request({
  url,
  method: 'post',
  adapter: async config => {
    const error = new Error(message)
    error.config = config
    if (status) error.response = { status, data: { message } }
    throw error
  }
})

describe('登录失败提示', () => {
  beforeEach(() => jest.clearAllMocks())

  it.each([
    [401, '用户名或密码错误'],
    [403, '当前账号没有已启用的角色，请联系管理员'],
    [500, '认证服务异常, 请稍后再试']
  ])('登录返回 %i 时只交给登录表单展示', async (status, message) => {
    await expect(rejectRequest('/api/auth/login', status, message)).rejects.toThrow(message)
    expect(notification.error).not.toHaveBeenCalled()
    expect(store.commit).not.toHaveBeenCalled()
  })

  it('登录时网络断开只提示一次', async () => {
    await expect(rejectRequest('/api/auth/login')).rejects.toThrow('网络异常')
    expect(notification.error).not.toHaveBeenCalled()
  })

  it('其他接口的 403 仍然全局提示权限不足', async () => {
    await expect(rejectRequest('/api/system/users', 403, '无权访问')).rejects.toThrow('无权访问')
    expect(notification.error).toHaveBeenCalledWith({ message: '禁止访问', description: '无权访问' })
  })
})
