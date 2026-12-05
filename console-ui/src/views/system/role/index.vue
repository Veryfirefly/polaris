<template>
  <a-card :bordered="false">
    <div class="table-page-search-wrapper">
      <a-form layout="inline">
        <a-row :gutter="48">
          <a-col :md="8" :sm="24">
            <a-form-item label="关键字">
              <a-input
                v-model="searchForm.keyword"
                placeholder="角色名称 / 标识"
                allow-clear
                @pressEnter="handleSearch"
              />
            </a-form-item>
          </a-col>
          <a-col :md="8" :sm="24">
            <span class="table-page-search-submitButtons">
              <a-button type="primary" icon="search" @click="handleSearch">查询</a-button>
              <a-button style="margin-left: 8px" @click="handleReset">重置</a-button>
            </span>
          </a-col>
        </a-row>
      </a-form>
    </div>

    <div class="table-operator" style="margin-bottom: 16px" v-if="canManage">
      <a-button type="primary" icon="plus" @click="openCreate">新建角色</a-button>
    </div>

    <a-table
      row-key="roleId"
      size="middle"
      :columns="columns"
      :data-source="records"
      :loading="loading"
      :pagination="pagination"
      @change="handleTableChange"
    >
      <span slot="status" slot-scope="text, record">
        <a-switch
          :checked="text === 1"
          :disabled="!canManage"
          checked-children="启用"
          un-checked-children="禁用"
          @change="checked => handleStatusChange(record, checked)"
        />
      </span>

      <span slot="permissionCount" slot-scope="text">{{ text || 0 }} 项</span>

      <span slot="createTime" slot-scope="text">{{ formatTime(text) }}</span>

      <span slot="action" slot-scope="text, record" v-if="canManage">
        <a @click="openEdit(record)">编辑</a>
        <a-divider type="vertical" />
        <a @click="assignPermissions(record)">分配权限</a>
        <a-divider type="vertical" />
        <a-popconfirm title="确认删除该角色?" @confirm="handleDelete(record)">
          <a class="ant-dropdown-link">删除</a>
        </a-popconfirm>
      </span>
    </a-table>

    <a-modal
      :title="modal.title"
      :visible="modal.visible"
      :confirm-loading="modal.submitting"
      :destroy-on-close="true"
      width="560px"
      @ok="handleSubmit"
      @cancel="closeModal"
    >
      <a-form :form="form">
        <a-form-item label="角色名称" :label-col="labelCol" :wrapper-col="wrapperCol">
          <a-input
            placeholder="请输入角色名称"
            v-decorator="['name', { rules: [{ required: true, message: '请输入角色名称' }] }]"
          />
        </a-form-item>
        <a-form-item label="角色标识" :label-col="labelCol" :wrapper-col="wrapperCol">
          <a-input
            :disabled="modal.mode === 'edit'"
            placeholder="请输入角色标识, 如 admin"
            v-decorator="['entity', { rules: [{ required: modal.mode === 'create', message: '请输入角色标识' }] }]"
          />
        </a-form-item>
        <a-form-item label="角色描述" :label-col="labelCol" :wrapper-col="wrapperCol">
          <a-textarea
            :rows="3"
            placeholder="请输入角色描述"
            v-decorator="['description']"
          />
        </a-form-item>
      </a-form>
    </a-modal>
  </a-card>
</template>

<script>
import { listRoles, createRole, updateRole, changeRoleStatus, deleteRole } from '@/api/system'
import { Modal } from 'ant-design-vue'

export default {
  name: 'SystemRole',
  data () {
    return {
      labelCol: { span: 5 },
      wrapperCol: { span: 17 },
      form: this.$form.createForm(this),
      loading: false,
      records: [],
      searchForm: { keyword: '' },
      pagination: { current: 1, pageSize: 10, total: 0, showSizeChanger: true, showTotal: total => `共 ${total} 条` },
      columns: [
        { title: '角色名称', dataIndex: 'name', width: 180 },
        { title: '角色标识', dataIndex: 'entity', width: 160 },
        { title: '描述', dataIndex: 'description' },
        { title: '权限', dataIndex: 'permissionIds', width: 100, scopedSlots: { customRender: 'permissionCount' } },
        { title: '状态', dataIndex: 'status', width: 110, scopedSlots: { customRender: 'status' } },
        { title: '创建时间', dataIndex: 'createTime', width: 170, scopedSlots: { customRender: 'createTime' } },
        { title: '操作', width: 220, scopedSlots: { customRender: 'action' } }
      ],
      modal: { visible: false, mode: 'create', title: '新建角色', submitting: false, record: null }
    }
  },
  computed: {
    canManage () {
      return this.$store.getters.roles.includes('system:role:manage')
    }
  },
  mounted () {
    this.loadData()
  },
  methods: {
    formatTime (value) {
      return value ? value.replace('T', ' ').substring(0, 19) : '-'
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
          ? createRole({ name: values.name, entity: values.entity, description: values.description, permissionIds: [] })
          : updateRole(this.modal.record.roleId, {
            name: values.name,
            description: values.description,
            permissionIds: this.modal.record.permissionIds || []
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
      Modal.confirm({
        title: checked ? '确认启用该角色?' : '确认禁用该角色?',
        content: checked ? '' : '禁用后该角色下的用户将立即失去其权限.',
        okText: '确定',
        cancelText: '取消',
        onOk: () => this.doStatusChange(record, checked)
      })
    },
    doStatusChange (record, checked) {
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

<style lang="less" scoped>
.table-page-search-wrapper {
  margin-bottom: 16px;
}
</style>
