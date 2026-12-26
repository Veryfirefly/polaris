import { mount } from '@vue/test-utils'
import '@/core/lazy_use'
import RequestId from '@/views/system/audit/RequestId.vue'

jest.mock('@/store', () => ({}))
jest.mock('viser-vue', () => () => {})

const requestId = '4e792fb9-e344-40a1-8406-114e3d039c45'

it.each([true, false])('审计日志复制完整请求追踪 ID，compact=%s', async compact => {
  const wrapper = mount(RequestId, { propsData: { value: requestId, compact } })
  const original = document.execCommand
  const copy = jest.fn(() => document.querySelector('textarea').value)
  document.execCommand = copy
  try {
    expect(wrapper.text()).toBe(compact ? '4e792fb9…039c45' : requestId)
    expect(wrapper.vm.$copyText).toEqual(expect.any(Function))
    await wrapper.find('button').trigger('click')
    expect(copy).toHaveBeenCalledWith('copy')
    expect(copy).toHaveReturnedWith(requestId)
  } finally {
    document.execCommand = original
    wrapper.destroy()
  }
})
