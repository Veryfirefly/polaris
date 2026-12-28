<template>
  <a-drawer
    title="采购订单详情"
    width="min(860px, 100vw)"
    wrap-class-name="purchase-detail"
    :visible="!!order"
    @close="$emit('close')"
  >
    <article v-if="order">
      <header>
        <strong>{{ order.code }}</strong>
        <a-tag :color="status.color">{{ status.name }}</a-tag>
      </header>
      <div class="purchase-detail__source">{{ order.supplier }} · {{ order.channel }} · {{ createdAt }}</div>
      <dl>
        <div v-for="field in amounts" :key="field.key">
          <dt>{{ field.label }}</dt>
          <dd>{{ money(order[field.key]) }}</dd>
        </div>
      </dl>
      <a-alert v-if="order.reason" type="info" show-icon :message="'关闭原因 · ' + order.reason" />
      <h3>订购商品</h3>
      <a-table
        row-key="id"
        size="small"
        :columns="lineColumns"
        :data-source="lines"
        :pagination="false"
        :scroll="{ x: 650 }"
      />
      <h3>关联入库记录</h3>
      <a-table
        v-if="receipts.length"
        :row-key="receiptKey"
        size="small"
        :columns="receiptColumns"
        :data-source="receipts"
        :pagination="false"
        :scroll="{ x: 770 }"
      >
        <template slot="status" slot-scope="value">
          <a-tag :color="value === '已冲销' ? 'default' : 'green'">{{ value }}</a-tag>
        </template>
      </a-table>
      <p v-else class="purchase-detail__source">此订单暂无入库记录</p>
    </article>
  </a-drawer>
</template>

<script>
const states = {
  OPEN: { name: '进行中', color: 'blue' },
  RECEIVED: { name: '已收齐', color: 'green' },
  CLOSED: { name: '已关闭', color: 'default' }
}
const money = value => (value == null ? '—' : '¥ ' + Number(value).toFixed(2))
const product = { title: '商品规格', dataIndex: 'item', width: 190 }

export default {
  name: 'OrderDetail',
  props: {
    order: { type: Object, default: null },
    records: { type: Object, required: true }
  },
  computed: {
    status () {
      return states[this.order.state] || { name: this.order.state }
    },
    createdAt () {
      return (this.order.createdAt || '').slice(0, 19).replace('T', ' ')
    },
    closed () {
      return this.order.state === 'CLOSED'
    },
    amounts () {
      return [
        { key: 'amount', label: '商品金额' },
        { key: 'fee', label: '订单费用' },
        { key: 'allocated', label: '已分摊' },
        { key: 'outstanding', label: this.closed ? '已取消费用' : '待分摊' }
      ]
    },
    lines () {
      return this.records.lines.filter(line => line.orderId === this.order.id)
    },
    receipts () {
      return this.records.receipts.filter(row => row.orderNo === this.order.code)
    },
    lineColumns () {
      return [
        product,
        { title: '单位', dataIndex: 'unit', width: 64 },
        { title: '采购单价', dataIndex: 'price', customRender: v => '¥ ' + v },
        { title: '订购', dataIndex: 'qty' },
        { title: '已收', dataIndex: 'received' },
        { title: this.closed ? '已关闭余量' : '未到', dataIndex: 'remaining', width: 104 }
      ]
    },
    receiptColumns () {
      return [
        { title: '入库单号', dataIndex: 'code', width: 192 },
        product,
        { title: '采购量', dataIndex: 'qty', customRender: (qty, row) => qty + ' ' + row.unit },
        { title: '实收', dataIndex: 'actual', customRender: (qty, row) => qty + ' ' + (row.baseUnit || '') },
        { title: '入库成本', dataIndex: 'cost', customRender: money },
        { title: '状态', dataIndex: 'status', width: 92, scopedSlots: { customRender: 'status' } }
      ]
    }
  },
  methods: {
    money,
    receiptKey (row, index) {
      return row.id + '-' + index
    }
  }
}
</script>

<style lang="less">
.purchase-detail {
  .ant-drawer-wrapper-body {
    display: flex;
    flex-direction: column;
    overflow: hidden !important;
  }
  .ant-drawer-header {
    flex: none;
  }
  .ant-drawer-body {
    overflow-y: auto;
  }
  header {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 12px;
    font-size: 18px;
  }
  strong {
    overflow-wrap: anywhere;
  }
  &__source {
    margin: 6px 0 20px;
    color: #65748b;
  }
  dl {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
    gap: 16px;
    padding: 16px;
    border-radius: 8px;
    background: #f4f8fb;
  }
  dt {
    color: #536782;
  }
  dd {
    margin: 4px 0 0;
    color: #182d44;
    font-size: 17px;
    font-weight: 600;
    overflow-wrap: anywhere;
  }
  h3 {
    margin: 24px 0 12px;
    font-size: 16px;
    font-weight: 600;
  }
}
</style>
