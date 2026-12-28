<template>
  <div class="variant-form">
    <section>
      <div class="variant-heading">
        <h3>规格信息</h3>
        <div class="variant-toggles">
          <label v-if="!goods">
            允许小数
            <a-switch v-model="item.fractional" :disabled="!editable" aria-label="允许小数" />
          </label>
          <label>
            启用规格
            <a-switch v-model="item.enabled" :disabled="!editable" aria-label="启用规格" />
          </label>
        </div>
      </div>
      <div class="variant-fields">
        <label v-for="attribute in axes" :key="attribute.key">
          <span class="variant-required">{{ attribute.name }}</span>
          <attribute-field
            :attribute="attribute"
            :value="item.values[attribute.key]"
            :disabled="!editable || (item.used && originalKeys.includes(attribute.key))"
            @input="$set(item.values, attribute.key, $event)"
          />
        </label>
        <label>
          独立厂家型号
          <a-input
            v-model.trim="item.model"
            :placeholder="model ? '继承 ' + model : '继承商品型号'"
            :disabled="!editable || item.used"
          />
        </label>
      </div>
    </section>

    <unit-editor :units="item.units" :editable="editable" :priceable="priceable" :existing="!!item.id" />

    <section v-if="goods">
      <div class="variant-heading"><h3>库存设置</h3></div>
      <div class="variant-fields">
        <label>
          出库策略
          <a-select
            :value="item.strategy || undefined"
            :disabled="!editable"
            allow-clear
            :placeholder="defaultStrategy ? '继承商品策略（' + strategy[defaultStrategy] + '）' : '继承默认策略'"
            @change="item.strategy = $event || null"
          >
            <a-select-option v-for="(label, k) in strategy" :key="k">{{ label }}</a-select-option>
          </a-select>
        </label>
        <label v-if="item.trackMaterial">
          余料提醒阈值
          <a-input-number v-model="item.threshold" :disabled="!editable" :min="0" placeholder="留空不提醒" />
        </label>
      </div>
      <div class="variant-fields stock-options">
        <div class="variant-option">
          <div>允许小数<small>出入库数量可填写小数</small></div>
          <a-switch v-model="item.fractional" :disabled="!editable" aria-label="允许小数" />
        </div>
        <div class="variant-option">
          <div>独立余料<small>按卷或按根记录剩余长度</small></div>
          <a-switch v-model="item.trackMaterial" :disabled="!editable" aria-label="独立余料" />
        </div>
      </div>
    </section>

    <section v-if="goods">
      <div class="variant-heading"><h3>质保设置</h3></div>
      <div class="variant-fields">
        <label>
          质保期限（月）
          <a-input-number v-model="item.warrantyMonths" :disabled="!editable" :precision="0" :min="0" />
        </label>
        <div class="variant-option">
          <div>
            一物一码
            <small>{{ supportsCertificate ? '销售出库时按件生成质保二维码' : '允许小数或启用独立余料时不可用' }}</small>
          </div>
          <a-switch v-model="item.certificate" :disabled="!editable || !supportsCertificate" aria-label="一物一码" />
        </div>
      </div>
    </section>
  </div>
</template>
<script>
import { strategy } from '../fields'
import AttributeField from './AttributeField'
import UnitEditor from './UnitEditor'
export default {
  name: 'VariantForm',
  components: { AttributeField, UnitEditor },
  props: {
    item: { type: Object, required: true },
    model: { type: String, required: true },
    defaultStrategy: { type: String, default: '' },
    originalKeys: { type: Array, required: true },
    axes: { type: Array, required: true },
    goods: Boolean,
    editable: Boolean,
    priceable: Boolean
  },
  data: () => ({ strategy }),
  computed: {
    supportsCertificate () {
      return !this.item.fractional && !this.item.trackMaterial
    }
  },
  watch: {
    supportsCertificate (allowed) {
      if (!allowed) this.item.certificate = false
    }
  }
}
</script>

<style lang="less">
.variant-form {
  > section + section {
    margin-top: 24px;
    border-top: 1px solid var(--prd-line);
    padding-top: 20px;
  }
  .variant-heading,
  .variant-option,
  .variant-toggles,
  .variant-toggles label {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
  }
  .variant-heading {
    flex-wrap: wrap;
    margin-bottom: 14px;
    h3 {
      display: flex;
      align-items: center;
      gap: 9px;
      font-size: 16px;
      &::before {
        content: '';
        width: 3px;
        height: 15px;
        border-radius: 2px;
        background: var(--prd-green);
      }
    }
    .ant-btn-link {
      padding: 0;
      height: auto;
      color: var(--prd-green);
    }
  }
  .variant-toggles {
    gap: 20px;
  }
  .variant-fields {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(~'min(200px, 100%)', 1fr));
    gap: 16px 20px;
    > label {
      display: flex;
      flex-direction: column;
      gap: 6px;
      min-width: 0;
      color: #41556d;
      overflow-wrap: anywhere;
    }
    .ant-input-number,
    .ant-select {
      width: 100%;
    }
    .ant-input-affix-wrapper {
      min-width: 0;
    }
  }
  .variant-required::after {
    content: ' *';
    color: #cf4141;
  }
  .variant-option {
    small {
      display: block;
      margin-top: 3px;
    }
    .ant-switch {
      flex-shrink: 0;
    }
  }
  .stock-options {
    margin-top: 16px;
    @media (min-width: 600px) {
      .variant-option:first-child {
        border-right: 1px solid var(--prd-line);
        padding-right: 20px;
      }
    }
  }
}
</style>
