<template>
  <div :class="prefixCls" class="icon-selector">
    <a-input v-model.trim="keyword" placeholder="搜索图标名称，如 user、商品" allow-clear>
      <a-icon slot="prefix" type="search" />
    </a-input>
    <div class="icon-groups">
      <button
        v-for="group in groups"
        :key="group.key"
        type="button"
        :aria-pressed="!keyword && currentTab === group.key"
        @click="switchGroup(group.key)"
      >{{ group.title }}</button>
    </div>
    <div v-if="visibleIcons.length" :key="keyword || currentTab" class="icon-grid">
      <button
        v-for="type in visibleIcons"
        :key="type"
        type="button"
        :title="iconLabel(type)"
        :aria-label="iconLabel(type)"
        :aria-pressed="value === type"
        @click="$emit('change', type)"
      >
        <a-icon :type="type" :component="iconComponent(type)" />
      </button>
    </div>
    <div v-else class="empty-icons">没有匹配的图标</div>
  </div>
</template>

<script>
import groups from './icons'
import { iconComponent, iconLabel } from './menuIcons'

const allIcons = [...new Set(groups.flatMap(group => group.icons))]

export default {
  name: 'IconSelect',
  model: { prop: 'value', event: 'change' },
  props: {
    prefixCls: { type: String, default: 'ant-pro-icon-selector' },
    value: { type: String, default: '' }
  },
  data () {
    return { groups, currentTab: groups[0].key, keyword: '' }
  },
  computed: {
    visibleIcons () {
      const query = this.keyword.toLowerCase()
      if (!query) return groups.find(group => group.key === this.currentTab).icons
      return allIcons.filter(type => type.includes(query) || iconLabel(type).includes(query))
    }
  },
  watch: {
    value: {
      immediate: true,
      handler (value) {
        const group = groups.find(group => group.icons.includes(value))
        this.currentTab = (group || groups[0]).key
      }
    }
  },
  methods: {
    iconComponent,
    iconLabel,
    switchGroup (key) {
      this.keyword = ''
      this.currentTab = key
    }
  }
}
</script>

<style lang="less" scoped>
.icon-selector {
  button {
    background: none;
    border: 0;
    border-radius: 5px;
    cursor: pointer;
    color: #465970;
    &:hover, &:focus-visible, &[aria-pressed='true'] {
      background: #e7f6f1;
      color: #087c5d;
    }
    &[aria-pressed='true'] {
      box-shadow: inset 0 0 0 1px #087c5d;
    }
  }
  .icon-groups {
    display: flex;
    flex-wrap: wrap;
    gap: 4px;
    margin: 12px 0;
    button { padding: 4px 7px; font-size: 13px; }
  }
  .icon-grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(38px, 1fr));
    gap: 4px;
    max-height: ~'min(248px, 38vh)';
    overflow-y: auto;
    overscroll-behavior: contain;
    button { height: 38px; font-size: 20px; }
  }
  .empty-icons { padding: 24px; text-align: center; color: #65748b; }
}
</style>
