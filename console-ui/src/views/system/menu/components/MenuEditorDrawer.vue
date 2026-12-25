<template>
  <a-drawer visible :title="title" width="min(556px, 100vw)" wrap-class-name="resource-drawer" @close="close">
    <div class="node-fields">
      <div>
        <label class="required">节点类型</label>
        <div class="type-options">
          <button
            v-for="(name, key) in types"
            :key="key"
            :class="{ active: form.type === key }"
            :disabled="!!form.id || (key === 2 && !admin)"
            @click="selectType(key)"
          ><a-icon :type="icons[key]" /> {{ name }}</button>
        </div>
      </div>
      <div>
        <label class="required">{{ api ? '所属菜单' : '上级目录' }}</label>
        <a-select v-model="form.parentId" show-search option-filter-prop="title" placeholder="请选择" :disabled="form.builtin">
          <a-select-option v-if="!api" :value="0">根节点</a-select-option>
          <a-select-option v-for="item in parents" :key="item.id" :value="item.id" :title="item.label">
            <a-icon :type="icons[item.type]" /> {{ item.label }}
          </a-select-option>
        </a-select>
      </div>
      <div class="with-sort">
        <div>
          <label class="required">{{ types[form.type] }}名称</label>
          <a-input v-model.trim="form.title" :max-length="64" placeholder="请输入名称" />
        </div>
        <div>
          <label>排序</label>
          <a-input-number v-model="form.sort" :min="0" :precision="0" />
        </div>
      </div>
      <div>
        <label class="required">{{ api ? '接口' : '路由' }}标识</label>
        <a-input v-model.trim="form.name" :max-length="64" :disabled="form.builtin" placeholder="请输入唯一英文标识" />
      </div>
      <template v-if="api">
        <div class="with-method">
          <div>
            <label class="required">请求方法</label>
            <a-select v-model="form.method" :disabled="form.builtin">
              <a-select-option v-for="method in methods" :key="method" :value="method">{{ method }}</a-select-option>
            </a-select>
          </div>
          <div>
            <label class="required">接口路径</label>
            <a-input v-model.trim="form.url" :max-length="128" :disabled="form.builtin" placeholder="/api/system/users/{userId}" />
            <small>支持路径变量、* 和末尾 **，最具体路径优先</small>
          </div>
        </div>
        <a-alert
          v-if="overlap"
          type="warning"
          show-icon
          message="与现有规则重叠"
          :description="overlap.method + ' ' + overlap.url + ' 也可匹配相同请求。最具体路径优先，同级冲突不可保存。'"
        />
      </template>
      <template v-else>
        <div v-if="form.type === 1 && !form.id">
          <label>跳转方式</label>
          <a-radio-group v-model="external" :disabled="!!form.id" @change="resetDestination">
            <a-radio :value="false">站内页面</a-radio>
            <a-radio :value="true">外部链接</a-radio>
          </a-radio-group>
        </div>
        <div>
          <label class="required">{{ link ? '外链地址' : '路由路径' }}</label>
          <a-input v-model.trim="form.path" :disabled="form.builtin" :max-length="128" :placeholder="link ? 'https://example.com' : '/system/user'" />
          <small v-if="link">拥有所选权限的用户可在侧栏点击此链接，在新标签页打开。</small>
        </div>
        <div v-if="form.type === 1 && !link">
          <label class="required">组件路径</label>
          <a-input v-model.trim="form.component" :disabled="form.builtin" placeholder="system/user/index" />
        </div>
        <div v-if="form.type === 0">
          <label>重定向路径</label>
          <a-input v-model.trim="form.redirect" placeholder="默认打开首个可访问的子菜单" />
        </div>
      </template>
      <div v-if="api || link">
        <button v-if="admin && !form.builtin" class="quick-create" @click="creating = true">＋ 新建权限</button>
        <label class="required">关联权限</label>
        <permission-selector v-model="form.permissionId" :options="availablePermissions" :disabled="form.builtin" />
      </div>
      <template v-if="!api">
        <div>
          <label>菜单图标</label>
          <a-select v-model="form.icon" show-search allow-clear placeholder="选择图标">
            <a-select-option v-for="icon in menuIcons" :key="icon" :value="icon"><a-icon :type="icon" /> {{ icon }}</a-select-option>
          </a-select>
        </div>
        <div>
          <label>显示设置</label>
          <a-checkbox :checked="!form.hidden" :disabled="form.builtin" @change="form.hidden = !$event.target.checked">显示在侧栏</a-checkbox>
          <template v-if="form.type === 1 && !link">
            <a-checkbox v-model="form.cacheable">缓存页面</a-checkbox>
            <a-checkbox v-model="form.hiddenHeader">隐藏页头</a-checkbox>
            <small>页面的访问权限可通过下级接口关联。</small>
          </template>
        </div>
      </template>
      <div v-if="form.type !== 1">
        <label>备注</label>
        <a-input v-model="form.remark" :max-length="128" placeholder="选填" />
      </div>
    </div>
    <div class="node-footer">
      <a-button :disabled="saving" @click="close">取消</a-button>
      <a-button type="primary" :loading="saving" @click="save">{{ form.id ? '保存修改' : title }}</a-button>
    </div>
    <permission-editor v-if="creating" :record="{}" :permissions="permissions" @close="creating = false" @saved="created" />
  </a-drawer>
