<script setup lang="ts">
import { useRoute } from 'vue-router'

const route = useRoute()
</script>

<template>
  <div class="app-shell">
    <header class="app-header">
      <div class="brand">
        <span class="brand-logo">P</span>
        <div class="brand-text">
          <strong>组合再平衡</strong>
          <span>Spring Boot + MySQL + Vue 3 · Docker 一键启动</span>
        </div>
      </div>

      <el-menu :default-active="route.path" mode="horizontal" router :ellipsis="false" class="app-nav">
        <el-menu-item index="/">概览</el-menu-item>
        <el-menu-item index="/targets">目标持仓</el-menu-item>
        <el-menu-item index="/rebalance">计算再平衡</el-menu-item>
        <el-menu-item index="/records">历史记录</el-menu-item>
        <el-menu-item index="/settings">设置</el-menu-item>
      </el-menu>
    </header>

    <main class="app-main">
      <router-view v-slot="{ Component }">
        <!-- 包一层单元素容器：各视图模板是多根节点，transition 只能有一个子元素，
             否则 out-in 过渡时旧视图淡出后新视图不会挂载，切换 tab 会白屏 -->
        <transition name="fade" mode="out-in">
          <div :key="route.path" class="route-view">
            <component :is="Component" />
          </div>
        </transition>
      </router-view>
    </main>

    <footer class="app-footer">
      <span>Docker Compose 一键启动 · 前端 / 后端 / MySQL 全部容器化</span>
    </footer>
  </div>
</template>
