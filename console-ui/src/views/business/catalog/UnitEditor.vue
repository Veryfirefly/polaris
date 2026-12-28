<template>
  <section class="unit-editor">
    <div class="variant-heading">
      <h3>单位与售价</h3>
      <a-button v-if="canManage" type="link" icon="plus" @click="addUnit">添加包装单位</a-button>
    </div>
    <div v-for="(unit, index) in units" :key="index" :class="{ 'package-unit': index }">
      <div class="variant-fields unit-fields">
        <label>
          <span class="variant-required">{{ index ? '包装单位' : '基础单位' }}</span>
          <a-input
            v-model="unit.name"
            :disabled="!canManage || (!index && existing)"
            :placeholder="index ? '如盒、箱' : '如个、米'"
          />
        </label>
        <label v-if="index">
          <span class="variant-required">换算数量</span>
          <a-input-number v-model="unit.factor" :disabled="!canManage" :min="0" title="每包装含基础单位数量" />
        </label>
        <label class="unit-price">
          <span :class="{ 'variant-required': !index }">{{ index ? '包装售价' : '基础零售价' }}（元）</span>
          <a-input-number
            v-model="unit.price"
            :disabled="!priceable"
            :min="0"
            :precision="4"
            :placeholder="index ? '跟随基价' : '请输入售价'"
          />
        </label>
        <label class="unit-barcodes">
          厂家条码
          <a-select v-model="unit.barcodes" :disabled="!editable" mode="tags" placeholder="输入条码，按回车添加多个" />
        </label>
      </div>
      <div v-if="index" class="unit-summary">
        <small>
          1 {{ unit.name || '包装单位' }} = {{ unit.factor || '—' }} {{ units[0].name || '基础单位' }}
          <span v-if="priceOf(unit) != null"> · 售价 ¥ {{ priceOf(unit) }}</span>
        </small>
        <a-button v-if="canManage" type="link" @click="units.splice(index, 1)">移除</a-button>
      </div>
    </div>
  </section>
</template>
<script>
export default {
  name: 'UnitEditor',
  props: { existing: Boolean, editable: Boolean, priceable: Boolean, units: { type: Array, required: true } },
  computed: {
    canManage () {
      return this.editable && this.priceable
    }
  },
  methods: {
    addUnit () {
      this.units.push({ name: '', factor: 1, price: null, barcodes: [] })
    },
    priceOf (unit) {
      if (unit.price != null && unit.price !== '') return unit.price
      const base = this.units[0].price
      return base && unit.factor ? Number((unit.factor * base).toFixed(4)) : null
    }
  }
}
</script>

<style lang="less">
.variant-form .unit-editor {
  .ant-select-selection--multiple {
    min-height: 36px;
    .ant-select-selection__rendered {
      line-height: 34px;
    }
  }
  .package-unit {
    margin-top: 16px;
    padding: 14px 16px 8px;
    border-radius: 8px;
    background: #f5f8fb;
    .unit-fields {
      grid-template-columns: 1fr 1fr 1.2fr 2fr;
      column-gap: 14px;
    }
    .unit-summary {
      display: flex;
      align-items: center;
      justify-content: space-between;
      margin-top: 6px;
      overflow-wrap: anywhere;
      .ant-btn-link {
        padding: 0;
        color: #c43d3d;
      }
    }
  }
  @media (max-width: 720px) {
    .unit-fields,
    .package-unit .unit-fields {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }
    .unit-barcodes,
    .package-unit .unit-price {
      grid-column: span 2;
    }
  }
}
</style>
