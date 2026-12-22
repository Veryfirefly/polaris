<template>
  <a-form id="formLogin" class="login-form" :form="form" @submit.prevent="handleSubmit">
    <h1>欢迎登录 Polaris</h1>
    <p>水电门店管理系统</p>

    <a-alert
      v-if="errorMessage"
      type="error"
      show-icon
      closable
      :message="errorMessage"
      @close="errorMessage = ''"
    />
    <a-form-item label="账号" :colon="false">
      <a-input
        v-decorator="['account', { rules: [{ required: true, message: '请输入帐户名或邮箱地址' }] }]"
        size="large"
        autocomplete="username"
        placeholder="请输入账户名"
        auto-focus
      >
        <a-icon slot="prefix" type="user" />
      </a-input>
    </a-form-item>
    <a-form-item label="密码" :colon="false">
      <a-input-password
        v-decorator="['password', { rules: [{ required: true, message: '请输入密码' }], validateTrigger: 'blur' }]"
        size="large"
        autocomplete="current-password"
        placeholder="请输入账户密码"
      >
        <a-icon slot="prefix" type="lock" />
      </a-input-password>
    </a-form-item>

    <div class="login-form__options">
      <a-checkbox v-decorator="['rememberMe', { valuePropName: 'checked' }]">自动登录</a-checkbox>
      <a-dropdown :trigger="['click']" placement="bottomRight">
        <button type="button" aria-label="更多登录选项"><a-icon type="ellipsis" /></button>
        <a-menu slot="overlay">
          <a-menu-item key="recover"><router-link :to="{ name: 'recover' }">忘记密码</router-link></a-menu-item>
          <a-menu-item key="mobile" disabled>手机号登录</a-menu-item>
          <a-menu-item key="register"><router-link disabled :to="{ name: 'register' }">注册账户</router-link></a-menu-item>
        </a-menu>
      </a-dropdown>
    </div>
    <a-button type="primary" html-type="submit" block :loading="submitting">登录</a-button>
  </a-form>
</template>

<script>
import { mapActions } from 'vuex'
import { timeFix } from '@/utils/util'

export default {
  name: 'Login',
  data () {
    return {
      form: this.$form.createForm(this),
      submitting: false,
      errorMessage: ''
    }
  },
  methods: {
    ...mapActions(['Login']),
    handleSubmit () {
      if (this.submitting) return
      this.form.validateFields(['account', 'password'], { force: true }, async (error, values) => {
        if (error) return
        this.submitting = true
        try {
          await this.Login({ account: values.account, password: values.password })
          this.$router.push({ path: '/' })
          this.$notification.success({ message: '欢迎', description: `${timeFix()}，欢迎回来` })
          this.errorMessage = ''
        } catch (err) {
          this.errorMessage = err.message || '登录失败，请稍后重试'
        } finally {
          this.submitting = false
        }
      })
    }
  }
}
</script>

<style lang="less">
.login-form {
  font-family: Inter, -apple-system, 'PingFang SC', 'Microsoft YaHei UI', sans-serif;
  width: 396px;
  max-width: 100%;
  min-height: 448px;
  color: #28374d;

  h1 {
    margin: 0 0 14px;
    font-size: 34px;
    font-weight: 700;
    line-height: 48px;
    color: #0d1b31;
  }

  p {
    margin-bottom: 42px;
    color: #65748b;
    font-size: 16px;
    line-height: 24px;
  }

  .ant-alert, .ant-form-item { margin-bottom: 22px; }
  .ant-form-item-label {
    display: block;
    padding-bottom: 10px;
    line-height: 22px;
    text-align: left;

    label { color: inherit; font-weight: 500; }
    label::before { display: none; }
  }

  .ant-input-affix-wrapper {
    .ant-input { height: 48px; padding-left: 44px; font-size: 15px; }
    .ant-input-prefix, .ant-input-suffix {
      font-size: 18px;
      color: #8b99ab;
    }
    .ant-input-prefix { left: 14px; }
    .ant-input-suffix { right: 14px; }
  }

  &__options {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 40px;
    height: 22px;

    button {
      background: transparent;
      border: 0;
      font-size: 20px;
      padding: 0 4px;
      cursor: pointer;
      color: #65748b;
    }
  }

  .ant-btn { height: 48px; font-size: 16px; font-weight: 500; }

  @media (max-width: 480px) {
    h1 { font-size: 28px; }
    p { margin-bottom: 26px; }
  }
}
</style>
