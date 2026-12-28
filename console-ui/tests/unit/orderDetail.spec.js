import { mount } from '@vue/test-utils'
import OrderDetail from '@/views/business/orders/OrderDetail.vue'

const order = {
  id: 3,
  code: 'PO-3',
  state: 'OPEN',
  supplier: '电器商店',
  channel: '线下',
  amount: 150,
  fee: 5,
  allocated: 2,
  outstanding: 3
}
const records = {
  lines: [
    { id: 51, orderId: 3, qty: 10, received: 4, remaining: 6 },
    { id: 52, orderId: 4 }
  ],
  receipts: [
    { id: 8, orderNo: 'PO-3', status: '已冲销' },
    { id: 9, orderNo: 'PO-3', status: '已入库' },
    { id: 10, orderNo: 'PO-4' },
    { id: 11 }
  ]
}

function renderDetail (row) {
  return mount(OrderDetail, {
    propsData: { order: row, records },
    stubs: {
      'a-drawer': { template: '<section><slot /></section>' },
      'a-table': { props: ['dataSource', 'columns'], template: '<div class="lines" />' },
      'a-tag': true,
      'a-alert': { props: ['message'], template: '<p>{{ message }}</p>' }
    }
  })
}

it('采购详情只展示本单订购明细并保留冲销历史，排除直接入库和其他订单', () => {
  const wrapper = renderDetail(order)
  const tables = wrapper.findAll('.lines')
  expect(tables.at(0).props('dataSource')).toEqual([records.lines[0]])
  expect(tables.at(1).props('dataSource')).toEqual(records.receipts.slice(0, 2))
  expect(wrapper.text()).toContain('待分摊')
  expect(wrapper.text()).toContain('¥ 3.00')
  wrapper.destroy()
})

it('提前关闭时展示原因和已取消费用，不再显示待收或待摊金额', () => {
  const wrapper = renderDetail({ ...order, state: 'CLOSED', reason: '供应商断货' })
  expect(wrapper.text()).toContain('供应商断货')
  expect(wrapper.text()).toContain('已取消费用')
  expect(wrapper.text()).not.toContain('待分摊')
  expect(
    wrapper
      .find('.lines')
      .props('columns')
      .map(column => column.title)
  ).toContain('已关闭余量')
  wrapper.destroy()
})

it('尚未到货时展示空状态', () => {
  const wrapper = renderDetail({ ...order, id: 5, code: 'PO-5' })
  expect(wrapper.text()).toContain('此订单暂无入库记录')
  wrapper.destroy()
})
