<template>
  <div class="menu-icon-picker">
    <a-popover v-model="open" trigger="click" placement="topLeft">
      <div slot="content" class="menu-icon-panel">
        <icon-selector v-if="open" :value="selected" @change="select" />
      </div>
      <button type="button" class="icon-trigger" :aria-expanded="open" aria-label="选择菜单图标">
        <template v-if="selected">
          <a-icon :type="selected" :component="iconComponent(selected)" />
          <span>{{ iconLabel(selected) }}{{ !value ? '（默认）' : '' }}</span>
        </template>
        <span v-else>选择图标</span>
        <a-icon type="down" />
      </button>
    </a-popover>
    <a-button v-if="value" type="link" @click="select('')">{{ fallback ? '恢复默认' : '清除' }}</a-button>
  </div>
</template>

<script>
import IconSelector from '@/components/IconSelector'
import { iconComponent, iconLabel, defaultMenuIcon } from '@/components/IconSelector/menuIcons'

export default {
  name: 'MenuIconPicker',
  components: { IconSelector },
  props: {
    value: { type: String, default: '' },
    routeName: { type: String, default: '' }
  },
  data: () => ({ open: false }),
  computed: {
    fallback () {
      return defaultMenuIcon(this.routeName)
    },
    selected () {
      return this.value || this.fallback
    }
  },
  methods: {
    iconLabel,
    iconComponent,
    select (type) {
      this.open = false
      this.$emit('input', type)
    }
  }
}
</script>

<style lang="less" scoped>
.menu-icon-picker {
  display: flex;
  .icon-trigger {
    display: flex;
    align-items: center;
    gap: 10px;
    flex: 1;
    min-width: 0;
    height: 36px;
    background: white;
    border: 1px solid #d7dfe9;
    border-radius: 6px;
    padding: 0 11px;
    cursor: pointer;
    &:hover, &[aria-expanded='true'] { border-color: #087c5d; }
    .anticon { font-size: 18px; }
    .anticon-down { margin-left: auto; font-size: 12px; color: #8493a9; }
  }
  .ant-btn-link { padding-right: 0; }
}
.menu-icon-panel { width: ~'min(401px, calc(100vw - 64px))'; }
</style>
