import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      name: 'overview',
      component: () => import('../views/OverviewView.vue'),
      meta: { title: '概览' },
    },
    {
      path: '/targets',
      name: 'targets',
      component: () => import('../views/TargetsView.vue'),
      meta: { title: '目标持仓' },
    },
    {
      path: '/rebalance',
      name: 'rebalance',
      component: () => import('../views/RebalanceView.vue'),
      meta: { title: '计算再平衡' },
    },
    {
      path: '/records',
      name: 'records',
      component: () => import('../views/RecordsView.vue'),
      meta: { title: '历史记录' },
    },
    {
      path: '/settings',
      name: 'settings',
      component: () => import('../views/SettingsView.vue'),
      meta: { title: '设置' },
    },
    {
      path: '/:pathMatch(.*)*',
      redirect: '/',
    },
  ],
})

router.afterEach((to) => {
  const title = typeof to.meta.title === 'string' ? to.meta.title : ''
  document.title = title ? `${title} · 组合再平衡` : '组合再平衡 · Docker 一键启动'
})

export default router
