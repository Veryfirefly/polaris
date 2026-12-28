<template>
  <business-ledger
    title="采购管理"
    :tab.sync="tab"
    :views="views"
    :records="records"
    :can="can"
    :busy="busy"
    :action-width="tab === 'orders' ? 220 : 185"
    @open="open"
    @refresh="load"
  >
    <a-button v-if="can('receive') && tab === 'orders'" slot="actions" @click="open('receive')">直接入库</a-button>
    <order-detail :order="detail" :records="records" @close="detail = null" />
    <a-modal
      v-if="mode"
      wrap-class-name="biz-dialog"
      :visible="true"
      :title="title"
      :width="880"
      :confirm-loading="saving"
      ok-text="确认"
      @cancel="mode = ''"
      @ok="save"
    >
      <a-alert
        v-if="mode === 'close'"
        type="warning"
        :message="'剩余待分摊费用 ¥ ' + current.outstanding + '。关闭余量后不再收货。'"
      />
      <a-alert
        v-if="mode === 'reverse'"
        type="warning"
        show-icon
        message="将冲销该入库单的全部商品，并恢复关联订单的可收数量和待分摊费用。已有后续业务请办理专项调整。"
      />
      <business-fields :value="form" :fields="fields" />
      <div v-if="editingLines">
        <div class="biz-toolbar">
          <strong>商品明细</strong>
          <a-input v-if="!form.orderId" v-model.trim="barcode" placeholder="扫码后按回车" @pressEnter="scan" />
          <a-button v-if="!form.orderId" icon="plus" @click="append()">增加明细</a-button>
        </div>
        <div v-for="(line, i) in form.lines" :key="i" class="biz-row">
          <div v-if="form.orderId" class="biz-heading">
            {{ line.item }} · 未到 {{ line.remaining }} {{ line.unit }} · 单价 ¥ {{ line.price }}
          </div>
          <business-fields :fields="lineFields(line)" :value="line" @change="k => syncUnit(line, k)" />
          <arrival-allocation
            v-if="form.orderId"
            :demands="records.demands"
            :line="line"
            :continuous="items.some(i => i.id === line.skuId && i.trackMaterial)"
          />
          <a-button v-if="form.lines.length > 1" type="link" @click="form.lines.splice(i, 1)">移除此行</a-button>
        </div>
        <a-alert show-icon type="info" :message="'商品金额 ¥ ' + amount + '，附加费用按金额比例分摊。优惠填负数。'" />
      </div>
    </a-modal>
  </business-ledger>
</template>
<script>
import ArrivalAllocation from './ArrivalAllocation'
import OrderDetail from './OrderDetail'
import { purchases, products } from '@/api/business'
import { catalogRows, matchCode, choices, options, ticket } from '../fields'
import BusinessLedger from '../components/BusinessLedger'
import BusinessFields from '../components/BusinessFields'

