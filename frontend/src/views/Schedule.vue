<template>
  <div class="page-container">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><Calendar /></el-icon>
        可视化课表
      </h2>
      <div class="header-actions">
        <el-select v-model="currentSemester" placeholder="选择学期" style="width: 180px; margin-right: 10px;">
          <el-option label="2024-2025学年第一学期" value="2024-2025-1" />
          <el-option label="2024-2025学年第二学期" value="2024-2025-2" />
        </el-select>
        <el-select v-model="selectedStudentId" placeholder="选择学生" style="width: 200px; margin-right: 10px;" filterable>
          <el-option
            v-for="student in students"
            :key="student.id"
            :label="`${student.studentId} - ${student.studentName}`"
            :value="student.id"
          />
        </el-select>
        <el-button type="primary" @click="loadSchedule">
          <el-icon><Refresh /></el-icon>
          刷新课表
        </el-button>
        <el-button @click="loadDemoSchedule" style="margin-left: 10px;">
          <el-icon><View /></el-icon>
          查看演示
        </el-button>
      </div>
    </div>

    <el-row :gutter="20">
      <el-col :span="18">
        <el-card shadow="never" class="schedule-card">
          <template #header>
            <span>
              <el-icon><Grid /></el-icon>
              周课表
              <span v-if="isDemo" style="color: #909399; font-size: 12px; margin-left: 10px;">（演示数据）</span>
            </span>
          </template>
          <div ref="scheduleChartRef" class="schedule-chart"></div>
        </el-card>
      </el-col>
      
      <el-col :span="6">
        <el-card shadow="never" class="legend-card">
          <template #header>
            <span>
              <el-icon><InfoFilled /></el-icon>
              课程列表
            </span>
          </template>
          <div class="course-list">
            <el-empty v-if="selectedCourses.length === 0" description="暂无课程" />
            <div
              v-for="course in selectedCourses"
              :key="course.id"
              class="course-item"
              :style="{ borderLeftColor: course.color }"
            >
              <div class="course-color" :style="{ backgroundColor: course.color }"></div>
              <div class="course-info">
                <div class="course-name">{{ course.courseName }}</div>
                <div class="course-meta">
                  <span>{{ course.courseCode }}</span>
                  <span>{{ course.teacherName }}</span>
                </div>
                <div class="course-tags">
                  <el-tag :type="getDifficultyTagType(course.difficultyLevel)" size="small">
                    难度: {{ getDifficultyText(course.difficultyLevel) }}
                  </el-tag>
                  <el-tag type="info" size="small">{{ course.credit }}学分</el-tag>
                </div>
              </div>
            </div>
          </div>
        </el-card>

        <el-card shadow="never" class="stats-card" style="margin-top: 20px;">
          <template #header>
            <span>
              <el-icon><DataAnalysis /></el-icon>
              课表统计
            </span>
          </template>
          <div class="stats-grid">
            <div class="stat-item">
              <div class="stat-value">{{ totalCredits }}</div>
              <div class="stat-label">总学分</div>
            </div>
            <div class="stat-item">
              <div class="stat-value">{{ selectedCourses.length }}</div>
              <div class="stat-label">课程门数</div>
            </div>
            <div class="stat-item">
              <div class="stat-value">{{ highDifficultyCount }}</div>
              <div class="stat-label">高难度课程</div>
            </div>
            <div class="stat-item">
              <div class="stat-value">{{ totalPeriods }}</div>
              <div class="stat-label">周课时</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick, watch } from 'vue'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import { scheduleApi, studentApi } from '@/api'

const scheduleChartRef = ref(null)
let scheduleChart = null

const currentSemester = ref('2024-2025-1')
const selectedStudentId = ref(null)
const students = ref([])
const scheduleItems = ref([])
const selectedCourses = ref([])
const isDemo = ref(false)

const totalCredits = computed(() => {
  return selectedCourses.value.reduce((sum, c) => sum + (c.credit || 0), 0)
})

const highDifficultyCount = computed(() => {
  return selectedCourses.value.filter(c => c.difficultyLevel >= 4).length
})

const totalPeriods = computed(() => {
  return scheduleItems.value.reduce((sum, item) => {
    return sum + (item.endPeriod - item.startPeriod + 1)
  }, 0)
})

const dayNames = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']
const periodNames = [
  '第1节', '第2节', '第3节', '第4节',
  '第5节', '第6节', '第7节', '第8节',
  '第9节', '第10节'
]

function getDifficultyTagType(level) {
  if (level >= 4) return 'danger'
  if (level >= 3) return 'warning'
  return 'success'
}

function getDifficultyText(level) {
  const texts = {
    1: '简单',
    2: '较易',
    3: '中等',
    4: '较难',
    5: '困难'
  }
  return texts[level] || '未知'
}

