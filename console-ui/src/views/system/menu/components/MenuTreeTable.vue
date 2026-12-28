<template>
  <div class="menu-table" :class="{ compact: rows.length > 10 }">
    <table>
      <colgroup>
        <col v-for="size in [258, 86, 311, 217, 60, 196]" :key="size" :style="{ width: (size / 11.28) + '%' }" />
      </colgroup>
      <thead>
        <tr><th v-for="title in titles" :key="title">{{ title }}</th></tr>
      </thead>
      <tbody>
        <tr v-for="node in rows" :key="node.id" :class="'kind-' + node.type">
          <td>
            <div class="node-name">
              <i
                v-for="(line, depth) in node.parents"
                :key="depth"
                class="branch"
                :class="{ line: depth + 1 < node.parents.length && node.parents[depth + 1], end: depth + 1 === node.parents.length, last: node.last }"
              />
              <div class="node-toggle">
                <button v-if="node.children.length" :aria-expanded="expanded.includes(node.id)" @click="$emit('toggle', node.id)">
                  <a-icon :type="expanded.includes(node.id) ? 'down' : 'right'" />
                </button>
              </div>
              <svg v-if="node.type === 2" class="api-icon" viewBox="0 0 18 18" aria-hidden="true">
                <path d="M5 5L1 9l4 4M13 5l4 4-4 4M11 2L7 16" fill="none" stroke="currentColor" stroke-width="1.4" />
              </svg>
              <a-icon v-else class="node-icon" v-bind="nodeIcon(node)" />
              <span :title="node.title">{{ node.title }}</span>
              <small v-if="isExternalLink(node.path)">外链</small>
              <small v-else-if="node.type === 1">{{ node.childCount }} 个接口</small>
            </div>
          </td>
          <td><resource-type-tag :type="node.type" /></td>
          <td>
            <div class="node-path">
              <http-method-tag v-if="node.method" :method="node.method" />
              <span>{{ node.url || node.path }}</span>
            </div>
          </td>
          <td class="node-code">{{ node.permissionCode || '—' }}</td>
          <td>{{ node.sort }}</td>
          <td>
            <div class="record-actions">
              <button v-if="can('create') && (node.type === 0 || (node.type === 1 && admin && !isExternalLink(node.path)))" @click="$emit('add', node)">新增下级</button>
              <template v-if="canEdit(node)">
                <button v-if="can('update')" @click="$emit('edit', node)">编辑</button>
                <button v-if="can('delete')" class="record-actions__delete" @click="$emit('remove', node)">删除</button>
              </template>
              <span v-else>{{ node.type === 2 ? '仅系统管理员可维护' : '超出权限范围' }}</span>
            </div>
          </td>
        </tr>
        <tr v-if="!rows.length"><td colspan="6" class="no-results">暂无匹配的节点</td></tr>
      </tbody>
    </table>
  </div>
</template>

<script>
import HttpMethodTag from '../../components/HttpMethodTag'
import ResourceTypeTag from '../../components/ResourceTypeTag'
import { isExternalLink } from '@/router/navigation'
import { menuIcon } from '@/components/IconSelector/menuIcons'
import { icons } from '../tree'

export default {
  name: 'MenuTreeTable',
  components: { HttpMethodTag, ResourceTypeTag },
  props: {
    rows: { type: Array, required: true },
    expanded: { type: Array, required: true },
    can: { type: Function, required: true },
    admin: Boolean
  },
  methods: {
    isExternalLink,
    nodeIcon (node) {
      const icon = menuIcon(node) || (isExternalLink(node.path) ? 'link' : icons[node.type])
      return typeof icon === 'string' ? { type: icon } : { component: icon }
    },
    canEdit (node) {
      if (this.admin) return true
      if (node.type === 2) return false
      return !isExternalLink(node.path) || this.$store.getters.roles.includes(node.permissionCode)
    }
  },
  data: () => ({ titles: ['名称', '类型', '路由 / 请求路径', '关联权限码', '排序', '操作'] })
}
</script>

<style lang="less">
.menu-table {
  overflow: auto;
  max-height: clamp(360px, calc(100vh - 326px), 960px);
  color: #28374d;
  border-radius: 7px;
  table { width: 100%; min-width: 1128px; table-layout: fixed; }
  th, td { padding: 0 10px; overflow-wrap: anywhere; }
  th { position: sticky; top: 0; z-index: 1; height: 44px; color: #465770; background: #f4f7fa; text-align: left; font-weight: 500; }
  th:first-child, td:first-child { padding-left: 16px; }
  td { height: 53px; border-bottom: 1px solid #e7ecf2; }
  &.compact {
    td { height: 48px; }
    .node-name, .branch { min-height: 47px; height: 47px; }
  }
  .kind-0 { background: #f9fbfd; }
  tr:hover { background: #f4fbf8; }
  .node-name, .node-path { display: flex; align-items: center; }
  .node-name {
    min-height: 51px;
    font-weight: 500;
    button { padding: 0 9px 0 1px; border: 0; color: #7185a1; background: none; cursor: pointer; font-size: 12px; }
    small { color: #7888a0; font-weight: 400; margin-left: 12px; white-space: nowrap; }
    .node-icon { margin-right: 9px; color: #d77c0b; font-size: 16px; }
    span { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; min-width: 32px; }
  }
  .kind-1 .node-icon { color: #326bd3; }
  .api-icon { flex: 0 0 16px; color: #087c5d; margin-right: 9px; width: 16px; }
  .kind-2 .node-name { font-weight: 400; }
  .branch, .node-toggle { flex: 0 0 22px; }
  .branch + .node-toggle:empty::before { content: ''; display: block; width: 14px; border-top: 1px solid #d7e0ec; }
  .branch {
    position: relative;
    height: 52px;
    &.line::before, &.end::before, &.end::after {
      position: absolute; content: ''; left: 7px; top: 0; bottom: 0; border-left: 1px solid #d7e0ec;
    }
    &.end.last::before { bottom: 50%; }
    &.end::after { top: 50%; width: 15px; border: 0; border-top: 1px solid #d7e0ec; }
  }
  .node-path { gap: 12px; font-size: 13px; line-height: 18px; }
  .node-code { color: #546681; font-size: 13px; }
  .record-actions {
    justify-content: flex-end;
    padding-right: 17px;
    color: #7888a0;
    button { padding: 0; color: #087c5d; background: none; border: 0; cursor: pointer; }
    button + button { margin-left: 10px; padding-left: 10px; border-left: 1px solid #d7dfe9; }
    .record-actions__delete { color: #e63749; }
    display: flex;
    align-items: center;
    line-height: 1;
  }
  .no-results { height: 160px; text-align: center; color: #65748b; }
}
</style>
