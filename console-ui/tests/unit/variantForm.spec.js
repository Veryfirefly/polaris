import { createLocalVue, mount } from '@vue/test-utils'
import { Button, Input, InputNumber, Select, Switch } from 'ant-design-vue'
import VariantForm from '@/views/business/catalog/VariantForm.vue'
import { newItem } from '@/views/business/catalog/profile'

jest.mock('@/api/business', () => ({ products: {} }))

const localVue = createLocalVue()
for (const plugin of [Button, Input, InputNumber, Select, Switch]) localVue.use(plugin)

function mountVariant (item, props = {}) {
  return mount(VariantForm, {
    localVue,
    propsData: {
      item,
      model: 'GN-B9220',
      defaultStrategy: 'BATCH',
      axes: [],
      originalKeys: [],
      goods: true,
      editable: true,
      priceable: true,
      ...props
    }
  })
}

it('规格按录入顺序分组，显示默认型号和出库策略，包装价格随基础价换算且允许独立定价', async () => {
  const item = newItem()
  item.units[0].price = 12.5
  const wrapper = mountVariant(item)
  try {
    expect(wrapper.findAll('h3').wrappers.map(h => h.text())).toEqual(['规格信息', '单位与售价', '库存设置', '质保设置'])
    expect(wrapper.find('input').attributes('placeholder')).toContain('GN-B9220')
    expect(wrapper.text()).toContain('实际批次')
    await wrapper.find('.unit-editor .variant-heading button').trigger('click')
    expect(item.units).toHaveLength(2)
    Object.assign(item.units[1], { name: '盒', factor: 10, barcodes: ['69001', '69002'] })
    await wrapper.vm.$nextTick()
    expect(wrapper.find('.unit-summary').text()).toContain('1 盒 = 10 个')
    expect(wrapper.find('.unit-summary').text()).toContain('¥ 125')
    item.units[1].price = 119
    item.units[0].price = 14
    await wrapper.vm.$nextTick()
    expect(wrapper.find('.unit-summary').text()).toContain('¥ 119')
    await wrapper.find('.unit-summary button').trigger('click')
    expect(item.units).toEqual([{ name: '个', factor: 1, price: 14, barcodes: [] }])
  } finally {
    wrapper.destroy()
  }
})

it('独立余料显示阈值，余料或小数数量均关闭一物一码', async () => {
  const item = newItem()
  const wrapper = mountVariant(item)
  const toggle = name => wrapper.find('[aria-label="' + name + '"]')
  try {
    for (const name of ['独立余料', '允许小数']) {
      await toggle('一物一码').trigger('click')
      expect(item.certificate).toBe(true)
      await toggle(name).trigger('click')
      expect(item.certificate).toBe(false)
      expect(toggle('一物一码').element.disabled).toBe(true)
      expect(wrapper.text().includes('余料提醒阈值')).toBe(name === '独立余料')
      await toggle(name).trigger('click')
      expect(toggle('一物一码').element.disabled).toBe(false)
    }
  } finally {
    wrapper.destroy()
  }
})

it('服务规格隐藏库存与质保，只有调价权限时只允许修改售价', () => {
  const item = { ...newItem(), id: 7 }
  const wrapper = mountVariant(item, { goods: false, editable: false })
  try {
    expect(wrapper.text()).not.toMatch(/库存设置|质保设置|添加包装单位/)
    expect(wrapper.find('[aria-label="允许小数"]').element.disabled).toBe(true)
    expect(wrapper.find('.unit-editor .ant-input').element.disabled).toBe(true)
    expect(wrapper.find('.unit-price input').element.disabled).toBe(false)
    expect(wrapper.find('.unit-barcodes .ant-select-disabled').exists()).toBe(true)
  } finally {
    wrapper.destroy()
  }
})