</template>

<script>
import { isExternalLink } from '@/router/navigation'
import { saveMenu } from '@/api/system'
import PermissionEditor from '../../components/PermissionEditor'
import PermissionSelector from '../../components/PermissionSelector'
import { types, icons, flatten, overlaps } from '../tree'

export default {
  name: 'MenuEditorDrawer',
  components: { PermissionEditor, PermissionSelector },
  props: {
    record: { type: Object, required: true },
    nodes: { type: Array, required: true },
    permissions: { type: Array, required: true },
    admin: Boolean
  },
  data () {
    return {
      types,
      icons,
      saving: false,
      creating: false,
      methods: ['GET', 'POST', 'PUT', 'DELETE', 'PATCH', 'HEAD', 'OPTIONS', 'TRACE'],
      menuIcons: ['cluster', 'link', 'global', 'taobao', 'setting', 'folder', 'user', 'team', 'safety', 'appstore', 'file-text', 'tool', 'shop', 'database', 'audit', 'dashboard'],
      external: isExternalLink(this.record.path),
      form: { path: '', component: '', url: '', method: 'GET', hidden: false, permissionId: undefined, ...this.record }
    }
  },
  computed: {
    title () {
      return (this.form.id ? '编辑' : '新增') + (this.link ? '外链菜单' : types[this.form.type])
    },
    api () {
      return this.form.type === 2
    },
    link () {
      return this.form.type === 1 && this.external
    },
    availablePermissions () {
      if (this.admin) return this.permissions
      const codes = this.$store.getters.roles
      const options = this.permissions.length ? this.permissions : this.nodes.map(node => ({
        id: node.permissionId, entity: node.permissionCode, name: node.title
      }))
      return [...new Map(options.filter(p => p.id && codes.includes(p.entity)).map(p => [p.id, p])).values()]
    },
    parents () {
      const current = this.nodes.find(item => item.id === this.form.id)
      const excluded = current ? flatten([current]).map(node => node.id) : []
      return this.nodes.filter(node => node.type === (this.api ? 1 : 0) && !isExternalLink(node.path) && !excluded.includes(node.id))
    },
    overlap () {
      return this.api && this.nodes.find(node => overlaps(node, this.form))
    }
  },
  methods: {
    close () {
      if (!this.saving) this.$emit('close')
    },
    resetDestination () {
      this.form.path = ''
      this.form.component = ''
      this.form.permissionId = undefined
    },
    selectType (type) {
      if (type === this.form.type) return
      this.external = false
      this.resetDestination()
      if ((type === 2) !== this.api) this.form.parentId = type === 2 ? undefined : 0
      this.form.type = type
    },
    created (id) {
      this.creating = false
      this.$emit('refresh')
      this.form.permissionId = id
    },
    async save () {
      const f = this.form
      if (!f.title || !f.name || f.parentId == null || !(this.api ? f.url : f.path) ||
        ((this.api || this.link) && !f.permissionId) || (f.type === 1 && !this.link && !f.component)) {
        return this.$message.warning('请填写完整的必填项')
      }
      if (this.link && !isExternalLink(f.path)) return this.$message.warning('请输入 HTTP 或 HTTPS 外链地址')
      this.saving = true
      try {
        const { id, type, parentId, title, name, sort, remark } = f
        const details = this.api ? { method: f.method, url: f.url, permissionId: f.permissionId } : {
          path: f.path,
          component: type === 1 && !this.link ? f.component : null,
          permissionId: this.link ? f.permissionId : null,
          redirect: type === 0 ? f.redirect || '' : null,
          icon: f.icon || '',
          hidden: f.hidden,
          cacheable: f.cacheable,
          hiddenHeader: f.hiddenHeader,
          hiddenChildrenInMenu: f.hiddenChildrenInMenu,
          target: this.link ? '_blank' : null
        }
        await saveMenu({ id, type, parentId, title, name, sort, remark, ...details })
        this.$message.success('保存成功')
        this.$emit('saved', parentId)
      } catch (error) {
        this.$message.error(error.message)
      } finally {
        this.saving = false
      }
    }
  }
}
</script>

