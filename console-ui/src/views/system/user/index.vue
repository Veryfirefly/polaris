<template>
  <a-card :bordered="false">
    <div class="table-page-search-wrapper">
      <a-form layout="inline">
        <a-row :gutter="48">
          <a-col :md="8" :sm="24">
            <a-form-item label="关键字">
              <a-input
                v-model="searchForm.keyword"
                placeholder="账号 / 昵称"
                allow-clear
                @pressEnter="handleSearch"
              />
            </a-form-item>
          </a-col>
          <a-col :md="8" :sm="24">
            <a-form-item label="状态">
              <a-select v-model="searchForm.status" placeholder="全部" allow-clear style="width: 100%">
                <a-select-option :value="1">正常</a-select-option>
                <a-select-option :value="0">冻结</a-select-option>
                <a-select-option :value="2">未激活</a-select-option>
              </a-select>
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
      <a-button type="primary" icon="plus" @click="openCreate">新建用户</a-button>
    </div>

    <a-table
      row-key="userId"
      size="middle"
      :columns="columns"
      :data-source="records"
      :loading="loading"
      :pagination="pagination"
      @change="handleTableChange"
    >
      <span slot="roleNames" slot-scope="text">
        <a-tag v-for="name in (text || [])" :key="name" color="blue">{{ name }}</a-tag>
        <span v-if="!text || text.length === 0">-</span>
      </span>

      <span slot="status" slot-scope="text, record">
        <a-switch
          :checked="text === 1"
          :disabled="!canManage || isSelf(record)"
          checked-children="正常"
          un-checked-children="冻结"
          @change="checked => handleStatusChange(record, checked)"
        />
      </span>

      <span slot="createTime" slot-scope="text">{{ formatTime(text) }}</span>

      <span slot="action" slot-scope="text, record" v-if="canManage">
        <a @click="openEdit(record)">编辑</a>
        <a-divider type="vertical" v-if="!isSelf(record)" />
        <a-popconfirm v-if="!isSelf(record)" title="确认删除该用户?" @confirm="handleDelete(record)">
          <a class="ant-dropdown-link">删除</a>
        </a-popconfirm>
      </span>
    </a-table>

    <a-modal
      :title="modal.title"
      :visible="modal.visible"
      :confirm-loading="modal.submitting"
      :destroy-on-close="true"
      width="640px"
      @ok="handleSubmit"
      @cancel="closeModal"
    >
      <a-form :form="form">
        <a-form-item label="账号" :label-col="labelCol" :wrapper-col="wrapperCol">
          <a-input
            :disabled="modal.mode === 'edit'"
            placeholder="6-20位字母或数字"
            v-decorator="['account', { rules: [{ required: modal.mode === 'create', message: '请输入账号' }] }]"
          />
        </a-form-item>
        <a-form-item
          v-if="modal.mode === 'create'"
          label="初始密码"
          :label-col="labelCol"
          :wrapper-col="wrapperCol"
        >
          <a-input-password
            placeholder="请输入初始密码"
            v-decorator="['password', { rules: [{ required: true, message: '请输入初始密码' }] }]"
          />
        </a-form-item>
        <a-form-item label="昵称" :label-col="labelCol" :wrapper-col="wrapperCol">
          <a-input
            placeholder="请输入昵称"
            v-decorator="['nickname', { rules: [{ required: true, message: '请输入昵称' }] }]"
          />
        </a-form-item>
        <a-form-item label="邮箱" :label-col="labelCol" :wrapper-col="wrapperCol">
          <a-input placeholder="请输入邮箱" v-decorator="['email']" />
        </a-form-item>
        <a-form-item label="手机号" :label-col="labelCol" :wrapper-col="wrapperCol">
          <a-input placeholder="请输入手机号" v-decorator="['contact']" />
        </a-form-item>
        <a-form-item label="联系地址" :label-col="labelCol" :wrapper-col="wrapperCol">
          <a-input placeholder="请输入联系地址" v-decorator="['address']" />
        </a-form-item>
        <a-form-item label="角色" :label-col="labelCol" :wrapper-col="wrapperCol">
          <a-select mode="multiple" placeholder="请选择角色" v-decorator="['roleIds']">
            <a-select-option v-for="role in allRoles" :key="role.roleId" :value="role.roleId">
              {{ role.name }}
            </a-select-option>
          </a-select>
        </a-form-item>
      </a-form>
    </a-modal>
  </a-card>
</template>

<script>
import { listUsers, createUser, updateUser, changeUserStatus, deleteUser, listAllRoles } from '@/api/system'
import { Modal } from 'ant-design-vue'

const STATUS_TEXT = { 0: '冻结', 1: '正常', 2: '未激活' }

