<template>
  <div class="page-container">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><DataAnalysis /></el-icon>
        课程冲突分析
      </h2>
    </div>

    <el-row :gutter="20" style="margin-bottom: 20px;">
      <el-col :span="8">
        <el-card shadow="never">
          <template #header>
            <span>选择第一门课程</span>
          </template>
          <el-select
            v-model="selectedCourse1"
            placeholder="请选择课程"
            filterable
            style="width: 100%;"
            @change="analyzeConflict"
          >
            <el-option
              v-for="course in courses"
              :key="course.id"
              :label="`${course.courseCode} - ${course.courseName}`"
              :value="course.id"
            />
          </el-select>
        </el-card>
      </el-col>
      <el-col :span="2" style="display: flex; align-items: center; justify-content: center;">
        <el-icon :size="30" style="color: #409eff;"><Plus /></el-icon>
      </el-col>
      <el-col :span="8">
        <el-card shadow="never">
          <template #header>
            <span>选择第二门课程</span>
          </template>
          <el-select
            v-model="selectedCourse2"
            placeholder="请选择课程"
            filterable
            style="width: 100%;"
            @change="analyzeConflict"
          >
            <el-option
              v-for="course in courses"
              :key="course.id"
              :label="`${course.courseCode} - ${course.courseName}`"
              :value="course.id"
              :disabled="course.id === selectedCourse1"
            />
          </el-select>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never">
          <template #header>
            <span>操作</span>
          </template>
          <el-button type="primary" @click="analyzeConflict" :loading="analyzing" style="width: 100%;">
            <el-icon><Search /></el-icon>
            分析冲突
          </el-button>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" v-if="analysisResult">
      <template #header>
        <span>
          <el-icon><Document /></el-icon>
          冲突分析结果
        </span>
      </template>

      <el-row :gutter="20">
        <el-col :span="10">
          <el-card shadow="never" :body-style="{ padding: '20px' }">
            <div class="course-info">
              <div class="course-header">
                <div class="course-code">{{ course1Info?.courseCode }}</div>
                <el-tag :type="getDifficultyTagType(course1Info?.difficultyLevel)" size="large">
                  {{ getDifficultyText(course1Info?.difficultyLevel) }}
                </el-tag>
              </div>
              <div class="course-name">{{ course1Info?.courseName }}</div>
              <div class="course-meta">
                <span>教师: {{ course1Info?.teacherName }}</span>
                <span>学分: {{ course1Info?.credit }}</span>
              </div>
            </div>
          </el-card>
        </el-col>
        
        <el-col :span="4" style="display: flex; align-items: center; justify-content: center;">
          <div class="conflict-indicator" :class="getConflictClass(analysisResult.conflictProbability)">
            <div class="conflict-value">{{ (analysisResult.conflictProbability * 100).toFixed(0) }}%</div>
            <div class="conflict-label">冲突概率</div>
          </div>
        </el-col>
        
        <el-col :span="10">
          <el-card shadow="never" :body-style="{ padding: '20px' }">
            <div class="course-info">
              <div class="course-header">
                <div class="course-code">{{ course2Info?.courseCode }}</div>
                <el-tag :type="getDifficultyTagType(course2Info?.difficultyLevel)" size="large">
                  {{ getDifficultyText(course2Info?.difficultyLevel) }}
                </el-tag>
              </div>
              <div class="course-name">{{ course2Info?.courseName }}</div>
              <div class="course-meta">
                <span>教师: {{ course2Info?.teacherName }}</span>
                <span>学分: {{ course2Info?.credit }}</span>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <el-divider />

      <el-row :gutter="20">
        <el-col :span="12">
          <el-card shadow="never">
            <template #header>
              <span>冲突维度分析</span>
            </template>
            <div ref="conflictChartRef" class="conflict-chart"></div>
          </el-card>
        </el-col>
        
        <el-col :span="12">
          <el-card shadow="never">
            <template #header>
              <span>详细分析</span>
            </template>
            
            <el-table :data="conflictDetails" style="width: 100%">
              <el-table-column prop="name" label="分析维度" width="120" />
              <el-table-column label="得分" width="100">
                <template #default="scope">
                  <el-progress
                    :percentage="(scope.row.score * 100).toFixed(0)"
                    :color="getProgressColor(scope.row.score)"
                    :stroke-width="10"
                  />
                </template>
              </el-table-column>
              <el-table-column prop="weight" label="权重" width="80">
                <template #default="scope">
                  {{ (scope.row.weight * 100).toFixed(0) }}%
                </template>
              </el-table-column>
              <el-table-column prop="description" label="说明" />
            </el-table>
            
            <el-divider />
            
            <el-alert
              :title="analysisResult.suggestion || '暂无特别建议'"
              :type="analysisResult.conflictProbability > 0.7 ? 'error' : (analysisResult.conflictProbability > 0.5 ? 'warning' : 'success')"
              show-icon
              :closable="false"
            >
            </el-alert>
          </el-card>
        </el-col>
      </el-row>
    </el-card>

    <el-card shadow="never" v-else>
      <el-empty description="请选择两门课程进行冲突分析" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { courseApi, conflictPredictionService } from '@/api'

