<template>
  <div v-if="attributes.length" class="prd-common-attributes">
    <span v-for="item in visible" :key="item.key" class="attribute-pair">
      <span>{{ item.name }}</span>
      <strong>{{ item.value }}</strong>
    </span>
    <button
      v-if="!expanded && remaining > 0"
      type="button"
      :aria-expanded="String(showAll)"
      @click.stop="showAll = !showAll"
    >
      {{ showAll ? '收起' : `另 ${remaining} 项` }}
    </button>
  </div>
  <span v-else-if="$slots.default"><slot /></span>
</template>

<script>
import { display } from './profile'

const previewSize = 4

export default {
  name: 'ProductCommonAttributes',
  props: {
    profile: { type: Object, required: true },
    library: { type: Map, required: true },
    expanded: Boolean
  },
  data: () => ({ showAll: false }),
  computed: {
    attributes () {
      const { fields, common } = this.profile
      const items = []
      for (const field of fields) {
        const values = common[field.key]
        if (field.variant || !values || !values.some(v => v != null && String(v).trim())) continue
        const definition = field.custom || this.library.get(field.key)
        if (definition) items.push({ key: field.key, name: definition.name, value: display(definition, values) })
      }
      return items
    },
    remaining () {
      return this.attributes.length - previewSize
    },
    visible () {
      return this.expanded || this.showAll ? this.attributes : this.attributes.slice(0, previewSize)
    }
  }
}
</script>

<style lang="less" scoped>
.prd-common-attributes {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px 8px;
  font-size: 13px;
  line-height: 20px;
  .attribute-pair {
    display: inline-flex;
    gap: 6px;
    padding: 2px 7px;
    color: #52677e;
    background: #f2f5f9;
    border-radius: 4px;
    overflow-wrap: anywhere;
    > span {
      flex-shrink: 0;
      max-width: 8em;
    }
    strong {
      color: var(--prd-ink);
      font-weight: 500;
    }
  }
  button {
    padding: 2px 4px;
    color: var(--prd-green);
    background: transparent;
    border: 0;
    cursor: pointer;
    &:hover {
      text-decoration: underline;
    }
  }
  @media (max-width: 576px) {
    margin-top: 6px;
  }
}
</style>
