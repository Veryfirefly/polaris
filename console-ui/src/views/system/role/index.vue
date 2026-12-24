<template>
  <system-page title="角色管理">
    <a-button v-if="can('create')" slot="actions" type="primary" icon="plus" @click="openCreate">新建角色</a-button>

    <list-filters
      v-model="searchForm.keyword"
      placeholder="角色名称 / 标识"
      @search="handleSearch"
      @reset="handleReset"
    />

    <a-table
      row-key="roleId"
      :columns="columns"
      :data-source="records"
      :loading="loading"
      :pagination="pagination"
      @change="handleTableChange"
    >
      <span slot="permissionCount" slot-scope="ids">{{ Array.isArray(ids) ? ids.length : ids || 0 }} 项</span>

      <status-switch
        slot="status"
        slot-scope="status, record"
        :active="status === 1"
        :disabled="!can('status') || !record.manageable || record.systemAdmin"
        subject="角色"
        warning="禁用后，拥有此角色的用户将立即失去该角色的权限。"
        @confirm="handleStatusChange(record, $event)"
      />

      <record-actions
        slot="action"
        slot-scope="text, record"
        :allow-edit="can('update') && !!record.manageable"
        :allow-delete="can('delete') && !!record.manageable && !record.systemAdmin"
        delete-title="确认删除该角色？"
        @edit="openEdit(record)"
        @delete="handleDelete(record)"
      >
        <button v-if="canAssign && (!record.systemAdmin || $store.getters.userInfo.systemAdmin)" type="button" @click="assignPermissions(record)">分配权限</button>
      </record-actions>
    </a-table>

    <editor-modal
      :title="modal.title"
      :visible="modal.visible"
      :submitting="modal.submitting"
      :width="560"
      @ok="handleSubmit"
      @cancel="closeModal"
    >
      <a-form :form="form">
        <a-form-item label="角色名称">
          <a-input
            :auto-focus="modal.mode === 'create'"
            placeholder="请输入角色名称"
            v-decorator="['name', { rules: [{ required: true, message: '请输入角色名称' }] }]"
          />
        </a-form-item>
        <a-form-item label="角色标识">
          <a-input
            :disabled="modal.mode === 'edit'"
            placeholder="请输入角色标识，如 admin"
            v-decorator="['entity', { rules: [{ required: modal.mode === 'create', message: '请输入角色标识' }] }]"
          />
        </a-form-item>
        <a-form-item label="角色描述">
          <a-textarea
            :rows="3"
            placeholder="请输入角色描述"
            v-decorator="['description']"
          />
        </a-form-item>
      </a-form>
    </editor-modal>
  </system-page>
</template>

<script>
import { listRoles, createRole, updateRole, changeRoleStatus, deleteRole } from '@/api/system'
import SystemPage from '../components/SystemPage'
import ListFilters from '../components/ListFilters'
import StatusSwitch from '../components/StatusSwitch'
import RecordActions from '../components/RecordActions'
import EditorModal from '../components/EditorModal'
import { createPagination, formatTime } from '../records'

export default {
  name: 'SystemRole',
  components: { SystemPage, ListFilters, StatusSwitch, RecordActions, EditorModal },
  data () {
    return {
      form: this.$form.createForm(this),
      loading: false,
      records: [],
      searchForm: { keyword: '' },
      pagination: createPagination(),
      modal: { visible: false, mode: 'create', title: '新建角色', submitting: false, record: null }
    }
  },
  computed: {
    columns () {
      const columns = [
        { title: '角色名称', dataIndex: 'name', width: 146 },
        { title: '角色标识', dataIndex: 'entity', width: 151 },
        { title: '描述', dataIndex: 'description', className: 'record-detail' },
        { title: '权限', dataIndex: 'permissionIds', width: 80, scopedSlots: { customRender: 'permissionCount' } },
        { title: '状态', dataIndex: 'status', width: 95, scopedSlots: { customRender: 'status' } },
        { title: '创建时间', dataIndex: 'createTime', width: 191, className: 'record-detail', customRender: formatTime }
      ]
      if (this.can('update') || this.can('delete') || this.canAssign) {
        columns.push({ title: '操作', width: 229, scopedSlots: { customRender: 'action' } })
      }
      return columns
    },
    canAssign () {
      return this.$store.getters.roles.includes('system:permission:assign')
    }
  },
  mounted () {
    this.loadData()
  },
  methods: {
    can (action) {
      return this.$store.getters.roles.includes('system:role:' + action)
    },
    loadData () {
      this.loading = true
      const { current, pageSize } = this.pagination
      listRoles({
        page: current,
        size: pageSize,
        keyword: this.searchForm.keyword || undefined
      }).then(data => {
        this.records = data.records
        this.pagination.total = data.total
      }).catch(error => {
        this.$message.error(error.message)
      }).finally(() => {
        this.loading = false
      })
    },
    handleSearch () {
      this.pagination.current = 1
      this.loadData()
    },
    handleReset () {
      this.searchForm = { keyword: '' }
      this.handleSearch()
    },
    handleTableChange (pagination) {
      this.pagination.current = pagination.current
      this.pagination.pageSize = pagination.pageSize
      this.loadData()
    },
    openCreate () {
      this.modal = { visible: true, mode: 'create', title: '新建角色', submitting: false, record: null }
      this.$nextTick(() => this.form.resetFields())
    },
    openEdit (record) {
      this.modal = { visible: true, mode: 'edit', title: '编辑角色', submitting: false, record }
      this.$nextTick(() => {
        this.form.setFieldsValue({
          name: record.name,
          entity: record.entity,
          description: record.description
        })
      })
    },
    closeModal () {
      this.modal.visible = false
    },
    handleSubmit () {
      this.form.validateFields((error, values) => {
        if (error) {
          return
        }
        this.modal.submitting = true
        const request = this.modal.mode === 'create'
          ? createRole({ name: values.name, entity: values.entity, description: values.description })
          : updateRole(this.modal.record.roleId, {
            name: values.name,
            description: values.description
          })

        request.then(() => {
          this.$message.success('保存成功')
          this.closeModal()
          this.loadData()
        }).catch(error => {
          this.$message.error(error.message)
        }).finally(() => {
          this.modal.submitting = false
        })
      })
    },
    handleStatusChange (record, checked) {
      changeRoleStatus(record.roleId, checked ? 1 : 0).then(() => {
        this.$message.success(checked ? '已启用' : '已禁用')
        this.loadData()
      }).catch(error => {
        this.$message.error(error.message)
      })
    },
    handleDelete (record) {
      deleteRole(record.roleId).then(() => {
        this.$message.success('删除成功')
        this.loadData()
      }).catch(error => {
        this.$message.error(error.message)
      })
    },
    assignPermissions (record) {
      this.$router.push({ path: '/system/permission', query: { roleId: String(record.roleId) } })
    }
  }
}
</script>

<style lang="less" src="../records.less"></style>