function initChart() {
  if (scheduleChartRef.value) {
    scheduleChart = echarts.init(scheduleChartRef.value)
    window.addEventListener('resize', () => scheduleChart.resize())
  }
}

function updateChart() {
  if (!scheduleChart) return

  const data = transformData()
  
  const option = {
    tooltip: {
      trigger: 'item',
      position: 'top',
      formatter: function(params) {
        if (params.data && params.data.value) {
          const item = params.data
          const dayName = dayNames[item.value[0] - 1] || ''
          const periods = []
          for (let i = item.value[1]; i <= item.value[2]; i++) {
            periods.push(periodNames[i - 1])
          }
          return `
            <div style="font-weight: bold; margin-bottom: 5px;">${item.courseName}</div>
            <div>课程代码: ${item.courseCode}</div>
            <div>教师: ${item.teacherName || '-'}</div>
            <div>教室: ${item.classroom || '-'}</div>
            <div>${dayName} ${periods.join('、')}</div>
            <div>难度: ${getDifficultyText(item.difficultyLevel)}</div>
          `
        }
        return ''
      }
    },
    grid: {
      left: 80,
      right: 20,
      top: 60,
      bottom: 40
    },
    xAxis: {
      type: 'category',
      data: dayNames,
      position: 'top',
      axisLine: { lineStyle: { color: '#e4e7ed' } },
      axisLabel: {
        color: '#303133',
        fontSize: 14,
        fontWeight: 'bold'
      },
      splitLine: { show: false }
    },
    yAxis: {
      type: 'category',
      data: periodNames.slice().reverse(),
      axisLine: { lineStyle: { color: '#e4e7ed' } },
      axisLabel: {
        color: '#606266',
        fontSize: 12
      },
      splitLine: {
        show: true,
        lineStyle: {
          color: '#ebeef5',
          type: 'dashed'
        }
      }
    },
    series: [
      {
        type: 'custom',
        renderItem: function(params, api) {
          const categoryIndex = api.value(0) - 1
          const startPeriod = 10 - api.value(1)
          const endPeriod = 10 - api.value(2)
          
          const startPoint = api.coord([categoryIndex, startPeriod])
          const endPoint = api.coord([categoryIndex, endPeriod])
          
          const width = api.size([1, 0])[0] * 0.85
          const height = Math.abs(endPoint[1] - startPoint[1]) * 0.9
          
          const x = startPoint[0] - width / 2
          const y = Math.min(startPoint[1], endPoint[1]) + (Math.abs(endPoint[1] - startPoint[1]) - height) / 2
          
          const item = scheduleItems.value.find(i => 
            i.dayOfWeek === api.value(0) && 
            i.startPeriod === api.value(1) && 
            i.endPeriod === api.value(2) &&
            i.courseCode === params.data.courseCode
          )
          
          const color = item?.color || '#409eff'
          
          return {
            type: 'rect',
            shape: {
              x: x,
              y: y,
              width: width,
              height: height,
              r: 6
            },
            style: {
              fill: color,
              opacity: 0.85
            },
            styleEmphasis: {
              opacity: 1,
              shadowBlur: 10,
              shadowColor: 'rgba(0, 0, 0, 0.3)'
            }
          }
        },
        data: data,
        encode: {
          x: 0,
          y: [1, 2]
        }
      },
      {
        type: 'custom',
        renderItem: function(params, api) {
          const categoryIndex = api.value(0) - 1
          const startPeriod = 10 - api.value(1)
          const endPeriod = 10 - api.value(2)
          
          const startPoint = api.coord([categoryIndex, startPeriod])
          const endPoint = api.coord([categoryIndex, endPeriod])
          
          const width = api.size([1, 0])[0] * 0.85
          const height = Math.abs(endPoint[1] - startPoint[1]) * 0.9
          
          const x = startPoint[0] - width / 2
          const y = Math.min(startPoint[1], endPoint[1]) + (Math.abs(endPoint[1] - startPoint[1]) - height) / 2
          
          const fontSize = height > 60 ? 12 : (height > 40 ? 11 : 10)
          
          return {
            type: 'text',
            style: {
              x: x + width / 2,
              y: y + height / 2,
              text: params.data.courseName,
              textAlign: 'center',
              textVerticalAlign: 'middle',
              fill: '#fff',
              fontSize: fontSize,
              fontWeight: 'bold'
            }
          }
        },
        data: data,
        silent: true
      },
      {
        type: 'custom',
        renderItem: function(params, api) {
          const categoryIndex = api.value(0) - 1
          const startPeriod = 10 - api.value(1)
          const endPeriod = 10 - api.value(2)
          
          const startPoint = api.coord([categoryIndex, startPeriod])
          const endPoint = api.coord([categoryIndex, endPeriod])
          
          const width = api.size([1, 0])[0] * 0.85
          const height = Math.abs(endPoint[1] - startPoint[1]) * 0.9
          
          const x = startPoint[0] - width / 2
          const y = Math.min(startPoint[1], endPoint[1]) + (Math.abs(endPoint[1] - startPoint[1]) - height) / 2
          
          if (height < 50) return null
          
          return {
            type: 'text',
            style: {
              x: x + width / 2,
              y: y + height / 2 + 16,
              text: params.data.classroom || '',
              textAlign: 'center',
              textVerticalAlign: 'middle',
              fill: 'rgba(255, 255, 255, 0.85)',
              fontSize: 10
            }
          }
        },
        data: data,
        silent: true
      }
    ]
  }

  scheduleChart.setOption(option)
}

