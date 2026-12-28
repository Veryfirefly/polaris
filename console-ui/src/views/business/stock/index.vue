<template>
  <business-ledger
    title="库存管理"
    :tab.sync="tab"
    :views="views"
    :records="records"
    :busy="busy"
    :can="can"
    @open="open"
    @refresh="load"
  >
    <template slot="actions">
      <a-button v-if="tab === 'counts' && can('preview') && can('confirm')" icon="upload" @click="$refs.file.click()">
        导入实盘
      </a-button>
      <a-button v-if="tab !== 'counts' && can('preview') && can('open')" icon="upload" @click="$refs.file.click()">
        导入期初
      </a-button>
      <input ref="file" type="file" accept=".xlsx" hidden @change="preview" />
      <a-button v-if="can('open') && tab !== 'batches'" @click="open('open')">期初入库</a-button>
      <a-button v-if="can('issue')" @click="open('issue')">领料出库</a-button>
    </template>
    <a-button v-if="can('cost')" slot="tools" :type="costs ? 'primary' : 'default'" @click="toggleCost">
      {{ costs ? '隐藏成本' : '查看成本' }}
    </a-button>
    <stock-label ref="label" />
    <a-modal
      v-if="mode"
      wrap-class-name="biz-dialog"
      :title="names[mode]"
      :visible="true"
      :width="820"
      :confirm-loading="saving"
      ok-text="确认"
      @ok="save"
      @cancel="mode = ''"
    >
      <a-alert
        v-if="row.item"
        type="info"
        show-icon
        :message="[row.item, row.code, row.referenceNo].filter(Boolean).join(' · ')"
      />
      <div v-if="mode === 'preview' || mode === 'countPreview'">
        <a-alert message="存在重复或无效行时，请修正文件后重新导入。" type="info" show-icon />
        <a-table :data-source="lines" row-key="row" :columns="mode === 'preview' ? previewColumns : countColumns" />
      </div>
      <template v-else>
        <div v-if="['issue', 'reserve', 'open', 'count'].includes(mode) && !form.reservationId" class="biz-toolbar">
          <a-input v-model.trim="barcode" placeholder="商品、批次、材料码" @pressEnter="scan" />
          <a-button @click="scan">识别</a-button>
        </div>
        <business-fields :value="form" :fields="fields" @change="change" />
        <a-alert
          v-if="mode === 'reverse'"
          type="warning"
          show-icon
          message="确认将生成反向流水。已有后续业务的单据请通过调整处理。"
        />
        <a-alert
          v-if="mode === 'confirm'"
          type="info"
          show-icon
          message="按实盘时间还原账面。盘盈请填写单价，差异必须说明原因。"
        />
      </template>
    </a-modal>
  </business-ledger>
</template>
<script>
import { inventory, products, purchases } from '@/api/business'
import StockLabel from '../components/StockLabel'
import BusinessLedger from '../components/BusinessLedger'
import BusinessFields from '../components/BusinessFields'
import { catalogRows, matchCode, ticket } from '../fields'
import { stockViews, fieldsFor, names, paths } from './config'

