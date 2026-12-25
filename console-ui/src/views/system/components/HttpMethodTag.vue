<template>
  <span class="http-method" :class="method.toLowerCase()">{{ method }}</span>
</template>

<script>
export default {
  name: 'HttpMethodTag',
  props: { method: { type: String, required: true } }
}
</script>

<style lang="less">
.http-method {
  display: inline-flex;
  flex: none;
  align-items: center;
  justify-content: center;
  min-width: 52px;
  padding: 0 7px;
  border-radius: 4px;
  color: #326bd3;
  background: #eaf2ff;
  font-size: 11px;
  font-weight: 600;
  line-height: 22px;

  &.post { color: #087c5d; background: #e2f7ef; }
  &.put, &.patch { color: #bc6706; background: #fff3dd; }
  &.delete { color: #e63749; background: #fff0f1; }
}
</style>
