<template>
  <div id="userLayout" class="user-layout">
    <aside class="user-layout__scene">
      <router-link to="/" aria-label="Polaris 首页">
        <polaris-brand />
      </router-link>
    </aside>
    <main class="user-layout__content">
      <router-view />
    </main>
  </div>
</template>

<script>
import PolarisBrand from '@/components/PolarisBrand'

export default {
  name: 'UserLayout',
  components: { PolarisBrand },
  mounted () {
    document.body.classList.add('userLayout')
  },
  beforeDestroy () {
    document.body.classList.remove('userLayout')
  }
}
</script>

<style lang="less" scoped>
.user-layout {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  min-height: 100vh;
  background: #fff;

  &__scene {
    position: relative;
    background: #0d1b31 url('~@/assets/polaris/login-scene.svg') center / cover no-repeat;

    a {
      position: absolute;
      top: 5.33%;
      left: 7.22%;
    }

    /deep/ strong {
      font-size: 30px;
      line-height: 42px;
    }
  }

  &__content {
    display: flex;
    justify-content: center;
    align-items: center;
    padding: 48px 32px;
  }

  @media (max-width: 760px) {
    grid-template-columns: 100%;
    grid-template-rows: 26vh 1fr;
    &__scene {
      background-position: center 31%;
      a { top: 16px; left: 20px; }
      /deep/ strong { font-size: 20px; }
      /deep/ img { width: 30px; height: 30px; }
    }
    &__content { padding: 32px 24px; }
  }
}
</style>
