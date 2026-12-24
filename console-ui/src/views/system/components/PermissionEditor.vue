<template>
  <a-modal
    visible
    centered
    :z-index="1100"
    :title="record.id ? '编辑权限' : '新建权限'"
    :width="540"
    :confirm-loading="busy"
    :ok-text="impact ? '确认并同步' : '保存权限'"
    :cancel-text="impact ? '返回修改' : '取消'"
    @ok="submit"
    @cancel="cancel"
  >
    <div v-if="impact" class="impact-list">
      <a-alert type="warning" show-icon :message="'本次修改将影响 ' + impact.length + ' 个角色，确认后将补齐以下权限'" />
      <div v-for="row in impact" :key="row.roleId">
        <strong>{{ row.roleName }}</strong><span>＋ {{ row.names }}</span>
      </div>
    </div>
    <div v-else class="definition-form">
      <label>权限名称 *</label>
      <a-input v-model.trim="form.name" :max-length="64" placeholder="例如：新增用户" />
      <label>权限码 *</label>
      <a-input v-model.trim="form.entity" :disabled="record.builtin" :max-length="32" placeholder="system:user:create" />
      <label>依赖权限</label>
      <permission-selector v-model="form.dependencyIds" :options="options" multiple />
      <label>权限描述</label>
      <a-textarea v-model="form.description" :rows="3" :max-length="128" />
    </div>
  </a-modal>
</template>

<script>
import PermissionSelector from './PermissionSelector'
import { previewPermission, savePermission } from '@/api/system'

export default {
  name: 'PermissionEditor',
  components: { PermissionSelector },
  props: {
    record: { type: Object, required: true },
    permissions: { type: Array, required: true }
  },
  data () {
    const { id, name, entity, description, dependencyIds = [] } = this.record
    return { form: { id, name, entity, description, dependencyIds: [...dependencyIds] }, busy: false, impact: null }
  },
  computed: {
    options () {
      return this.permissions.filter(p => p.id !== this.record.id)
    }
  },
  methods: {
    cancel () {
      if (this.busy) return
      if (this.impact) this.impact = null
      else this.$emit('close')
    },
    async submit () {
      if (this.busy) return
      if (!this.form.name || !this.form.entity) return this.$message.warning('请填写权限名称和权限码')
      this.busy = true
      try {
        if (this.form.id && !this.impact) {
          const impacts = await previewPermission(this.form)
          if (impacts.length) {
            this.impact = impacts
            return
          }
        }
        const id = await savePermission({ ...this.form, confirmedImpacts: this.impact || [] })
        this.$store.dispatch('GetInfo').catch(() => this.$message.warning('权限已更新，请刷新页面同步账号权限'))
        this.$message.success('权限已保存')
        this.$emit('saved', this.form.id || id)
      } catch (error) {
        this.impact = null
        this.$message.error(error.message)
      } finally {
        this.busy = false
      }
    }
  }
}
</script>

<style lang="less">
.definition-form {
  display: grid;
  gap: 8px;
  color: #28374d;
  label:not(:first-child) { margin-top: 12px; }
  .ant-select { width: 100%; }
}
.impact-list {
  max-height: 58vh;
  overflow: auto;
  > div + div { display: flex; justify-content: space-between; gap: 16px; padding: 14px 0; border-bottom: 1px solid #e7ecf2; }
  span { color: #087c5d; }
}
</style>
