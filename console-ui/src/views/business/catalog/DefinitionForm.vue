<template>
  <div class="prd-definition-form">
    <div class="prd-fields definition-basic">
      <label>
        <span>属性名称 <span class="required">*</span></span>
        <a-input v-model.trim="model.name" auto-focus :max-length="64" placeholder="如功率、面板材质" />
      </label>
      <label>
        数据类型
        <a-select v-model="model.type" :disabled="locked" @change="reset">
          <a-select-option v-for="(name, key) in types" :key="key">{{ name }}</a-select-option>
        </a-select>
      </label>
      <label class="definition-status">
        启用
        <a-switch v-model="model.enabled" aria-label="启用属性" />
      </label>
    </div>
    <section v-if="numeric(model.type)" class="definition-rules">
      <h3>数值规则</h3>
      <div class="prd-fields definition-numbers" :class="{ integer: model.type === 'INTEGER' }">
        <label>
          固定单位
          <a-input v-model.trim="model.unit" :disabled="locked" :max-length="16" placeholder="如 W、mm" />
        </label>
        <label v-if="model.type !== 'INTEGER'">
          小数位数
          <a-input-number v-model="model.digits" :min="0" :max="12" :precision="0" />
        </label>
        <label v-for="key in ['min', 'max']" :key="key">
          {{ key === 'min' ? '最小值' : '最大值' }}
          <a-input-number
            v-model="model[key]"
            placeholder="不限"
            :precision="model.type === 'INTEGER' && validIntegerBound(model[key]) ? 0 : undefined"
            @input.native.capture="guardInteger($event, model.type, model[key])"
          />
        </label>
      </div>
      <a-alert v-if="boundsError" type="error" show-icon :message="boundsError" />
    </section>
    <section v-if="enumeration(model.type)" class="definition-rules">
      <h3>枚举选项</h3>
      <div v-for="(o, i) in model.options" :key="o.id" class="definition-option">
        <span>{{ i + 1 }}</span>
        <a-input v-model.trim="o.label" placeholder="选项名称" :aria-label="'选项 ' + (i + 1)" />
        <a-switch v-model="o.enabled" checked-children="启用" un-checked-children="停用" />
        <a-button v-if="!locked" type="link" @click="model.options.splice(i, 1)">移除</a-button>
      </div>
      <a-button block type="dashed" icon="plus" @click="model.options.push({ id: uid(), label: '', enabled: true })">
        添加选项
      </a-button>
    </section>
  </div>
</template>
<script>
import { types, numeric, enumeration, uid, guardInteger, integerBoundsError, validIntegerBound } from './profile'
export default {
  name: 'DefinitionForm',
  props: { model: { type: Object, required: true }, locked: Boolean },
  data: () => ({ types }),
  computed: {
    boundsError () {
      return integerBoundsError(this.model)
    }
  },
  methods: {
    guardInteger,
    validIntegerBound,
    numeric,
    enumeration,
    uid,
    reset () {
      Object.assign(this.model, { unit: '', digits: 0, min: null, max: null, options: [] })
    }
  }
}
</script>