function transformData() {
  return scheduleItems.value.map(item => ({
    value: [item.dayOfWeek, item.startPeriod, item.endPeriod],
    courseId: item.courseId,
    courseCode: item.courseCode,
    courseName: item.courseName,
    teacherName: item.teacherName,
    classroom: item.classroom,
    difficultyLevel: item.difficultyLevel,
    color: item.color,
    weekType: item.weekType,
    itemStyle: {
      color: item.color
    }
  }))
}

async function loadStudents() {
  try {
    const res = await studentApi.getAll()
    students.value = res || []
    if (students.value.length > 0 && !selectedStudentId.value) {
      selectedStudentId.value = students.value[0].id
    }
  } catch (error) {
    console.error('加载学生列表失败:', error)
  }
}

async function loadSchedule() {
  if (!selectedStudentId.value) {
    ElMessage.warning('请先选择学生')
    return
  }
  
  try {
    isDemo.value = false
    const res = await scheduleApi.getByStudent(selectedStudentId.value, currentSemester.value)
    scheduleItems.value = res.scheduleItems || []
    selectedCourses.value = res.selectedCourses || []
    
    await nextTick()
    updateChart()
    
    ElMessage.success('课表加载成功')
  } catch (error) {
    ElMessage.error('加载课表失败')
  }
}

async function loadDemoSchedule() {
  try {
    isDemo.value = true
    const res = await scheduleApi.getDemo()
    scheduleItems.value = res.scheduleItems || []
    
    const courseMap = {}
    scheduleItems.value.forEach(item => {
      if (!courseMap[item.courseCode]) {
        courseMap[item.courseCode] = {
          id: item.courseCode,
          courseCode: item.courseCode,
          courseName: item.courseName,
          teacherName: item.teacherName,
          credit: 0,
          difficultyLevel: item.difficultyLevel,
          color: item.color
        }
      }
    })
    selectedCourses.value = Object.values(courseMap)
    
    await nextTick()
    updateChart()
    
    ElMessage.success('演示课表加载成功')
  } catch (error) {
    ElMessage.error('加载演示课表失败')
  }
}

watch(selectedStudentId, () => {
  if (selectedStudentId.value) {
    loadSchedule()
  }
})

onMounted(async () => {
  initChart()
  await loadStudents()
  await loadDemoSchedule()
})
</script>

<style lang="scss" scoped>
.header-actions {
  display: flex;
  align-items: center;
}

.schedule-card,
.legend-card,
.stats-card {
  :deep(.el-card__header) {
    padding: 15px 20px;
    font-weight: bold;
    color: #303133;
  }
  
  :deep(.el-card__body) {
    padding: 20px;
  }
}

.schedule-chart {
  width: 100%;
  height: 550px;
}

.course-list {
  max-height: 400px;
  overflow-y: auto;
  
  .course-item {
    display: flex;
    padding: 12px;
    margin-bottom: 10px;
    background: #f5f7fa;
    border-radius: 6px;
    border-left: 4px solid #409eff;
    
    &:last-child {
      margin-bottom: 0;
    }
    
    .course-color {
      width: 6px;
      border-radius: 3px;
      margin-right: 10px;
    }
    
    .course-info {
      flex: 1;
      
      .course-name {
        font-weight: bold;
        color: #303133;
        margin-bottom: 4px;
        font-size: 14px;
      }
      
      .course-meta {
        display: flex;
        gap: 10px;
        font-size: 12px;
        color: #606266;
        margin-bottom: 6px;
      }
      
      .course-tags {
        display: flex;
        gap: 6px;
        flex-wrap: wrap;
      }
    }
  }
}

.stats-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 15px;
  
  .stat-item {
    text-align: center;
    padding: 15px;
    background: linear-gradient(135deg, #f5f7fa 0%, #e4e7ed 100%);
    border-radius: 8px;
    
    .stat-value {
      font-size: 28px;
      font-weight: bold;
      color: #409eff;
      margin-bottom: 5px;
    }
    
    .stat-label {
      font-size: 12px;
      color: #606266;
    }
  }
}
</style>
