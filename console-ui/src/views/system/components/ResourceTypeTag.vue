<template>
  <span class="node-type" :class="['directory', 'page', 'api'][type]">{{ types[type] }}</span>
</template>

<script>
import { types } from '../menu/tree'

export default {
  name: 'ResourceTypeTag',
  props: { type: { type: Number, required: true } },
  data: () => ({ types })
}
</script>

<style lang="less">
.node-type {
  display: inline-block;
  padding: 0 11px;
  font-size: 12px;
  font-weight: 500;
  line-height: 24px;
  border-radius: 4px;
  &.directory { background: #fff4e2; color: #bc6908; }
  &.page { background: #eaf2ff; color: #2762c9; }
  &.api { background: #e7f7f1; color: #087c5d; }
}
</style>
