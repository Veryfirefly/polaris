<template>
  <div class="biz-fields">
    <label v-for="[key, label, type, hint] in fields.filter(Boolean)" :key="key">
      <span>{{ label }}</span>
      <a-select
        v-if="Array.isArray(type)"
        :value="value[key]"
        allow-clear
        show-search
        option-filter-prop="children"
        @change="set(key, $event)"
      >
        <a-select-option v-for="o in type" :key="o.value" :value="o.value">{{ o.label }}</a-select-option>
      </a-select>
      <a-switch v-else-if="type === 'bool'" :checked="!!value[key]" @change="set(key, $event)" />
      <a-input-number v-else-if="type === 'num'" :value="value[key]" :placeholder="hint" @change="set(key, $event)" />
      <a-input
        v-else
        :value="value[key]"
        :placeholder="hint"
        :type="type || 'text'"
        @input="set(key, $event.target.value)"
      />
    </label>
  </div>
</template>

<script>
export default {
  name: 'BusinessFields',
  props: { fields: { type: Array, required: true }, value: { type: Object, required: true } },
  methods: {
    set (key, val) {
      this.$set(this.value, key, val === undefined || val === '' ? null : val)
      this.$emit('change', key, val)
    }
  }
}
</script>

<style lang="less">
.biz-fields {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(~'min(210px, 100%)', 1fr));
  gap: 18px;
  label {
    display: flex;
    flex-direction: column;
    gap: 7px;
    align-items: flex-start;
    color: #536782;
  }
  .ant-select,
  .ant-input-number,
  .ant-input {
    width: 100%;
  }
}
.biz-row {
  padding: 16px;
  margin: 12px 0;
  border: 1px solid #e1e9f0;
  border-radius: 8px;
  background: #f9fbfc;
}
.biz-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.biz-heading {
  color: #162a42;
  font-weight: 600;
  font-size: 16px;
  margin: 18px 0;
}
.biz-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin: 16px 0 24px;
  > .ant-input-affix-wrapper,
  > .ant-input,
  > .ant-select {
    width: 248px;
    max-width: 100%;
  }
}
</style>
