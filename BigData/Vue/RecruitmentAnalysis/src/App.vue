<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()

const menus = [
  { path: '/dashboard', title: '数据总览' },
  { path: '/jobs', title: '岗位分析' },
  { path: '/candidates', title: '求职者画像' },
  { path: '/matches', title: '匹配分析' },
  { path: '/tasks', title: '大数据任务' },
]

const activeMenu = computed(() => route.path)
const currentTitle = computed(() => route.meta.title || '招聘大数据分析平台')

const handleSelect = (path) => {
  router.push(path)
}
</script>

<template>
  <div class="layout-shell">
    <aside class="layout-sidebar">
      <div class="logo-block">
        <h2>招聘大数据分析</h2>
        <p>Vue3 + Spring Boot + Hadoop</p>
      </div>
      <el-menu :default-active="activeMenu" class="menu-panel" @select="handleSelect">
        <el-menu-item v-for="item in menus" :key="item.path" :index="item.path">
          {{ item.title }}
        </el-menu-item>
      </el-menu>
    </aside>
    <main class="layout-main">
      <header class="layout-header">
        <div>
          <h1>{{ currentTitle }}</h1>
          <span>招聘市场多维分析与可视化展示系统</span>
        </div>
      </header>
      <section class="layout-content">
        <router-view />
      </section>
    </main>
  </div>
</template>
