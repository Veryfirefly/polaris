import { createLocalVue, mount } from '@vue/test-utils'
import { Button, Icon, Input } from 'ant-design-vue'
import IconSelector from '@/components/IconSelector'
import MenuIconPicker from '@/views/system/menu/components/MenuIconPicker.vue'

const localVue = createLocalVue()
for (const plugin of [Icon, Input, Button]) localVue.use(plugin)

it('按分组浏览图标，按名称全局搜索和选择，常用项不重复', async () => {
  const wrapper = mount(IconSelector, { localVue, propsData: { value: 'arrow-down' } })
  try {
    expect(wrapper.find('.icon-grid [aria-pressed="true"]').attributes('title')).toBe('arrow-down')
    const search = wrapper.find('input')
    await search.setValue('商品')
    expect(wrapper.findAll('.icon-grid button')).toHaveLength(2)
    await wrapper.find('[title="商品分类"]').trigger('click')
    await search.setValue('SHOP')
    expect(wrapper.findAll('[title="shop"]')).toHaveLength(1)
    await wrapper.find('[title="shopping-cart"]').trigger('click')
    expect(wrapper.emitted('change')).toEqual([['polaris-category'], ['shopping-cart']])
    await search.setValue('nothing-matches')
    expect(wrapper.text()).toContain('没有匹配的图标')
  } finally {
    wrapper.destroy()
  }
})

it('菜单编辑时预览商品默认图标，选择及恢复只发送字符串', async () => {
  const wrapper = mount(MenuIconPicker, {
    localVue,
    propsData: { routeName: 'ProductBrand' },
    stubs: { 'a-popover': { template: '<div><slot /><slot name="content" /></div>' } }
  })
  try {
    expect(wrapper.text()).toContain('品牌管理（默认）')
    expect(wrapper.find('.icon-trigger svg').exists()).toBe(true)
    await wrapper.setData({ open: true })
    await wrapper.find('[title="商品档案"]').trigger('click')
    expect(wrapper.vm.open).toBe(false)
    await wrapper.setProps({ value: 'polaris-product' })
    await wrapper.find('.ant-btn-link').trigger('click')
    expect(wrapper.emitted('input')).toEqual([['polaris-product'], ['']])
  } finally {
    wrapper.destroy()
  }
})
