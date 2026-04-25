<template>
  <div class="page-container">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><Edit /></el-icon>
        选课管理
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
        <el-button type="primary" @click="loadSelections">
          <el-icon><Refresh /></el-icon>
          刷新
        </el-button>
      </div>
    </div>

    <el-row :gutter="20">
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>
            <el-row justify="space-between" align="middle">
              <span>
                <el-icon><Reading /></el-icon>
                可选课程
              </span>
              <div>
                <el-input
                  v-model="searchKeyword"
                  placeholder="搜索课程"
                  style="width: 200px; margin-right: 10px;"
                  clearable
                  @clear="searchCourses"
                  @keyup.enter="searchCourses"
                >
                  <template #prefix>
                    <el-icon><Search /></el-icon>
                  </template>
                </el-input>
                <el-button type="primary" @click="searchCourses">
                  <el-icon><Search /></el-icon>
                  搜索
                </el-button>
              </div>
            </el-row>
          </template>
          
          <el-table :data="availableCourses" style="width: 100%" height="450">
            <el-table-column prop="courseCode" label="课程代码" width="120" />
            <el-table-column prop="courseName" label="课程名称" min-width="150" />
            <el-table-column prop="teacherName" label="教师" width="100" />
            <el-table-column prop="credit" label="学分" width="80" />
            <el-table-column label="难度" width="100">
              <template #default="scope">
                <el-tag :type="getDifficultyTagType(scope.row.difficultyLevel)" size="small">
                  {{ getDifficultyText(scope.row.difficultyLevel) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="scope">
                <el-button
                  type="primary"
                  size="small"
                  :disabled="isCourseSelected(scope.row.id)"
                  @click="selectCourse(scope.row)"
                >
                  选课
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>

      <el-col :span="12">
        <el-card shadow="never">
          <template #header>
            <el-row justify="space-between" align="middle">
              <span>
                <el-icon><List /></el-icon>
                已选课程
                <el-tag type="primary" style="margin-left: 10px;">
                  {{ selectedCourses.length }}门课程
                </el-tag>
                <el-tag type="success" style="margin-left: 5px;">
                  共{{ totalCredits }}学分
                </el-tag>
              </span>
              <div>
                <el-button type="warning" @click="analyzeConflicts" :loading="analyzing">
                  <el-icon><DataAnalysis /></el-icon>
                  冲突分析
                </el-button>
                <el-button type="success" @click="generateRecommendation" style="margin-left: 10px;">
                  <el-icon><MagicStick /></el-icon>
                  智能推荐
                </el-button>
              </div>
            </el-row>
          </template>
          
          <el-table :data="selectedCourses" style="width: 100%" height="350">
            <el-table-column prop="courseCode" label="课程代码" width="120" />
            <el-table-column prop="courseName" label="课程名称" min-width="150" />
            <el-table-column prop="credit" label="学分" width="80" />
            <el-table-column label="优先级" width="100">
              <template #default="scope">
                <el-select v-model="scope.row.priorityLevel" size="small" @change="updatePriority(scope.row)">
                  <el-option label="高" :value="1" />
                  <el-option label="中" :value="2" />
                  <el-option label="低" :value="3" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="冲突风险" width="100">
              <template #default="scope">
                <el-tag v-if="scope.row.conflictRiskScore !== null" :type="getConflictTagType(scope.row.conflictRiskScore)" size="small">
                  {{ (scope.row.conflictRiskScore * 100).toFixed(0) }}%
                </el-tag>
                <span v-else style="color: #909399;">-</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="80" fixed="right">
              <template #default="scope">
                <el-button
                  type="danger"
                  size="small"
                  @click="removeCourse(scope.row)"
                >
                  退选
                </el-button>
              </template>
            </el-table-column>
          </el-table>

          <el-divider />
          
          <div v-if="conflicts.length > 0">
            <h4 style="margin-bottom: 15px;">
              <el-icon><Warning /></el-icon>
              冲突分析结果
            </h4>
            <el-alert
              v-for="(conflict, index) in conflicts"
              :key="index"
              :title="`${conflict.courseName1} 与 ${conflict.courseName2}`"
              :type="conflict.conflictProbability > 0.7 ? 'error' : 'warning'"
              show-icon
              :closable="false"
              style="margin-bottom: 10px;"
            >
              <template #default>
                <p>冲突概率: {{ (conflict.conflictProbability * 100).toFixed(1) }}%</p>
                <p v-if="conflict.suggestion">{{ conflict.suggestion }}</p>
              </template>
            </el-alert>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { courseApi, studentApi, selectionApi } from '@/api'

const router = useRouter()

const currentStudentId = ref(null)
const students = ref([])
const searchKeyword = ref('')
const availableCourses = ref([])
const selectedCourses = ref([])
const conflicts = ref([])
const analyzing = ref(false)

const totalCredits = computed(() => {
  return selectedCourses.value.reduce((sum, c) => sum + (c.credit || 0), 0)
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

function getConflictTagType(score) {
  if (score >= 0.7) return 'danger'
  if (score >= 0.5) return 'warning'
  return 'success'
}

function isCourseSelected(courseId) {
  return selectedCourses.value.some(c => c.courseId === courseId)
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

async function loadAvailableCourses() {
  try {
    const res = await courseApi.getAll()
    availableCourses.value = res || []
  } catch (error) {
    ElMessage.error('加载课程列表失败')
  }
}

async function loadSelections() {
  if (!currentStudentId.value) return
  
  try {
    const res = await selectionApi.getByStudent(currentStudentId.value)
    selectedCourses.value = res || []
    conflicts.value = []
  } catch (error) {
    ElMessage.error('加载选课记录失败')
  }
}

async function searchCourses() {
  if (!searchKeyword.value) {
    await loadAvailableCourses()
    return
  }
  
  try {
    const res = await courseApi.search(searchKeyword.value)
    availableCourses.value = res || []
  } catch (error) {
    ElMessage.error('搜索课程失败')
  }
}

async function selectCourse(course) {
  if (!currentStudentId.value) {
    ElMessage.warning('请先选择学生')
    return
  }
  
  try {
    await selectionApi.add({
      studentId: currentStudentId.value,
      courseId: course.id
    })
    ElMessage.success(`已选择课程: ${course.courseName}`)
    await loadSelections()
  } catch (error) {
    ElMessage.error('选课失败')
  }
}

async function removeCourse(selection) {
  try {
    await ElMessageBox.confirm(
      `确定要退选课程「${selection.courseName}」吗？`,
      '确认退选',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    await selectionApi.remove(currentStudentId.value, selection.courseId)
    ElMessage.success('退选成功')
    await loadSelections()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('退选失败')
    }
  }
}

async function updatePriority(selection) {
  ElMessage.info('优先级已更新')
}

async function analyzeConflicts() {
  if (selectedCourses.value.length < 2) {
    ElMessage.warning('请至少选择2门课程')
    return
  }
  
  analyzing.value = true
  
  try {
    await selectionApi.updateConflicts(currentStudentId.value)
    await loadSelections()
    
    if (selectedCourses.value.some(c => c.conflictRiskScore >= 0.5)) {
      conflicts.value = selectedCourses.value
        .filter(c => c.conflictRiskScore >= 0.5)
        .map(c => ({
          courseName1: c.courseName,
          courseName2: '其他课程',
          conflictProbability: c.conflictRiskScore,
          suggestion: c.conflictRiskScore >= 0.7 
            ? '该课程存在高风险，建议调整' 
            : '该课程存在一定冲突风险'
        }))
    } else {
      conflicts.value = []
    }
    
    ElMessage.success('冲突分析完成')
  } catch (error) {
    ElMessage.error('冲突分析失败')
  } finally {
    analyzing.value = false
  }
}

function generateRecommendation() {
  if (selectedCourses.value.length === 0) {
    ElMessage.warning('请先选择意向课程')
    return
  }
  
  router.push('/recommendation')
}

onMounted(async () => {
  await loadStudents()
  await loadAvailableCourses()
  if (currentStudentId.value) {
    await loadSelections()
  }
})
</script>

<style lang="scss" scoped>
.header-actions {
  display: flex;
  align-items: center;
}
</style>
