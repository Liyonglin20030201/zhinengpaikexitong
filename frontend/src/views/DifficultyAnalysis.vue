<template>
  <div class="page-container">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><MagicStick /></el-icon>
        课程难度预测分析
      </h2>
      <div class="header-actions">
        <el-button type="primary" @click="updateAllDifficulty">
          <el-icon><Refresh /></el-icon>
          重新预测所有课程难度
        </el-button>
      </div>
    </div>

    <el-row :gutter="20" style="margin-bottom: 20px;">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card" style="background: linear-gradient(135deg, #67c23a 0%, #85ce61 100%);">
          <div class="stat-value">{{ difficultyStats.easy }}</div>
          <div class="stat-label">简单课程</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card" style="background: linear-gradient(135deg, #e6a23c 0%, #ebb563 100%);">
          <div class="stat-value">{{ difficultyStats.medium }}</div>
          <div class="stat-label">中等难度</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card" style="background: linear-gradient(135deg, #f56c6c 0%, #f78989 100%);">
          <div class="stat-value">{{ difficultyStats.hard }}</div>
          <div class="stat-label">困难课程</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card" style="background: linear-gradient(135deg, #409eff 0%, #66b1ff 100%);">
          <div class="stat-value">{{ courses.length }}</div>
          <div class="stat-label">课程总数</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20">
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>
            <span>
              <el-icon><PieChart /></el-icon>
              课程难度分布
            </span>
          </template>
          <div ref="difficultyPieRef" class="chart-container"></div>
        </el-card>
      </el-col>
      
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>
            <span>
              <el-icon><TrendCharts /></el-icon>
              各院系难度分布
            </span>
          </template>
          <div ref="departmentBarRef" class="chart-container"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" style="margin-top: 20px;">
      <template #header>
        <el-row justify="space-between" align="middle">
          <span>
            <el-icon><List /></el-icon>
            课程难度详情
          </span>
          <div>
            <el-select v-model="filterDepartment" placeholder="筛选院系" clearable style="width: 180px; margin-right: 10px;">
              <el-option
                v-for="dept in departments"
                :key="dept"
                :label="dept"
                :value="dept"
              />
            </el-select>
            <el-select v-model="filterDifficulty" placeholder="筛选难度" clearable style="width: 150px;">
              <el-option label="简单(1-2)" :value="[1, 2]" />
              <el-option label="中等(3)" :value="[3]" />
              <el-option label="困难(4-5)" :value="[4, 5]" />
            </el-select>
          </div>
        </el-row>
      </template>

      <el-table :data="filteredCourses" style="width: 100%" v-loading="loading">
        <el-table-column prop="courseCode" label="课程代码" width="120" />
        <el-table-column prop="courseName" label="课程名称" min-width="180" />
        <el-table-column prop="department" label="院系" width="120" />
        <el-table-column prop="courseType" label="课程类型" width="100">
          <template #default="scope">
            <el-tag :type="getCourseTypeTag(scope.row.courseType)" size="small">
              {{ scope.row.courseType }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="credit" label="学分" width="80" align="center" />
        <el-table-column prop="totalHours" label="学时" width="80" align="center" />
        <el-table-column label="难度等级" width="150" align="center">
          <template #default="scope">
            <el-rate
              v-model="scope.row.difficultyLevel"
              disabled
              :max="5"
              :colors="['#67c23a', '#e6a23c', '#f56c6c']"
            />
            <span style="margin-left: 10px; font-size: 12px; color: #909399;">
              ({{ scope.row.difficultyLevel }})
            </span>
          </template>
        </el-table-column>
        <el-table-column label="难度描述" min-width="200">
          <template #default="scope">
            <span>{{ scope.row.difficultyDescription || getDifficultyText(scope.row.difficultyLevel) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="作业负荷因子" width="100" align="center">
          <template #default="scope">
            <el-tag :type="getWorkloadTagType(scope.row.workloadFactor)" size="small">
              {{ scope.row.workloadFactor?.toFixed(2) || '1.00' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="80">
          <template #default="scope">
            <el-button type="primary" link size="small" @click="showDetail(scope.row)">
              <el-icon><View /></el-icon>
              详情
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog
      v-model="detailVisible"
      title="课程难度分析详情"
      width="600px"
    >
      <el-descriptions :column="2" border v-if="currentCourse">
        <el-descriptions-item label="课程代码">{{ currentCourse.courseCode }}</el-descriptions-item>
        <el-descriptions-item label="课程名称">{{ currentCourse.courseName }}</el-descriptions-item>
        <el-descriptions-item label="教师">{{ currentCourse.teacherName }}</el-descriptions-item>
        <el-descriptions-item label="院系">{{ currentCourse.department }}</el-descriptions-item>
        <el-descriptions-item label="课程类型">{{ currentCourse.courseType }}</el-descriptions-item>
        <el-descriptions-item label="学分/学时">{{ currentCourse.credit }} / {{ currentCourse.totalHours }}</el-descriptions-item>
      </el-descriptions>

      <el-divider />

      <h4 style="margin-bottom: 15px;">难度影响因素分析</h4>
      <el-table :data="influenceFactors" style="width: 100%">
        <el-table-column prop="factor" label="影响因素" width="120" />
        <el-table-column prop="value" label="当前值" width="150" />
        <el-table-column prop="description" label="说明" />
      </el-table>

      <el-divider />

      <el-alert
        :title="currentCourse?.difficultyDescription || '暂无难度描述'"
        type="info"
        :closable="false"
        show-icon
      />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { ElMessage, ElMessageBox } from 'element-plus'
import { courseApi } from '@/api'

const courses = ref([])
const loading = ref(false)
const filterDepartment = ref('')
const filterDifficulty = ref(null)
const detailVisible = ref(false)
const currentCourse = ref(null)

const difficultyPieRef = ref(null)
const departmentBarRef = ref(null)
let difficultyPieChart = null
let departmentBarChart = null

const departments = computed(() => {
  const deptSet = new Set(courses.value.map(c => c.department).filter(Boolean))
  return Array.from(deptSet)
})

const difficultyStats = computed(() => {
  const stats = { easy: 0, medium: 0, hard: 0 }
  courses.value.forEach(c => {
    const level = c.difficultyLevel || 3
    if (level <= 2) stats.easy++
    else if (level === 3) stats.medium++
    else stats.hard++
  })
  return stats
})

const filteredCourses = computed(() => {
  let result = [...courses.value]
  
  if (filterDepartment.value) {
    result = result.filter(c => c.department === filterDepartment.value)
  }
  
  if (filterDifficulty.value) {
    result = result.filter(c => filterDifficulty.value.includes(c.difficultyLevel))
  }
  
  return result
})

const influenceFactors = computed(() => {
  if (!currentCourse.value) return []
  
  const typeBaseDifficulty = {
    '必修': 4,
    '专业核心': 5,
    '专业选修': 3,
    '公共必修': 3,
    '公共选修': 2,
    '实验': 2,
    '实践': 2
  }
  
  const typeDesc = {
    '必修': '必修课程难度基准较高',
    '专业核心': '专业核心课难度基准最高',
    '专业选修': '专业选修课难度基准中等',
    '公共必修': '公共必修课难度基准中等',
    '公共选修': '公共选修课难度基准较低',
    '实验': '实验课难度基准较低',
    '实践': '实践课难度基准较低'
  }
  
  const factors = [
    {
      factor: '课程类型',
      value: currentCourse.value.courseType || '未知',
      description: typeDesc[currentCourse.value.courseType] || '基础难度值：3'
    },
    {
      factor: '学分',
      value: `${currentCourse.value.credit} 学分`,
      description: `学分越高，难度因子越大`
    },
    {
      factor: '学时',
      value: `${currentCourse.value.totalHours} 学时`,
      description: `学时越多，课程内容越丰富`
    },
    {
      factor: '核心课程',
      value: currentCourse.value.isCoreCourse ? '是' : '否',
      description: currentCourse.value.isCoreCourse ? '核心课程难度+1' : '非核心课程'
    },
    {
      factor: '先修课程',
      value: currentCourse.value.prerequisiteCourses || '无',
      description: currentCourse.value.prerequisiteCourses ? '有先修课程要求，难度增加' : '无先修要求'
    }
  ]
  
  return factors
})

function getCourseTypeTag(type) {
  const typeMap = {
    '必修': 'danger',
    '专业核心': 'danger',
    '专业选修': 'warning',
    '公共必修': 'primary',
    '公共选修': 'info'
  }
  return typeMap[type] || 'info'
}

function getDifficultyText(level) {
  const texts = {
    1: '简单 - 学习压力小，适合所有学生',
    2: '较易 - 学习压力较小，适合大多数学生',
    3: '中等 - 需要一定的学习投入',
    4: '较难 - 学习压力较大，需要较多时间投入',
    5: '困难 - 学习压力很大，作业量大，建议与其他高难度课程错开'
  }
  return texts[level] || '未知'
}

function getWorkloadTagType(factor) {
  if (!factor) return 'info'
  if (factor >= 1.3) return 'danger'
  if (factor >= 1.0) return 'warning'
  return 'success'
}

async function loadCourses() {
  loading.value = true
  try {
    const res = await courseApi.getAll()
    courses.value = res || []
  } catch (error) {
    ElMessage.error('加载课程列表失败')
  } finally {
    loading.value = false
  }
}

function showDetail(course) {
  currentCourse.value = course
  detailVisible.value = true
}

async function updateAllDifficulty() {
  try {
    await ElMessageBox.confirm(
      '确定要重新预测所有课程的难度吗？这将更新所有课程的难度等级和作业负荷因子。',
      '确认操作',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'info'
      }
    )
    
    await courseApi.updateDifficulty()
    ElMessage.success('难度预测完成')
    await loadCourses()
    await nextTick()
    updateCharts()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('难度预测失败')
    }
  }
}

function initCharts() {
  if (difficultyPieRef.value) {
    difficultyPieChart = echarts.init(difficultyPieRef.value)
  }
  if (departmentBarRef.value) {
    departmentBarChart = echarts.init(departmentBarRef.value)
  }
}

function updateCharts() {
  updatePieChart()
  updateBarChart()
}

function updatePieChart() {
  if (!difficultyPieChart) return
  
  const option = {
    tooltip: {
      trigger: 'item',
      formatter: '{b}: {c}门 ({d}%)'
    },
    legend: {
      orient: 'vertical',
      left: 'left',
      top: 'center'
    },
    series: [
      {
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['60%', '50%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 10,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: true,
          formatter: '{b}\n{c}门'
        },
        data: [
          { value: difficultyStats.value.easy, name: '简单', itemStyle: { color: '#67c23a' } },
          { value: difficultyStats.value.medium, name: '中等', itemStyle: { color: '#e6a23c' } },
          { value: difficultyStats.value.hard, name: '困难', itemStyle: { color: '#f56c6c' } }
        ]
      }
    ]
  }
  
  difficultyPieChart.setOption(option)
}

function updateBarChart() {
  if (!departmentBarChart) return
  
  const deptData = {}
  departments.value.forEach(dept => {
    deptData[dept] = { easy: 0, medium: 0, hard: 0 }
  })
  
  courses.value.forEach(c => {
    const dept = c.department
    if (!deptData[dept]) return
    
    const level = c.difficultyLevel || 3
    if (level <= 2) deptData[dept].easy++
    else if (level === 3) deptData[dept].medium++
    else deptData[dept].hard++
  })
  
  const deptNames = Object.keys(deptData)
  const easyData = deptNames.map(d => deptData[d].easy)
  const mediumData = deptNames.map(d => deptData[d].medium)
  const hardData = deptNames.map(d => deptData[d].hard)
  
  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow'
      }
    },
    legend: {
      data: ['简单', '中等', '困难']
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: deptNames,
      axisLabel: {
        rotate: 30
      }
    },
    yAxis: {
      type: 'value',
      name: '课程数量'
    },
    series: [
      {
        name: '简单',
        type: 'bar',
        stack: 'total',
        itemStyle: { color: '#67c23a' },
        data: easyData
      },
      {
        name: '中等',
        type: 'bar',
        stack: 'total',
        itemStyle: { color: '#e6a23c' },
        data: mediumData
      },
      {
        name: '困难',
        type: 'bar',
        stack: 'total',
        itemStyle: { color: '#f56c6c' },
        data: hardData
      }
    ]
  }
  
  departmentBarChart.setOption(option)
}

onMounted(async () => {
  initCharts()
  await loadCourses()
  await nextTick()
  updateCharts()
})
</script>

<style lang="scss" scoped>
.header-actions {
  display: flex;
  align-items: center;
}

.stat-card {
  color: #fff;
  
  .stat-value {
    font-size: 32px;
    font-weight: bold;
    margin-bottom: 8px;
  }
  
  .stat-label {
    font-size: 14px;
    opacity: 0.9;
  }
}

.chart-container {
  width: 100%;
  height: 350px;
}
</style>
