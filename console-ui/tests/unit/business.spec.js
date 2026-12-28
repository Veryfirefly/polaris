import { createLocalVue, mount } from '@vue/test-utils'
import { Button, Input, Table, Tabs } from 'ant-design-vue'
import { readFileSync } from 'fs'
import less from 'less'
import BusinessLedger from '@/views/business/components/BusinessLedger.vue'
import { matchCode } from '@/views/business/fields'
import { demandRows, distribute } from '@/views/business/orders/distribution'
import { fieldsFor } from '@/views/business/stock/config'

it('采购与库存共用列表的翻页按钮仅在禁用时使用浅底深色图标', async () => {
  const localVue = createLocalVue()
  for (const plugin of [Button, Input, Table, Tabs]) localVue.use(plugin)
  const style = document.createElement('style')
  const controls = readFileSync(require.resolve('@/views/business/controls.less'), 'utf8')
  style.textContent = (await less.render(controls)).css
  document.head.appendChild(style)
  const wrapper = mount(BusinessLedger, {
    localVue,
    attachTo: document.body,
    propsData: {
      title: '库存管理',
      can: () => true,
      tab: 'levels',
      views: { levels: ['库存总览', { code: 'SKU 编码' }] },
      records: { levels: Array.from({ length: 11 }, (_, i) => ({ code: 'SKU-' + i })) }
    }
  })
  try {
    const arrow = direction => wrapper.find('.ant-pagination-' + direction + ' .ant-pagination-item-link')
    expect(getComputedStyle(arrow('prev').element).color).toBe('rgb(82, 102, 124)')
    await arrow('next').trigger('click')
    expect(getComputedStyle(arrow('prev').element).color).not.toBe('rgb(82, 102, 124)')
    expect(getComputedStyle(arrow('next').element).color).toBe('rgb(82, 102, 124)')
  } finally {
    wrapper.destroy()
    style.remove()
  }
})

describe('到货与领料', () => {
  const line = { skuId: 1, orderLineId: 5, factor: 5, qty: 2 }
  const entries = [
    { id: 1, skuId: 1, orderLineId: 5, shortage: 12, pending: 8 },
    { id: 1, skuId: 1, orderLineId: 6, shortage: 12, pending: 4 },
    { id: 2, skuId: 1, orderLineId: 5, shortage: 4, pending: 4 },
    { id: 3, skuId: 2, orderLineId: 5, shortage: 1, pending: 1 }
  ]
  it('按服务端给出的优先级分配，其他订单关联不重复扣减', () => {
    const rows = demandRows(entries, line)
    expect(rows).toHaveLength(2)
    expect(distribute(rows, line, false)).toEqual({ 1: 8, 2: 2 })
    expect(distribute(rows, { ...line, actual: 5 }, true)).toEqual({ 2: 4 })
  })
  it('仅按实际批次管理的商品提示指定批次', () => {
    const fields = policy =>
      fieldsFor('issue', { skuId: 1 }, {}, [{ id: 1, policy }], { categories: [] }, [])
        .filter(Boolean)
        .map(x => x[0])
    expect(fields('先进先出')).not.toContain('batchId')
    expect(fields('实际批次')).toContain('batchId')
  })
})
describe('商品条码', () => {
  const units = [
    { price: 15, factor: 1, barcodes: ['A'] },
    { price: 140, factor: 10, barcodes: ['B', 'C'] },
    { price: null, factor: 20, barcodes: ['D'] }
  ]
  const items = [{ code: 'SKU-1', units }]
  it('recognizes multiple codes, overridden prices and base codes', () => {
    expect(matchCode(items, 'SKU-1').price).toBe(15)
    expect(matchCode(items, 'C').unit).toBe(units[1])
    expect(matchCode(items, 'B').price).toBe(140)
    expect(matchCode(items, 'D').price).toBe(300)
    expect(matchCode(items, 'unknown')).toBeUndefined()
  })
})