<style lang="less">
.resource-drawer {
  .ant-drawer-mask { background: rgba(13, 27, 49, .47); }
  .ant-drawer-header { padding: 22px 32px; }
  .ant-drawer-title { font-size: 20px; line-height: 29px; font-weight: 600; }
  .ant-drawer-close { height: 72px; width: 72px; color: #65748b; }
  .ant-drawer-body { padding: 24px 32px; }
  .ant-input, .ant-select-selection--single, .ant-input-number, .ant-btn { height: 36px; }
  .ant-input-number, .ant-select { width: 100%; }
  .ant-input-number-input, .ant-select-selection__rendered { line-height: 34px; }
}
.node-fields {
  display: grid;
  gap: 21px;
  padding-bottom: 76px;
  color: #28374d;
  label:not(.ant-checkbox-wrapper):not(.ant-radio-wrapper) { display: block; margin-bottom: 7px; font-weight: 500; }
  .required::after { content: ' *'; color: #ea4454; }
  small { display: block; font-size: 12px; color: #65748b; margin-top: 6px; }
  .with-sort, .with-method { display: grid; grid-template-columns: 1fr 114px; gap: 18px; }
  .with-method { grid-template-columns: 112px 1fr; }
  .quick-create { float: right; cursor: pointer; background: none; border: 0; color: #087c5d; }
  .ant-checkbox-wrapper { margin: 0 18px 10px 0; }
}
.type-options {
  display: flex;
  padding: 2px;
  background: #f4f7fa;
  border-radius: 6px;
  button { flex: 1; height: 36px; background: none; border: 1px solid transparent; border-radius: 5px; cursor: pointer; }
  button:disabled { cursor: default; color: #8493a9; }
  .active, .active:disabled { color: #087c5d; background: #fff; border-color: #087c5d; font-weight: 600; }
}
.node-footer {
  position: absolute;
  bottom: 0;
  left: 0;
  width: 100%;
  border-top: 1px solid #e7ecf2;
  background: #fff;
  padding: 20px 32px;
  text-align: right;
  .ant-btn { min-width: 72px; margin-left: 12px; }
  .ant-btn-primary { min-width: 104px; }
}
@media (max-width: 560px) {
  .resource-drawer .ant-drawer-body { padding: 20px 16px; }
  .node-fields .with-sort { grid-template-columns: 1fr 76px; }
  .node-fields .with-method { grid-template-columns: 1fr; }
}
</style>
