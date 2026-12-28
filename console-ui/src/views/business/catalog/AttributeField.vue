<template>
  <div class="attribute-input">
    <template v-if="numeric(attribute.type)">
      <a-input
        v-for="n in filter || attribute.type === 'RANGE' ? 2 : 1"
        :key="n"
        :inputmode="attribute.type === 'INTEGER' ? 'numeric' : 'decimal'"
        :value="value[n - 1]"
        :disabled="disabled"
        :placeholder="filter || attribute.type === 'RANGE' ? (n === 1 ? '最小值' : '最大值') : '请输入数值'"
        :suffix="attribute.unit"
        @input="number(n - 1, $event)"
      />
    </template>
    <a-select
      v-else-if="enumeration(attribute.type) || attribute.type === 'BOOLEAN'"
      :mode="attribute.type === 'MULTIPLE' ? 'multiple' : 'default'"
      :value="attribute.type === 'MULTIPLE' ? value : value[0]"
      :disabled="disabled"
      allow-clear
      placeholder="请选择"
      @change="change"
    >
      <a-select-option
        v-for="option in options"
        :key="option.id"
        :value="option.id"
        :disabled="!filter && !option.enabled"
      >
        {{ option.label }}
      </a-select-option>
    </a-select>
    <a-input
      v-else
      :value="value[0]"
      allow-clear
      :disabled="disabled"
      placeholder="请输入"
      @input="change($event.target.value)"
    />
  </div>
</template>
<script>
import { numeric, enumeration, guardInteger } from './profile'
export default {
  name: 'AttributeField',
  props: {
    attribute: { type: Object, required: true },
    value: { type: Array, default: () => [] },
    disabled: Boolean,
    filter: Boolean
  },
  computed: {
    options () {
      return this.attribute.type === 'BOOLEAN'
        ? [
            { id: 'true', label: '是', enabled: true },
            { id: 'false', label: '否', enabled: true }
          ]
        : this.attribute.options
    }
  },
  methods: {
    guardInteger,
    numeric,
    enumeration,
    number (index, event) {
      if (!this.guardInteger(event, this.attribute.type, this.value[index])) return
      const value = [...this.value]
      if (index === 1 && !value[0]) value[0] = ''
      value[index] = event.target.value.trim()
      this.change(value.some(Boolean) ? value : [])
    },
    change (value) {
      this.$emit('input', Array.isArray(value) ? value : value ? [value] : [])
    }
  }
}
</script>