export default {
  name: 'SystemUser',
  data () {
    return {
      labelCol: { span: 5 },
      wrapperCol: { span: 17 },
      form: this.$form.createForm(this),
      loading: false,
      records: [],
      allRoles: [],
      searchForm: { keyword: '', status: undefined },
      pagination: { current: 1, pageSize: 10, total: 0, showSizeChanger: true, showTotal: total => `共 ${total} 条` },
      columns: [
        { title: '账号', dataIndex: 'account', width: 140 },
        { title: '昵称', dataIndex: 'nickname', width: 140 },
        { title: '角色', dataIndex: 'roleNames', scopedSlots: { customRender: 'roleNames' } },
        { title: '邮箱', dataIndex: 'email', width: 200 },
        { title: '手机号', dataIndex: 'contact', width: 140 },
        { title: '状态', dataIndex: 'status', width: 110, scopedSlots: { customRender: 'status' } },
        { title: '创建时间', dataIndex: 'createTime', width: 170, scopedSlots: { customRender: 'createTime' } },
        { title: '操作', width: 140, scopedSlots: { customRender: 'action' } }
      ],
      modal: { visible: false, mode: 'create', title: '新建用户', submitting: false, record: null }
    }
  },
  computed: {
    canManage () {
      return this.$store.getters.roles.includes('system:user:manage')
    },
    currentUserId () {
      const userInfo = this.$store.getters.userInfo || {}
      return userInfo.userId
    }
  },
  mounted () {
    this.loadData()
    this.loadRoles()
  },
  methods: {
    statusLabel (status) {
      return STATUS_TEXT[status] || '未知'
    },
    formatTime (value) {
      return value ? value.replace('T', ' ').substring(0, 19) : '-'
    },
    loadData () {
      this.loading = true
      const { current, pageSize } = this.pagination
      listUsers({
        page: current,
        size: pageSize,
        keyword: this.searchForm.keyword || undefined,
        status: this.searchForm.status
      }).then(data => {
        this.records = data.records
        this.pagination.total = data.total
      }).catch(error => {
        this.$message.error(error.message)
      }).finally(() => {
        this.loading = false
      })
    },
    loadRoles () {
      listAllRoles().then(data => {
        this.allRoles = data
      }).catch(() => {})
    },
    handleSearch () {
      this.pagination.current = 1
      this.loadData()
    },
    handleReset () {
      this.searchForm = { keyword: '', status: undefined }
      this.handleSearch()
    },
    handleTableChange (pagination) {
      this.pagination.current = pagination.current
      this.pagination.pageSize = pagination.pageSize
      this.loadData()
    },
    openCreate () {
      this.modal = { visible: true, mode: 'create', title: '新建用户', submitting: false, record: null }
      this.$nextTick(() => this.form.resetFields())
    },
    openEdit (record) {
      this.modal = { visible: true, mode: 'edit', title: '编辑用户', submitting: false, record }
      this.$nextTick(() => {
        this.form.setFieldsValue({
          account: record.account,
          nickname: record.nickname,
          email: record.email,
          contact: record.contact,
          address: record.address,
          roleIds: record.roleIds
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
          ? createUser({
            account: values.account,
            password: values.password,
            nickname: values.nickname,
            email: values.email,
            contact: values.contact,
            address: values.address,
            roleIds: values.roleIds || []
          })
          : updateUser(this.modal.record.userId, {
            nickname: values.nickname,
            email: values.email,
            contact: values.contact,
            address: values.address,
            roleIds: values.roleIds || []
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
    isSelf (record) {
      return this.currentUserId !== undefined && this.currentUserId === record.userId
    },
    handleStatusChange (record, checked) {
      if (this.isSelf(record)) {
        this.$message.warning('不能修改当前登录用户的状态')
        return
      }
      Modal.confirm({
        title: checked ? '确认启用该用户?' : '确认冻结该用户?',
        content: checked ? '' : '冻结后该用户将立即下线, 且无法登录.',
        okText: '确定',
        cancelText: '取消',
        onOk: () => this.doStatusChange(record, checked)
      })
    },
    doStatusChange (record, checked) {
      changeUserStatus(record.userId, checked ? 1 : 0).then(() => {
        this.$message.success(checked ? '已启用' : '已冻结')
        this.loadData()
      }).catch(error => {
        this.$message.error(error.message)
      })
    },
    handleDelete (record) {
      deleteUser(record.userId).then(() => {
        this.$message.success('删除成功')
        this.loadData()
      }).catch(error => {
        this.$message.error(error.message)
      })
    }
  }
}
</script>

<style lang="less" scoped>
.table-page-search-wrapper {
  margin-bottom: 16px;
}
</style>