const names = {
  supplier: '新增供应商',
  channel: '新增采购渠道',
  order: '新增采购订单',
  receive: '确认入库',
  close: '关闭未到货余量',
  return: '采购退货',
  settle: '登记结算',
  reverse: '整单冲销',
  adjust: '调整成本'
}
const paths = {
  supplier: 'suppliers',
  channel: 'channels',
  order: 'orders',
  receive: 'receipts',
  return: 'returns',
  settle: 'settlements',
  adjust: 'adjustments'
}
const views = {
  orders: [
    '采购订单',
    {
      code: '订单号',
      supplier: '供应商',
      channel: '渠道',
      amount: '商品金额',
      fee: '费用',
      pendingFee: '待分摊',
      state: '状态'
    },
    ['order', names.order],
    r => [
      ['query', '详情'],
      r.state === 'OPEN' && ['receive', '按单入库'],
      r.state === 'OPEN' && ['close', '关闭余量']
    ]
  ],
  receipts: [
    '入库明细',
    {
      code: '入库单号',
      orderNo: '采购订单',
      supplier: '供应商',
      item: '商品',
      qty: '采购量',
      unit: '单位',
      price: '单价',
      actual: '实收',
      orderFee: '订单分摊',
      fee: '入库分摊',
      cost: '入库成本',
      unitCost: '单位成本',
      status: '状态'
    },
    ['receive', '直接入库'],
    r => (r.status === '已入库' ? [['reverse', '整单冲销']] : [])
  ],
  batches: [
    '批次成本',
    { code: '批次', item: '商品', receiptCode: '原入库单', qty: '余量', cost: '库存成本', totalCost: '累计成本' },
    null,
    r => [['adjust', '调整成本'], r.receiptCode && r.qty > 0 && ['return', '采购退货']]
  ],
  returns: [
    '采购退货',
    {
      code: '退货单号',
      batch: '原批次',
      qty: '数量',
      cost: '成本',
      agreed: '约定退款',
      fee: '额外费用',
      paid: '已结算',
      closed: '结清',
      profit: '损益'
    },
    null,
    r => (r.closed ? [] : [['settle', '登记结算']])
  ],
  payments: [
    '结算记录',
    { code: '结算号', returnNo: '退货单', amount: '金额', method: '方式', reason: '说明', createdAt: '时间' }
  ],
  adjustments: [
    '成本调整',
    {
      code: '调整号',
      batch: '批次',
      amount: '调整额',
      stockDelta: '在库差额',
      issuedDelta: '出库差额',
      reason: '原因'
    }
  ],
  suppliers: [
    '供应商',
    { name: '名称', contact: '联系人', phone: '联系电话', enabled: '启用' },
    ['supplier', names.supplier],
    () => [['supplier', '编辑']]
  ],
  channels: [
    '采购渠道',
    { name: '渠道名称', enabled: '启用' },
    ['channel', names.channel],
    () => [['channel', '编辑']]
  ]
}
export default {
  name: 'PurchaseOrders',
  components: { BusinessFields, BusinessLedger, ArrivalAllocation, OrderDetail },
  data: () => ({
    tab: 'orders',
    views,
    records: {},
    items: [],
    mode: '',
    form: {},
    current: {},
    detail: null,
    busy: false,
    saving: false,
    barcode: ''
  }),
  computed: {
    title () {
      if (this.current.id && ['supplier', 'channel'].includes(this.mode)) { return names[this.mode].replace('新增', '编辑') }
      return names[this.mode] + (this.current.code ? ' · ' + this.current.code : '')
    },
    editingLines () {
      return this.mode === 'receive' || this.mode === 'order'
    },
    amount () {
      return this.form.lines.reduce((n, l) => n + Math.round(l.qty * l.price * 100), 0) / 100
    },
    fields () {
      const reason = ['reason', '原因']
      const direct = !this.form.orderId
      const purchase = [
        direct && ['supplierId', '供应商', options((this.records.suppliers || []).filter(s => s.enabled))],
        direct && ['channelId', '采购渠道', options((this.records.channels || []).filter(s => s.enabled))],
        ['fee', '本单附加费用（含优惠）', 'num'],
        !direct && ['orderFee', '本次订单分摊', 'num', '留空自动计算']
      ]
      return (
        {
          supplier: [
            ['name', '供应商名称'],
            ['contact', '联系人'],
            ['phone', '联系方式'],
            this.form.id && ['enabled', '启用', 'bool']
          ],
          channel: [['name', '渠道名称'], this.form.id && ['enabled', '启用', 'bool']],
          reverse: [reason],
          order: purchase,
          receive: purchase,
          close: [reason, ['cancelFee', '取消不再发生的费用', 'bool']],
          return: [
            ['qty', '退回基础数量', 'num'],
            ['agreed', '约定退款', 'num'],
            ['fee', '额外退货费用', 'num'],
            ['materialId', '材料 ID（余料必填）', 'num'],
            reason
          ],
          adjust: [['amount', '成本增减金额', 'num'], reason],
          settle: [
            ['method', '方式', choices({ REFUND: '退款', CREDIT: '抵扣货款' })],
            ['amount', '结算金额', 'num'],
            ['finish', '确认结清', 'bool'],
            reason
          ]
        }[this.mode] || []
      )
    }
  },
  created () {
    this.load()
  },
  methods: {
    can (action) {
      return this.$store.getters.roles.includes('biz:purchase:' + action)
    },
    async load () {
      this.busy = true
      try {
        const [catalog, data] = await Promise.all([products.read(), purchases.read()])
        this.items = catalogRows(catalog).filter(i => i.family.kind === 'GOODS')
        const byId = new Map(this.items.map(item => [item.id, item]))
        data.orders.forEach(order => {
          order.pendingFee = order.state === 'CLOSED' ? 0 : order.outstanding
        })
        for (const k of ['lines', 'batches', 'receipts']) {
          data[k].forEach(r => {
            const item = byId.get(r.skuId)
            r.item = r.productSnapshot || (item ? item.title : 'SKU ' + r.skuId)
            if (k === 'receipts') r.baseUnit = item && item.base.name
          })
        }
        this.records = data
      } catch (e) {
        this.$message.error(e.message)
      } finally {
        this.busy = false
      }
    },
    open (op, row = {}) {
      if (op === 'query') {
        this.detail = row
        return
      }
      this.mode = op
      this.current = row
      this.form = { code: ticket(op.toUpperCase()), fee: 0, lines: [] }
      if (['supplier', 'channel'].includes(op)) Object.assign(this.form, row)
      if (op === 'settle') {
        Object.assign(this.form, {
          returnId: row.id,
          method: 'REFUND',
          amount: Number((row.agreed - row.paid).toFixed(2)),
          finish: true
        })
      }
      if (op === 'return' || op === 'adjust') this.form.batchId = row.id
      if (op === 'receive' && row.id) {
        this.form.orderId = row.id
        this.form.lines = this.records.lines
          .filter(l => l.orderId === row.id && l.remaining > 0)
          .map(l => ({ ...l, orderLineId: l.id, qty: l.remaining }))
      } else if (this.editingLines) this.append()
    },
    append (found) {
      this.form.lines.push({ skuId: found && found.item.id, unit: found && found.unit.name, qty: 1, price: 0 })
    },
    scan () {
      const found = matchCode(this.items, this.barcode)
      if (!found) return this.$message.warning('未匹配商品')
      if (this.form.lines.length === 1 && !this.form.lines[0].skuId) this.form.lines = []
      this.append(found)
      this.barcode = ''
    },
    syncUnit (line, key) {
      const item = this.items.find(i => i.id === line.skuId)
      if (key === 'skuId') this.$set(line, 'unit', item && item.base.name)
    },
    lineFields (l) {
      const item = this.items.find(i => i.id === l.skuId)
      const direct = !this.form.orderId
      const receive = this.mode === 'receive'
      return [
        direct && [
          'skuId',
          '商品规格',
          options(
            this.items.filter(i => i.enabled),
            'title'
          )
        ],
        direct && [
          'unit',
          '采购单位',
          item ? item.units.map(u => ({ value: u.name, label: u.name + ' × ' + u.factor })) : []
        ],
        ['qty', '本次数量', 'num'],
        direct && ['price', '采购单价', 'num'],
        receive && ['actual', '实收基础数量', 'num', '默认按单位换算'],
        receive && ['fee', '本行入库费用', 'num', '默认按比例分摊'],
        receive && ['warrantyMonths', '供应商质保月数', 'num'],
        receive && ['warrantyStart', '质保起算日期', 'date'],
        receive && item && item.trackMaterial && ['rolls', '各卷实际长度', null, '逗号分隔']
      ]
    },
    async save () {
      if (this.saving) return
      this.saving = true
      try {
        if (this.form.lines.some(l => l.distribution && !l.distributionReason)) {
          return this.$message.warning('请填写到货分配调整原因')
        }
        const payload = {
          ...this.form,
          lines: this.form.lines.map(l => ({
            ...l,
            item: undefined,
            lengths: l.rolls ? l.rolls.split(/[,，]/).map(Number) : []
          }))
        }
        await purchases.save(
          this.mode === 'reverse'
            ? 'receipts/' + this.current.id + '/reverse'
            : this.mode === 'close'
            ? 'orders/' + this.current.id + '/close'
            : paths[this.mode],
          payload
        )
        this.mode = ''
        this.$message.success('已确认')
        await this.load()
      } catch (e) {
        this.$message.error(e.message)
      } finally {
        this.saving = false
      }
    }
  }
}
</script>
