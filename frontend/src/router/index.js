import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/',
    name: 'Home',
    component: () => import('@/views/Home.vue'),
    meta: { title: '首页' }
  },
  {
    path: '/schedule',
    name: 'Schedule',
    component: () => import('@/views/Schedule.vue'),
    meta: { title: '可视化课表' }
  },
  {
    path: '/selection',
    name: 'Selection',
    component: () => import('@/views/Selection.vue'),
    meta: { title: '选课管理' }
  },
  {
    path: '/recommendation',
    name: 'Recommendation',
    component: () => import('@/views/Recommendation.vue'),
    meta: { title: '智能推荐' }
  },
  {
    path: '/course',
    name: 'Course',
    component: () => import('@/views/Course.vue'),
    meta: { title: '课程管理' }
  },
  {
    path: '/analysis/conflict',
    name: 'ConflictAnalysis',
    component: () => import('@/views/ConflictAnalysis.vue'),
    meta: { title: '课程冲突分析' }
  },
  {
    path: '/analysis/difficulty',
    name: 'DifficultyAnalysis',
    component: () => import('@/views/DifficultyAnalysis.vue'),
    meta: { title: '难度预测分析' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  document.title = `${to.meta.title || '智绘课表'} - 智能排课系统`
  next()
})

export default router
