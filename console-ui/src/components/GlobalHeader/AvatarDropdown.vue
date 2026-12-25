<template>
  <a-dropdown v-if="currentUser && currentUser.name" placement="bottomRight" :trigger="['click']">
    <button type="button" class="account-trigger" aria-label="账户菜单">
      <a-avatar :size="34" :src="currentUser.avatar || defaultAvatar" />
      <span>{{ currentUser.name }}</span>
      <a-icon type="down" />
    </button>
    <template v-slot:overlay>
      <a-menu class="ant-pro-drop-down menu" :selected-keys="[]">
        <a-menu-item v-if="menu" key="center" @click="handleToCenter">
          <a-icon type="user" />
          个人中心
        </a-menu-item>
        <a-menu-item v-if="menu" key="settings" @click="handleToSettings">
          <a-icon type="setting" />
          个人设置
        </a-menu-item>
        <a-menu-item key="appearance" @click="$emit('settings')">
          <a-icon type="sliders" />
          界面设置
        </a-menu-item>
        <a-sub-menu key="language">
          <span slot="title"><a-icon type="global" />{{ languages[$i18n.locale] }}</span>
          <a-menu-item v-for="(label, code) in languages" :key="code" @click="$store.dispatch('setLang', code)">
            {{ label }}
          </a-menu-item>
        </a-sub-menu>
        <a-menu-divider />
        <a-menu-item key="logout" @click="handleLogout">
          <a-icon type="logout" />
          退出登录
        </a-menu-item>
      </a-menu>
    </template>
  </a-dropdown>
  <span v-else>
    <a-spin size="small" :style="{ marginLeft: 8, marginRight: 8 }" />
  </span>
</template>

<script>
import { languageLabels } from '@/components/SelectLang'
import defaultAvatar from '@/assets/polaris/avatar.svg'

export default {
  name: 'AvatarDropdown',
  props: {
    currentUser: {
      type: Object,
      default: () => null
    },
    menu: {
      type: Boolean,
      default: true
    }
  },
  data () {
    return { defaultAvatar, languages: languageLabels }
  },
  methods: {
    handleToCenter () {
      this.$router.push({ path: '/account/center' })
    },
    handleToSettings () {
      this.$router.push({ path: '/account/settings' })
    },
    handleLogout () {
      this.$confirm({
        title: '确认退出登录？',
        content: '退出后，需要重新登录才能使用管理系统。',
        class: 'system-confirm',
        icon: 'exclamation-circle',
        width: 400,
        centered: true,
        okText: '退出登录',
        cancelText: '取消',
        onOk: () => this.$store.dispatch('Logout').then(() => this.$router.push({ name: 'login' }))
      })
    }
  }
}
</script>

<style lang="less" scoped>
.account-trigger {
  display: inline-flex;
  align-items: center;
  gap: 11px;
  padding: 0;
  border: 0;
  background: none;
  color: inherit;
  cursor: pointer;

  > span:last-of-type {
    max-width: 150px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .anticon { color: #65748b; font-size: 12px; }
}
</style>
