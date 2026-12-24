<template>
  <div class="permission-group">
    <div class="group-title">
      <button :aria-expanded="!collapsed" @click="$emit('toggle')"><a-icon :type="collapsed ? 'right' : 'down'" /></button>
      <a-checkbox
        :disabled="!available.length"
        :checked="!!count && count === group.items.length"
        :indeterminate="count > 0 && count < group.items.length"
        @change="$emit('select', available, !allAvailableSelected)"
      />
      <button class="group-name" @click="$emit('toggle')">{{ group.name }} <span>{{ count }} / {{ group.items.length }}</span></button>
    </div>
    <template v-if="!collapsed">
      <div
        v-for="item in group.items"
        :key="item.id"
        class="grant-row"
        :class="{ active: current === item.id }"
        @click="$emit('preview', item.id)"
      >
        <div @click.stop>
          <a-checkbox
            :disabled="!editable(item)"
            :checked="checked.includes(item.id)"
            @change="$emit('select', [item.id], $event.target.checked)"
          />
        </div>
        <button :title="item.description || item.name">{{ item.name }} <a-icon v-if="!editable(item)" type="lock" /></button>
        <span>{{ item.entity }}</span>
        <strong>{{ item.apis.length + item.externalLinks.length }} 项</strong>
        <a-icon type="right" />
      </div>
    </template>
  </div>
</template>

<script>
export default {
  name: 'PermissionGroup',
  props: {
    group: { type: Object, required: true },
    checked: { type: Array, required: true },
    current: { type: Number, default: undefined },
    editable: { type: Function, required: true },
    collapsed: Boolean
  },
  computed: {
    count () {
      return this.group.items.filter(p => this.checked.includes(p.id)).length
    },
    available () {
      return this.group.items.filter(this.editable).map(item => item.id)
    },
    allAvailableSelected () {
      return this.available.every(id => this.checked.includes(id))
    }
  }
}
</script>
