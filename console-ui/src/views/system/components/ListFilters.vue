<template>
  <form class="list-filters" @submit.prevent="$emit('search')">
    <label for="list-keyword">关键字</label>
    <a-input
      id="list-keyword"
      class="list-filters__keyword"
      :class="{ 'is-compact': $slots.default }"
      :value="value"
      :placeholder="placeholder"
      allow-clear
      @input="$emit('input', $event.target.value)"
    />
    <slot />
    <div class="list-filters__actions">
      <a-button type="primary" html-type="submit" icon="search">查询</a-button>
      <a-button @click="$emit('reset')">重置</a-button>
    </div>
  </form>
</template>

<script>
export default {
  name: 'ListFilters',
  props: {
    value: { type: String, default: '' },
    placeholder: { type: String, required: true }
  }
}
</script>

<style lang="less">
.list-filters {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 14px;
  margin-bottom: 22px;

  &__keyword { width: 300px; }
  &__keyword.is-compact { width: 260px; }
  label:not(:first-child) { margin-left: 18px; }
  .ant-select { width: 188px; }
  &__actions { display: flex; gap: 10px; margin-left: 10px; }
  .ant-btn-primary { min-width: 88px; }

  @media (max-width: 1020px) {
    display: grid;
    grid-template-columns: auto 1fr;
    label:not(:first-child), &__actions { margin-left: 0; }
    &__keyword, &__keyword.is-compact, .ant-select { width: 100%; }
    &__actions { grid-column: 2; }
  }
}
</style>
