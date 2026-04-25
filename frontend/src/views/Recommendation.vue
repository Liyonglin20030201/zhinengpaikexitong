<template>
  <div class="page-container">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><MagicStick /></el-icon>
        智能排课推荐
      </h2>
      <div class="header-actions">
        <el-select v-model="currentStudentId" placeholder="选择学生" style="width: 200px; margin-right: 10px;" filterable>
          <el-option
            v-for="student in students"
            :key="student.id"
            :label="`${student.studentId} - ${student.studentName}`"
            :value="student.id"
          />
        </el-select>
        <el-select v-model="currentSemester" placeholder="选择学期" style="width: 180px; margin-right: 10px;">
          <el-option label="2024-2025学年第一学期" value="2024-2025-1" />
          <el-option label="2024-2025学年第二学期" value="2024-2025-2" />
        </el-select>
        <el-button type="primary" @click="generateRecommendations" :loading="generating">
          <el-icon><MagicStick /></el-icon>
          生成推荐
        </el-button>
      </div>
    </div>

    <el-alert
      v-if="recommendations.length === 0 && !generating"
      type="info"
      :closable="false"
      style="margin-bottom: 20px;"
    >
      <template #title>
        <span>请先在「选课管理」中添加意向课程，然后点击「生成推荐」按钮</span>
      </template>
    </el-alert>

    <el-row :gutter="20" v-if="recommendations.length > 0">
      <el-col :span="8">
        <el-card shadow="never">
          <template #header>
            <span>
              <el-icon><List /></el-icon>
              推荐方案列表
            </span>
          </template>
          <div class="recommendation-list">
            <div
              v-for="(rec, index) in recommendations"
              :key="index"
              class="recommendation-item"
              :class="{ active: currentRecommendationIndex === index }"
              @click="selectRecommendation(index)"
            >
              <div class="rec-header">
                <span class="rec-name">{{ rec.recommendationName }}</span>
                <el-tag :type="getRecommendationTagType(rec.recommendationScore)" size="small">
                  评分: {{ (rec.recommendationScore * 100).toFixed(0) }}分
                </el-tag>
              </div>
              <div class="rec-stats">
                <span>学分: {{ rec.totalCredits }}</span>
                <span>课程: {{ rec.selectedCourses?.length || 0 }}门</span>
                <span>难度: {{ rec.averageDifficulty?.toFixed(1) || '-' }}</span>
              </div>
              <el-progress
                :percentage="(rec.recommendationScore * 100).toFixed(0)"
                :color="getProgressColor(rec.recommendationScore)"
                :stroke-width="8"
                style="margin-top: 10px;"
              />
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="16">
        <el-card shadow="never" v-if="currentRecommendation">
          <template #header>
            <el-row justify="space-between" align="middle">
              <span>
                <el-icon><Document /></el-icon>
                方案详情
              </span>
              <el-button type="success" @click="saveRecommendation">
                <el-icon><Check /></el-icon>
                保存方案
              </el-button>
            </el-row>
          </template>

          <el-row :gutter="20" style="margin-bottom: 20px;">
            <el-col :span="6">
              <div class="stat-box" style="background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);">
                <div class="stat-value">{{ currentRecommendation.totalCredits }}</div>
                <div class="stat-label">总学分</div>
              </div>
            </el-col>
            <el-col :span="6">
              <div class="stat-box" style="background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);">
                <div class="stat-value">{{ currentRecommendation.selectedCourses?.length || 0 }}</div>
                <div class="stat-label">课程门数</div>
              </div>
            </el-col>
            <el-col :span="6">
              <div class="stat-box" style="background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);">
                <div class="stat-value">{{ currentRecommendation.averageDifficulty?.toFixed(1) || '-' }}</div>
                <div class="stat-label">平均难度</div>
              </div>
            </el-col>
            <el-col :span="6">
              <div class="stat-box" style="background: linear-gradient(135deg, #43e97b 0%, #38f9d7 100%);">
                <div class="stat-value">{{ (currentRecommendation.workloadBalanceScore * 100).toFixed(0) }}%</div>
                <div class="stat-label">负荷均衡度</div>
              </div>
            </el-col>
          </el-row>

          <el-tabs v-model="activeTab">
            <el-tab-pane label="课程列表" name="courses">
              <el-table :data="currentRecommendation.selectedCourses" style="width: 100%">
                <el-table-column prop="courseCode" label="课程代码" width="120" />
                <el-table-column prop="courseName" label="课程名称" min-width="180" />
                <el-table-column prop="teacherName" label="教师" width="100" />
                <el-table-column prop="credit" label="学分" width="80" />
                <el-table-column label="难度" width="100">
                  <template #default="scope">
                    <el-tag :type="getDifficultyTagType(scope.row.difficultyLevel)" size="small">
                      {{ getDifficultyText(scope.row.difficultyLevel) }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="department" label="院系" min-width="120" />
              </el-table>
            </el-tab-pane>

            <el-tab-pane label="潜在冲突" name="conflicts">
              <el-empty v-if="!currentRecommendation.potentialConflicts?.length" description="暂无潜在冲突" />
              <el-table v-else :data="currentRecommendation.potentialConflicts" style="width: 100%">
                <el-table-column label="课程1" min-width="150">
                  <template #default="scope">
                    <div>{{ scope.row.courseName1 }}</div>
                    <div style="font-size: 12px; color: #909399;">{{ scope.row.courseCode1 }}</div>
                  </template>
                </el-table-column>
                <el-table-column label="课程2" min-width="150">
                  <template #default="scope">
                    <div>{{ scope.row.courseName2 }}</div>
                    <div style="font-size: 12px; color: #909399;">{{ scope.row.courseCode2 }}</div>
                  </template>
                </el-table-column>
                <el-table-column label="冲突概率" width="120">
                  <template #default="scope">
                    <el-tag :type="getConflictTagType(scope.row.conflictProbability)" size="small">
                      {{ (scope.row.conflictProbability * 100).toFixed(1) }}%
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="时间冲突" width="100">
                  <template #default="scope">
                    {{ (scope.row.timeConflictScore * 100).toFixed(0) }}%
                  </template>
                </el-table-column>
                <el-table-column label="难度冲突" width="100">
                  <template #default="scope">
                    {{ (scope.row.difficultyConflictScore * 100).toFixed(0) }}%
                  </template>
                </el-table-column>
                <el-table-column label="负荷冲突" width="100">
                  <template #default="scope">
                    {{ (scope.row.workloadConflictScore * 100).toFixed(0) }}%
                  </template>
                </el-table-column>
                <el-table-column label="建议" min-width="200">
                  <template #default="scope">
                    {{ scope.row.suggestion }}
                  </template>
                </el-table-column>
              </el-table>
            </el-tab-pane>

            <el-tab-pane label="优化建议" name="suggestion">
              <el-alert
                :title="currentRecommendation.improvementSuggestion || '当前方案已较为优化'"
                type="info"
                :closable="false"
                show-icon
              >
              </el-alert>
            </el-tab-pane>
          </el-tabs>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { studentApi, recommendationApi } from '@/api'

const currentStudentId = ref(null)
const currentSemester = ref('2024-2025-1')
const students = ref([])
const recommendations = ref([])
const currentRecommendationIndex = ref(0)
const activeTab = ref('courses')
const generating = ref(false)
const saving = ref(false)

const currentRecommendation = computed(() => {
  return recommendations.value[currentRecommendationIndex.value] || null
})

function getRecommendationTagType(score) {
  if (score >= 0.8) return 'success'
  if (score >= 0.6) return 'warning'
  return 'danger'
}

function getProgressColor(score) {
  if (score >= 0.8) return '#67c23a'
  if (score >= 0.6) return '#e6a23c'
  return '#f56c6c'
}

function getDifficultyTagType(level) {
  if (level >= 4) return 'danger'
  if (level >= 3) return 'warning'
  return 'success'
}

function getDifficultyText(level) {
  const texts = { 1: '简单', 2: '较易', 3: '中等', 4: '较难', 5: '困难' }
  return texts[level] || '未知'
}

function getConflictTagType(score) {
  if (score >= 0.7) return 'danger'
  if (score >= 0.5) return 'warning'
  return 'success'
}

function selectRecommendation(index) {
  currentRecommendationIndex.value = index
}

async function loadStudents() {
  try {
    const res = await studentApi.getAll()
    students.value = res || []
    if (students.value.length > 0) {
      currentStudentId.value = students.value[0].id
    }
  } catch (error) {
    console.error('加载学生列表失败:', error)
  }
}

async function generateRecommendations() {
  if (!currentStudentId.value) {
    ElMessage.warning('请先选择学生')
    return
  }
  
  generating.value = true
  recommendations.value = []
  
  try {
    const res = await recommendationApi.generate(currentStudentId.value, currentSemester.value)
    recommendations.value = res || []
    
    if (recommendations.value.length > 0) {
      currentRecommendationIndex.value = 0
      ElMessage.success(`已生成 ${recommendations.value.length} 个推荐方案`)
    } else {
      ElMessage.warning('未生成有效方案，请检查是否已添加意向课程')
    }
  } catch (error) {
    ElMessage.error('生成推荐方案失败')
  } finally {
    generating.value = false
  }
}

async function saveRecommendation() {
  if (!currentRecommendation.value) {
    ElMessage.warning('请先选择一个方案')
    return
  }
  
  saving.value = true
  
  try {
    await recommendationApi.save(currentStudentId.value, currentRecommendation.value)
    ElMessage.success('方案保存成功')
  } catch (error) {
    ElMessage.error('保存方案失败')
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  await loadStudents()
})
</script>

<style lang="scss" scoped>
.header-actions {
  display: flex;
  align-items: center;
}

.recommendation-list {
  .recommendation-item {
    padding: 15px;
    margin-bottom: 10px;
    background: #f5f7fa;
    border-radius: 8px;
    cursor: pointer;
    border: 2px solid transparent;
    transition: all 0.3s;
    
    &:hover {
      background: #e4e7ed;
    }
    
    &.active {
      background: #ecf5ff;
      border-color: #409eff;
    }
    
    .rec-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 10px;
      
      .rec-name {
        font-weight: bold;
        color: #303133;
      }
    }
    
    .rec-stats {
      display: flex;
      gap: 15px;
      font-size: 13px;
      color: #606266;
    }
  }
}

.stat-box {
  text-align: center;
  padding: 20px;
  border-radius: 8px;
  color: #fff;
  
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
</style>
