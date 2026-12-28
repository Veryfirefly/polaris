<template>
  <system-page class="biz-ledger" :title="title">
    <div slot="actions" class="biz-actions">
      <slot name="actions" />
      <a-button v-if="action && can(action[0])" type="primary" icon="plus" @click="$emit('open', action[0])">
        {{ action[1] }}
      </a-button>
    </div>
    <a-tabs :active-key="tab" @change="change">
      <a-tab-pane v-for="(section, key) in views" :key="key" :tab="section[0]" />
    </a-tabs>
    <div class="biz-toolbar">
      <a-input v-model.trim="keyword" allow-clear placeholder="搜索单号、商品或业务信息" />
      <a-button type="primary" icon="search" @click="$emit('refresh')">查询</a-button>
      <a-button @click="keyword = ''">重置</a-button>
      <slot name="tools" />
    </div>
    <a-table
      :key="tab"
      :row-key="rowKey"
      :loading="busy"
      :columns="columns"
      :data-source="rows"
      :scroll="{ x: tableWidth }"
    >
      <template slot="actions" slot-scope="_, row">
        <div class="biz-actions">
          <a v-for="[op, label] in actions(row)" :key="op" @click="$emit('open', op, row)">{{ label }}</a>
        </div>
      </template>
    </a-table>
    <slot />
  </system-page>
</template>
<script>
import SystemPage from '@/views/system/components/SystemPage'
import '../controls.less'
const captions = {
  RECEIVED: '已收齐',
  CLOSED: '已关闭',
  OPEN: '进行中',
  REFUND: '退款',
  CREDIT: '货款抵扣',
  PURCHASE: '采购',
  OPENING: '期初',
  RECEIPT: '采购入库',
  ISSUE: '领料',
  RETURN: '采购退货',
  ADJUST: '成本调整',
  STORE: '店内待处理',
  REPAIR: '维修中',
  SENT: '已交供方',
  LOSS: '报损',
  RESTORE: '恢复库存',
  CANCELLED: '已取消',
  FULFILLED: '已完成',
  EXPIRED: '已过期',
  COUNT: '盘点',
  CORRECT: '数量调整',
  GAIN: '盘盈',
  REPLACED: '换新',
  REFUNDED: '已退款',
  REVERSE: '冲销',
  DEFECT: '转入不良品'
}
export default {
  name: 'BusinessLedger',
  components: { SystemPage },
  props: {
    title: { type: String, required: true },
    views: { type: Object, required: true },
    records: { type: Object, required: true },
    busy: Boolean,
    actionWidth: { type: Number, default: 185 },
    tab: { type: String, required: true },
    can: { type: Function, required: true }
  },
  data: () => ({ keyword: '' }),
  computed: {
    view () {
      return this.views[this.tab]
    },
    action () {
      return this.view[2]
    },
    rows () {
      return (this.records[this.tab] || []).filter(
        row =>
          !this.keyword || Object.values(row).some(v => String(v).toLowerCase().includes(this.keyword.toLowerCase()))
      )
    },
    tableWidth () {
      return this.columns.reduce((w, col) => w + col.width, 0)
    },
    columns () {
      const cols = Object.entries(this.view[1]).map(([dataIndex, title]) => ({
        dataIndex,
        width: this.colWidth(dataIndex),
        title,
        customRender: v => {
          if (v == null) return '—'
          if (typeof v === 'boolean') return v ? '是' : '否'
          if (dataIndex.endsWith('At')) return String(v).slice(0, 19).replace('T', ' ')
          return Object.prototype.hasOwnProperty.call(captions, v) ? captions[v] : String(v)
        }
      }))
      if (this.view[3]) {
        cols.push({ title: '操作', width: this.actionWidth, scopedSlots: { customRender: 'actions' }, fixed: 'right' })
      }
      return cols
    }
  },
  methods: {
    colWidth (key) {
      if (
        [
          'code',
          'batch',
          'referenceNo',
          'item',
          'receiptCode',
          'orderNo',
          'message',
          'note',
          'reason',
          'returnNo'
        ].includes(key)
      ) {
        return 218
      }
      if (key.endsWith('At')) return 186
      return ['supplier', 'channel', 'businessType', 'state', 'warning', 'action', 'source'].includes(key) ? 142 : 102
    },
    actions (row) {
      return this.view[3](row).filter(a => a && this.can(a[0]))
    },
    rowKey (r, i) {
      return this.tab + '-' + (r.id || r.code || '') + '-' + i
    },
    change (key) {
      this.keyword = ''
      this.$emit('update:tab', key)
    }
  }
}
</script>