const courses = ref([])
const selectedCourse1 = ref(null)
const selectedCourse2 = ref(null)
const analysisResult = ref(null)
const analyzing = ref(false)
const conflictChartRef = ref(null)
let conflictChart = null

const course1Info = computed(() => {
  return courses.value.find(c => c.id === selectedCourse1.value)
})

const course2Info = computed(() => {
  return courses.value.find(c => c.id === selectedCourse2.value)
})

const conflictDetails = computed(() => {
  if (!analysisResult.value) return []
  return [
    {
      name: '时间冲突',
      score: analysisResult.value.timeConflictScore || 0,
      weight: 0.4,
      description: '检查课程时间是否重叠'
    },
    {
      name: '难度冲突',
      score: analysisResult.value.difficultyConflictScore || 0,
      weight: 0.35,
      description: '评估两门课程的难度组合'
    },
    {
      name: '负荷冲突',
      score: analysisResult.value.workloadConflictScore || 0,
      weight: 0.25,
      description: '评估学分与作业量的总和'
    }
  ]
})

function getDifficultyTagType(level) {
  if (level >= 4) return 'danger'
  if (level >= 3) return 'warning'
  return 'success'
}

function getDifficultyText(level) {
  const texts = { 1: '简单', 2: '较易', 3: '中等', 4: '较难', 5: '困难' }
  return texts[level] || '未知'
}

function getConflictClass(probability) {
  if (probability >= 0.7) return 'high'
  if (probability >= 0.5) return 'medium'
  return 'low'
}

function getProgressColor(score) {
  if (score >= 0.7) return '#f56c6c'
  if (score >= 0.5) return '#e6a23c'
  return '#67c23a'
}

async function loadCourses() {
  try {
    const res = await courseApi.getAll()
    courses.value = res || []
  } catch (error) {
    console.error('加载课程列表失败:', error)
  }
}

async function analyzeConflict() {
  if (!selectedCourse1.value || !selectedCourse2.value) {
    return
  }
  
  analyzing.value = true
  
  try {
    const c1 = courses.value.find(c => c.id === selectedCourse1.value)
    const c2 = courses.value.find(c => c.id === selectedCourse2.value)
    
    if (!c1 || !c2) {
      throw new Error('课程信息不存在')
    }
    
    const timeConflict = calculateTimeConflict(c1, c2)
    const difficultyConflict = calculateDifficultyConflict(c1, c2)
    const workloadConflict = calculateWorkloadConflict(c1, c2)
    
    const totalConflict = timeConflict * 0.4 + difficultyConflict * 0.35 + workloadConflict * 0.25
    
    analysisResult.value = {
      conflictProbability: totalConflict,
      timeConflictScore: timeConflict,
      difficultyConflictScore: difficultyConflict,
      workloadConflictScore: workloadConflict,
      suggestion: generateSuggestion(c1, c2, totalConflict)
    }
    
    await nextTick()
    updateChart()
  } catch (error) {
    console.error('分析冲突失败:', error)
  } finally {
    analyzing.value = false
  }
}