export default {
  name: 'StockOverview',
  components: { BusinessFields, BusinessLedger, StockLabel },
  data: () => ({
    tab: 'levels',
    names,
    catalog: {},
    records: {},
    items: [],
    busy: false,
    saving: false,
    mode: '',
    form: {},
    row: {},
    costs: false,
    barcode: '',
    supply: [],
    lines: [],
    countColumns: [
      { title: '行', dataIndex: 'row' },
      { title: '盘点明细ID', dataIndex: 'input.id' },
      { title: '实盘', dataIndex: 'input.result.actual' },
      { title: '清点时间', dataIndex: 'input.result.countedAt' },
      { title: '原因', dataIndex: 'input.result.reason' },
      { title: '错误', dataIndex: 'error' }
    ],
    previewColumns: [
      { title: '行', dataIndex: 'row' },
      { title: '期初行号', dataIndex: 'input.code' },
      { title: 'SKU', dataIndex: 'input.skuId' },
      { title: '数量', dataIndex: 'input.qty' },
      { title: '成本', dataIndex: 'input.unitCost' },
      { title: '错误', dataIndex: 'error' }
    ]
  }),
  computed: {
    views () {
      return stockViews(this.costs)
    },
    fields () {
      return fieldsFor(this.mode, this.form, this.records, this.items, this.catalog, this.supply)
    }
  },
  created () {
    this.load()
  },
  methods: {
    can (action) {
      return this.$store.getters.roles.includes(action === 'label' ? 'biz:product:label' : 'biz:inventory:' + action)
    },
    async load () {
      this.busy = true
      try {
        const [catalog, records] = await Promise.all([products.read(), inventory.read(this.costs ? '/costs' : '')])
        this.catalog = catalog
        this.items = catalogRows(catalog).filter(i => i.family.kind === 'GOODS')
        const map = new Map(this.items.map(i => [i.id, i.title]))
        Object.values(records).forEach(rows =>
          rows.forEach(r => {
            r.item = r.productSnapshot || map.get(r.skuId)
          })
        )
        this.records = records
      } catch (e) {
        this.$message.error(e.message)
      } finally {
        this.busy = false
      }
    },
    toggleCost () {
      this.costs = !this.costs
      this.load()
    },
    change (key) {
      if (key === 'skuId') this.$set(this.form, 'batchId', null)
      if (['batchId', 'skuId'].includes(key)) this.$set(this.form, 'materialId', null)
    },
    scan () {
      const batch = this.records.batches.find(b => b.code === this.barcode)
      const roll = this.records.rolls.find(m => m.code === this.barcode)
      const found = matchCode(this.items, this.barcode)
      if (!found && !batch && !roll) return this.$message.warning('无匹配记录')
      this.form = {
        ...this.form,
        skuId: found ? found.item.id : (roll || batch).skuId,
        batchId: roll
          ? roll.batchId
          : batch && (this.mode === 'count' || !this.items.some(i => i.id === batch.skuId && i.policy === '先进先出'))
          ? batch.id
          : null,
        materialId: roll && roll.id,
        qty: found ? found.unit.factor : 1
      }
      this.barcode = ''
    },
    async open (op, r = {}) {
      if (op === 'label') return this.$refs.label.show(r, this.tab === 'rolls' ? 'material' : 'batch')
      this.row = r
      this.form = {
        code: ticket(op.toUpperCase()),
        referenceNo: r.referenceNo,
        skuId: r.skuId,
        qty: r.held || 1,
        businessType: 'PROJECT',
        batchId: r.batchId,
        materialId: r.materialId
      }
      if (this.tab === 'batches' && r.id) this.form.batchId = r.id
      if (this.tab === 'rolls') {
        this.form.materialId = r.id
        if (op === 'correct') Object.assign(this.form, { qty: -r.available, action: 'LOSS' })
      }
      if (this.tab === 'reservations' && r.id) this.form.reservationId = r.id
      if (op === 'reverse') this.form.flowId = r.id
      if (op === 'defect') this.form.action = 'STORE'
      if (op === 'allocate') {
        try {
          const p = await purchases.read()
          this.supply = p.lines
            .filter(l => l.skuId === r.skuId && l.remaining > 0)
            .map(l => {
              const order = p.orders.find(o => o.id === l.orderId)
              return { ...l, title: order.code + ' · 待到 ' + l.remaining + ' ' + l.unit, state: order.state }
            })
            .filter(l => l.state === 'OPEN')
          this.form.qty = r.suggested
        } catch (e) {
          return this.$message.error(e.message)
        }
      }
      this.mode = op
    },
    async preview (event) {
      const file = event.target.files[0]
      if (!file) return
      const data = new FormData()
      data.append('file', file)
      event.target.value = ''
      const counts = this.tab === 'counts'
      try {
        this.lines = await inventory.save(counts ? 'counts/preview' : 'preview', data)
        this.row = {}
        this.mode = counts ? 'countPreview' : 'preview'
      } catch (e) {
        this.$message.error(e.message)
      }
    },
    async save () {
      if (this.saving) return
      this.saving = true
      try {
        const f = this.form
        if (this.mode === 'preview' || this.mode === 'countPreview') {
          if (this.lines.some(l => l.error)) return this.$message.error('请修正错误行')
          await inventory.save(
            this.mode === 'preview' ? 'opening' : 'counts/confirm',
            this.lines.map(l => l.input)
          )
        } else {
          const path =
            this.mode === 'confirm'
              ? 'counts/' + this.row.id + '/confirm'
              : this.mode === 'resolve'
              ? 'defects/' + this.row.id + '/resolve'
              : paths[this.mode]
          await inventory.save(
            path,
            this.mode === 'open' ? [{ ...f, lengths: f.rolls ? f.rolls.split(/[,，]/).map(Number) : [] }] : f
          )
        }
        this.$message.success('已确认')
        this.mode = ''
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
