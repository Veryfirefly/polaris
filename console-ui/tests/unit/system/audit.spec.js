import moment from 'moment'
import { failureReasons, location, parseChanges, queryParams } from '@/views/system/audit/audit'

describe('审计日志', () => {
  it('区分登录受限的账号和角色状态', () => {
    expect(failureReasons).toMatchObject({
      ACCOUNT_FROZEN: '账号被冻结',
      NO_ROLE: '未分配角色',
      NO_ENABLED_ROLE: '没有已启用的角色',
      NO_PERMISSION: '未分配有效权限'
    })
  })

  it('提交本地起止日期和分页，保留请求追踪 ID', () => {
    const dates = [moment('2026-12-01'), moment('2026-12-31')]
    const params = queryParams({ dates, requestId: 'abc', eventType: 'LOGOUT' }, { current: 2, pageSize: 10 })
    expect(params).toEqual({
      start: '2026-12-01', end: '2026-12-31', page: 2, size: 10, requestId: 'abc', eventType: 'LOGOUT'
    })
  })

  it('兼容旧地址、未知地区及缺失的变更数据', () => {
    expect(location({ country: 'unknown', province: 'unknown' })).toBe('—')
    expect(location({ province: '北京', city: '北京' })).toBe('北京')
    expect(parseChanges(null)).toEqual([])
    expect(parseChanges('[{"field":"roleIds","after":[1]}]')[0].after).toEqual([1])
    expect(parseChanges('{"truncated":true}')[0].field).toContain('上限')
  })
})
