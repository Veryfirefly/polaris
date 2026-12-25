<template>
  <section class="system-page">
    <div class="system-page__heading">
      <h1>{{ title }}</h1>
      <slot name="actions" />
    </div>
    <div class="system-panel">
      <slot />
    </div>
  </section>
</template>

<script>
export default {
  name: 'SystemPage',
  props: {
    title: { type: String, required: true }
  }
}
</script>

<style lang="less">
.system-page {
  &__heading {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 20px;

    h1 { margin: 0; font-size: 24px; line-height: 36px; font-weight: 600; }
  }

  .ant-btn { height: 36px; min-width: 72px; box-shadow: none; }
  &__heading .ant-btn { min-width: 118px; }
}

.system-panel {
  padding: 24px;
  background: #fff;
  border-radius: 10px;
  box-shadow: inset 0 0 0 1px #e7ecf2, 0 2px 6px rgba(13, 27, 49, .05);

  .ant-input, .ant-select-selection--single { height: 36px; }
  .ant-select-selection__rendered { line-height: 34px; }
  .ant-select-arrow { color: #65748b; }
}

@media (max-width: 760px) {
  .system-panel { padding: 16px; }
  .system-page__heading { margin-bottom: 16px; }
  .system-page__heading h1 { font-size: 21px; }
}
</style>
