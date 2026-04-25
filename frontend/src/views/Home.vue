<template>
  <div class="page-container">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><House /></el-icon>
        系统首页
      </h2>
    </div>

    <el-row :gutter="20" style="margin-bottom: 20px;">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card" style="background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);">
          <el-row>
            <el-icon :size="40"><Reading /></el-icon>
            <div class="stat-info">
              <div class="stat-value">{{ stats.totalCourses }}</div>
              <div class="stat-label">课程总数</div>
            </div>
          </el-row>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card" style="background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);">
          <el-row>
            <el-icon :size="40"><User /></el-icon>
            <div class="stat-info">
              <div class="stat-value">{{ stats.totalStudents }}</div>
              <div class="stat-label">学生总数</div>
            </div>
          </el-row>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card" style="background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);">
          <el-row>
            <el-icon :size="40"><Edit /></el-icon>
            <div class="stat-info">
              <div class="stat-value">{{ stats.highDifficultyCourses }}</div>
              <div class="stat-label">高难度课程</div>
            </div>
          </el-row>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card" style="background: linear-gradient(135deg, #43e97b 0%, #38f9d7 100%);">
          <el-row>
            <el-icon :size="40"><DataAnalysis /></el-icon>
            <div class="stat-info">
              <div class="stat-value">{{ stats.analysisCount }}</div>
              <div class="stat-label">冲突分析次数</div>
            </div>
          </el-row>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20">
      <el-col :span="16">
        <el-card shadow="never">
          <template #header>
            <span>
              <el-icon><TrendCharts /></el-icon>
              课程难度分布
            </span>
          </template>
          <div ref="difficultyChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="never">
          <template #header>
            <span>
              <el-icon><MagicStick /></el-icon>
              快捷操作
            </span>
          </template>
          <div class="quick-actions">
            <el-button type="primary" size="large" @click="goToSchedule">
              <el-icon><Calendar /></el-icon>
              查看课表
            </el-button>
            <el-button type="success" size="large" @click="goToSelection">
              <el-icon><Edit /></el-icon>
              选课管理
            </el-button>
            <el-button type="warning" size="large" @click="goToRecommendation">
              <el-icon><MagicStick /></el-icon>
              智能推荐
            </el-button>
            <el-button type="info" size="large" @click="goToAnalysis">
              <el-icon><DataAnalysis /></el-icon>
              冲突分析
            </el-button>
          </div>
        </el-card>

        <el-card shadow="never" style="margin-top: 20px;">
          <template #header>
            <span>
              <el-icon><InfoFilled /></el-icon>
              系统说明
            </span>
          </template>
          <div class="system-intro">
            <p><strong>智绘课表</strong>是一款基于AI课程难度预测的大学智能排课系统。</p>
            <ul>
              <li>📚 智能预测课程难度</li>
              <li>⚡ 精准计算课程冲突概率</li>
              <li>🎯 推荐最优排课方案</li>
              <li>📊 可视化课表展示</li>
            </ul>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import { courseApi, studentApi } from '@/api'

const router = useRouter()
const difficultyChartRef = ref(null)
let difficultyChart = null

const stats = ref({
  totalCourses: 0,
  totalStudents: 0,
  highDifficultyCourses: 0,
  analysisCount: 12
})

function goToSchedule() {
  router.push('/schedule')
}

function goToSelection() {
  router.push('/selection')
}

function goToRecommendation() {
  router.push('/recommendation')
}

function goToAnalysis() {
  router.push('/analysis/conflict')
}

function initDifficultyChart() {
  if (difficultyChartRef.value) {
    difficultyChart = echarts.init(difficultyChartRef.value)
  }
}

function updateDifficultyChart() {
  if (!difficultyChart) return

  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow'
      }
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: ['简单', '较易', '中等', '较难', '困难'],
      axisLabel: {
        color: '#606266'
      }
    },
    yAxis: {
      type: 'value',
      axisLabel: {
        color: '#606266'
      }
    },
    series: [
      {
        name: '课程数量',
        type: 'bar',
        barWidth: '50%',
        data: [5, 12, 18, 8, 3],
        itemStyle: {
          color: function(params) {
            const colors = ['#67c23a', '#e6a23c', '#409eff', '#f56c6c', '#f56c6c']
            return colors[params.dataIndex]
          },
          borderRadius: [6, 6, 0, 0]
        },
        label: {
          show: true,
          position: 'top',
          color: '#303133'
        }
      }
    ]
  }

  difficultyChart.setOption(option)
}

async function loadStats() {
  try {
    const courses = await courseApi.getAll()
    stats.value.totalCourses = courses?.length || 0
    stats.value.highDifficultyCourses = courses?.filter(c => c.difficultyLevel >= 4).length || 0
  } catch (error) {
    console.error('加载课程统计失败:', error)
  }

  try {
    const students = await studentApi.getAll()
    stats.value.totalStudents = students?.length || 0
  } catch (error) {
    console.error('加载学生统计失败:', error)
  }
}

onMounted(async () => {
  initDifficultyChart()
  updateDifficultyChart()
  await loadStats()
})
</script>

<style lang="scss" scoped>
.stat-card {
  color: #fff;
  padding: 10px;
  
  .el-row {
    display: flex;
    align-items: center;
  }
  
  .stat-info {
    margin-left: 15px;
  }
  
  .stat-value {
    font-size: 28px;
    font-weight: bold;
    margin-bottom: 5px;
  }
  
  .stat-label {
    font-size: 14px;
    opacity: 0.9;
  }
}

.chart-container {
  width: 100%;
  height: 300px;
}

.quick-actions {
  display: flex;
  flex-direction: column;
  gap: 12px;
  
  .el-button {
    justify-content: flex-start;
    height: 50px;
    font-size: 15px;
    
    .el-icon {
      margin-right: 10px;
    }
  }
}

.system-intro {
  p {
    color: #606266;
    margin-bottom: 15px;
    line-height: 1.6;
  }
  
  ul {
    list-style: none;
    padding: 0;
    
    li {
      padding: 8px 0;
      color: #606266;
      border-bottom: 1px dashed #ebeef5;
      
      &:last-child {
        border-bottom: none;
      }
    }
  }
}
</style>
