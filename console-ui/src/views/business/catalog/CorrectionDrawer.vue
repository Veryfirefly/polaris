<template>
  <catalog-drawer title="规格纠错" confirm="确认纠错" :saving="saving" @close="$emit('close')" @save="submit">
    <h2>{{ group.name }} / {{ row.code }}</h2>
    <p class="muted">仅用于修正录入错误。实际新增的规格请单独建档。</p>
    <div class="prd-fields">
      <label>
        独立厂家型号
        <a-input v-model.trim="draft.model" :placeholder="group.profile.model || '继承商品型号'" />
      </label>
      <label v-for="a in axes" :key="a.key">
        {{ a.name }}
        <attribute-field :attribute="a" v-model="draft.values[a.key]" />
      </label>
    </div>
    <h3>变更对照</h3>
    <a-table style="margin-top: 16px" row-key="key" :columns="columns" :data-source="changes" :pagination="false" />
    <a-alert
      type="warning"
      show-icon
      :message="
        '涉及 ' +
          row.impact.purchases +
          ' 条采购明细、' +
          row.impact.flows +
          ' 条库存流水、' +
          row.impact.other +
          ' 条批次及其他记录'
      "
      description="原单据保留当时的规格。SKU 编码、库存数量和成本均不变。"
    />
    <label>
      纠错原因（必填）
      <a-textarea v-model.trim="reason" :rows="3" :max-length="255" placeholder="请说明原始录入错误及核实依据" />
    </label>
  </catalog-drawer>
</template>
<script>
import CatalogDrawer from './CatalogDrawer'
import AttributeField from './AttributeField'
import { clone, display } from './profile'
export default {
  name: 'CorrectionDrawer',
  components: { CatalogDrawer, AttributeField },
  props: {
    row: { type: Object, required: true },
    group: { type: Object, required: true },
    library: { type: Map, required: true },
    saving: Boolean
  },
  data () {
    return {
      draft: clone({ id: this.row.id, model: this.row.model, values: this.row.values }),
      reason: '',
      columns: [
        { title: '规格属性', dataIndex: 'name' },
        { title: '原值', dataIndex: 'before' },
        { title: '纠正后', dataIndex: 'after' }
      ]
    }
  },
  computed: {
    axes () {
      return this.group.profile.fields.filter(f => f.variant).map(f => f.custom || this.library.get(f.key))
    },
    changes () {
      const name = model => model || this.group.profile.model || '—'
      return [
        { key: '_model', name: '厂家型号', before: name(this.row.model), after: name(this.draft.model) },
        ...this.axes.map(a => ({
          key: a.key,
          name: a.name,
          before: display(a, this.row.values[a.key]),
          after: display(a, this.draft.values[a.key])
        }))
      ]
    }
  },
  methods: {
    submit () {
      if (!this.reason) return this.$message.warning('请填写纠错原因')
      if (this.changes.every(c => c.before === c.after)) return this.$message.warning('请修改需要纠错的字段')
      this.$emit('save', {
        spuId: this.group.id,
        version: this.group.version,
        skuId: this.row.id,
        detail: this.draft,
        impact: this.row.impact,
        reason: this.reason
      })
    }
  }
}
</script>
