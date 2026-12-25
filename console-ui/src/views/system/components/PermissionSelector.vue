<template>
  <a-select
    :value="value"
    :disabled="disabled"
    :mode="multiple ? 'multiple' : 'default'"
    :get-popup-container="trigger => trigger.parentNode"
    placeholder="请选择或搜索权限"
    show-search
    option-filter-prop="title"
    @change="$emit('input', $event)"
  >
    <a-select-option
      v-for="item in options"
      :key="item.id"
      :value="item.id"
      :title="item.name + ' ' + item.entity"
      :disabled="item.enabled === false"
    >{{ item.name }} · {{ item.entity }}</a-select-option>
  </a-select>
</template>

<script>
export default {
  name: 'PermissionSelector',
  props: {
    options: { type: Array, required: true },
    value: { type: [Number, Array], default: undefined },
    multiple: Boolean,
    disabled: Boolean
  }
}
</script>