function calculateTimeConflict(c1, c2) {
  const timeFactors = {
    '必修': 0.6,
    '专业核心': 0.7,
    '专业选修': 0.4,
    '公共必修': 0.5,
    '公共选修': 0.3
  }
  
  const f1 = timeFactors[c1.courseType] || 0.5
  const f2 = timeFactors[c2.courseType] || 0.5
  
  return (f1 + f2) / 2
}

function calculateDifficultyConflict(c1, c2) {
  const d1 = c1.difficultyLevel || 3
  const d2 = c2.difficultyLevel || 3
  
  const product = d1 * d2
  const baseScore = product / 25
  
  if (d1 >= 4 && d2 >= 4) {
    return Math.min(1, baseScore + 0.2)
  }
  
  if ((d1 >= 4 && d2 <= 2) || (d2 >= 4 && d1 <= 2)) {
    return Math.max(0, baseScore - 0.1)
  }
  
  return baseScore
}

function calculateWorkloadConflict(c1, c2) {
  const credit1 = c1.credit || 0
  const credit2 = c2.credit || 0
  const total = credit1 + credit2
  
  const maxAcceptable = 8
  
  if (total <= maxAcceptable) {
    return 0.1
  }
  
  const excess = total - maxAcceptable
  const risk = 0.1 + (excess / 10) * 0.9
  
  return Math.min(1, risk)
}

function generateSuggestion(c1, c2, probability) {
  if (probability >= 0.7) {
    return `强烈建议避免同时选择「${c1.courseName}」和「${c2.courseName}」。如果必须选择，请咨询导师并制定详细的学习计划。`
  } else if (probability >= 0.5) {
    return `「${c1.courseName}」与「${c2.courseName}」存在一定冲突风险。建议合理安排学习时间，可考虑将其中一门推迟到其他学期。`
  } else {
    return `「${c1.courseName}」与「${c2.courseName}」组合风险较低，可以同时选择。`
  }
}

function initChart() {
  if (conflictChartRef.value) {
    conflictChart = echarts.init(conflictChartRef.value)
  }
}

function updateChart() {
  if (!conflictChart || !analysisResult.value) return
  
  const option = {
    tooltip: {
      trigger: 'item',
      formatter: '{b}: {c} ({d}%)'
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
          formatter: '{b}\n{c}%'
        },
        data: [
          { 
            value: (analysisResult.value.timeConflictScore * 100).toFixed(1), 
            name: '时间冲突',
            itemStyle: { color: '#5470c6' }
          },
          { 
            value: (analysisResult.value.difficultyConflictScore * 100).toFixed(1), 
            name: '难度冲突',
            itemStyle: { color: '#ee6666' }
          },
          { 
            value: (analysisResult.value.workloadConflictScore * 100).toFixed(1), 
            name: '负荷冲突',
            itemStyle: { color: '#fac858' }
          }
        ]
      }
    ]
  }
  
  conflictChart.setOption(option)
}

watch([selectedCourse1, selectedCourse2], () => {
  analysisResult.value = null
})

onMounted(async () => {
  initChart()
  await loadCourses()
})
</script>

<style lang="scss" scoped>
.course-info {
  .course-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 10px;
    
    .course-code {
      font-size: 24px;
      font-weight: bold;
      color: #409eff;
    }
  }
  
  .course-name {
    font-size: 18px;
    color: #303133;
    margin-bottom: 10px;
  }
  
  .course-meta {
    display: flex;
    gap: 20px;
    color: #606266;
    font-size: 14px;
  }
}

.conflict-indicator {
  text-align: center;
  padding: 20px 30px;
  border-radius: 12px;
  
  &.high {
    background: linear-gradient(135deg, #f56c6c 0%, #f56c6c80 100%);
    color: #fff;
  }
  
  &.medium {
    background: linear-gradient(135deg, #e6a23c 0%, #e6a23c80 100%);
    color: #fff;
  }
  
  &.low {
    background: linear-gradient(135deg, #67c23a 0%, #67c23a80 100%);
    color: #fff;
  }
  
  .conflict-value {
    font-size: 36px;
    font-weight: bold;
    margin-bottom: 5px;
  }
  
  .conflict-label {
    font-size: 14px;
    opacity: 0.9;
  }
}

.conflict-chart {
  width: 100%;
  height: 280px;
}
</style>
