<template>
  <div v-if="rows.length" class="biz-row">
    <div class="biz-actions">
      <strong>补充预占 · 按基础单位</strong>
      <a-button type="link" @click="toggle">{{ line.distribution ? '恢复自动分配' : '调整分配' }}</a-button>
    </div>
    <div v-for="r in rows" :key="r.id" class="biz-toolbar">
      <strong>{{ r.referenceNo }}</strong>
      <span>缺货 {{ r.shortage }} · 本行关联 {{ r.pending }} · 建议 {{ plan[r.id] || 0 }}</span>
      <a-input-number
        v-if="line.distribution"
        :min="0"
        :max="r.shortage"
        :value="line.distribution[r.id] || 0"
        @change="change(r.id, $event)"
      />
    </div>
    <a-input
      v-if="line.distribution"
      v-model.trim="line.distributionReason"
      placeholder="请填写调整原因，未分配数量将成为可用库存"
    />
    <div v-if="continuous">裁切材料按实际连续长度分配，不拼接。</div>
  </div>
</template>
<script>
import { demandRows, distribute } from './distribution'
export default {
  name: 'ArrivalAllocation',
  props: { line: { type: Object, required: true }, demands: { type: Array, required: true }, continuous: Boolean },
  computed: {
    rows () {
      return demandRows(this.demands, this.line)
    },
    plan () {
      return distribute(this.rows, this.line, this.continuous)
    }
  },
  methods: {
    toggle () {
      this.$set(this.line, 'distribution', this.line.distribution ? null : { ...this.plan })
    },
    change (id, qty) {
      if (qty > 0) this.$set(this.line.distribution, id, qty)
      else this.$delete(this.line.distribution, id)
    }
  }
}
</script>
