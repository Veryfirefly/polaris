import { createLocalVue, mount } from '@vue/test-utils'
import Button from 'ant-design-vue/lib/button'
import Input from 'ant-design-vue/lib/input'
import Switch from 'ant-design-vue/lib/switch'
import StatusSwitch from '@/views/system/components/StatusSwitch.vue'
import ListFilters from '@/views/system/components/ListFilters.vue'
import RecordActions from '@/views/system/components/RecordActions.vue'

const localVue = createLocalVue()
localVue.use(Button)
localVue.use(Input)
localVue.use(Switch)

it('输入关键词后可以提交查询或重置', async () => {
  const wrapper = mount(ListFilters, { localVue, propsData: { placeholder: '账号 / 昵称' } })
  await wrapper.find('input').setValue('polaris')
  expect(wrapper.emitted().input).toEqual([['polaris']])
  await wrapper.trigger('submit')
  expect(wrapper.emitted().search).toHaveLength(1)
  await wrapper.find('button[type="button"]').trigger('click')
  expect(wrapper.emitted().reset).toHaveLength(1)
  wrapper.destroy()
})

it('本人记录只提供编辑操作', async () => {
  const wrapper = mount(RecordActions, { propsData: { allowDelete: false, deleteTitle: '确认删除该用户？' } })
  expect(wrapper.text()).toBe('编辑')
  await wrapper.find('button').trigger('click')
  expect(wrapper.emitted().edit).toHaveLength(1)
  wrapper.destroy()
})

it('切换状态需先确认，确认后发出目标状态并允许弹窗关闭', async () => {
  const confirm = jest.fn()
  const wrapper = mount(StatusSwitch, {
    localVue,
    propsData: { active: true, subject: '角色', warning: '禁用后立即失效' },
    mocks: { $confirm: confirm }
  })
  await wrapper.trigger('click')
  expect(wrapper.emitted().confirm).toBeUndefined()
  const [options] = confirm.mock.calls[0]
  expect(options.title).toBe('确认禁用该角色？')
  expect(options.onOk()).toBeUndefined()
  expect(wrapper.emitted().confirm).toEqual([[false]])
  wrapper.destroy()
})
