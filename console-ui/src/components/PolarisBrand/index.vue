<template>
  <span class="polaris-brand">
    <img src="@/assets/logo.svg" alt="Polaris" width="42" height="42">
    <span v-if="!compact" class="polaris-brand__text">
      <strong>Polaris</strong>
      <small v-if="subtitle">水电门店管理系统</small>
    </span>
  </span>
</template>

<script>
export default {
  name: 'PolarisBrand',
  props: {
    compact: Boolean,
    subtitle: Boolean
  }
}
</script>

<style lang="less" scoped>
.polaris-brand {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  vertical-align: middle;
  white-space: nowrap;
  color: #fff;

  img {
    width: 42px;
    height: 42px;
  }

  strong, small {
    display: block;
  }

  strong {
    font: 600 24px/32px Inter, 'Segoe UI', sans-serif;
    letter-spacing: .2px;
  }

  small {
    color: #aac2cf;
    font-size: 12px;
    line-height: 19px;
  }
}
</style>
