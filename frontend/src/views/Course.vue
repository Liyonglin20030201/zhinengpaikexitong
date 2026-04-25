<template>
  <div class="page-container">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon><Reading /></el-icon>
        课程管理
      </h2>
      <div class="header-actions">
        <el-button type="primary" @click="showCreateDialog">
          <el-icon><Plus /></el-icon>
          新增课程
        </el-button>
        <el-button type="warning" @click="updateAllDifficulty" style="margin-left: 10px;">
          <el-icon><MagicStick /></el-icon>
          重新预测难度
        </el-button>
      </div>
    </div>

    <div class="search-bar">
      <el-input
        v-model="searchKeyword"
        placeholder="搜索课程名称或代码"
        style="width: 300px;"
        clearable
        @clear="searchCourses"
        @keyup.enter="searchCourses"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
      <el-select v-model="filterDepartment" placeholder="筛选院系" clearable style="width: 180px;">
        <el-option label="计算机学院" value="计算机学院" />
        <el-option label="数学学院" value="数学学院" />
        <el-option label="外国语学院" value="外国语学院" />
        <el-option label="物理学院" value="物理学院" />
      </el-select>
      <el-select v-model="filterDifficulty" placeholder="筛选难度" clearable style="width: 150px;">
        <el-option label="简单(1)" :value="1" />
        <el-option label="较易(2)" :value="2" />
        <el-option label="中等(3)" :value="3" />
        <el-option label="较难(4)" :value="4" />
        <el-option label="困难(5)" :value="5" />
      </el-select>
      <el-button type="primary" @click="searchCourses">
        <el-icon><Search /></el-icon>
        搜索
      </el-button>
    </div>

    <el-table :data="courses" style="width: 100%" v-loading="loading">
      <el-table-column prop="courseCode" label="课程代码" width="120" fixed="left" />
      <el-table-column prop="courseName" label="课程名称" min-width="180" />
      <el-table-column prop="teacherName" label="任课教师" width="100" />
      <el-table-column prop="department" label="院系" min-width="120" />
      <el-table-column prop="courseType" label="课程类型" width="100">
        <template #default="scope">
          <el-tag :type="getCourseTypeTag(scope.row.courseType)" size="small">
            {{ scope.row.courseType }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="credit" label="学分" width="80" align="center" />
      <el-table-column prop="totalHours" label="学时" width="80" align="center" />
      <el-table-column label="难度" width="100" align="center">
        <template #default="scope">
          <el-tag :type="getDifficultyTagType(scope.row.difficultyLevel)" size="small">
            {{ getDifficultyText(scope.row.difficultyLevel) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="核心课程" width="90" align="center">
        <template #default="scope">
          <el-tag v-if="scope.row.isCoreCourse" type="danger" size="small">核心</el-tag>
          <span v-else style="color: #909399;">否</span>
        </template>
      </el-table-column>
      <el-table-column prop="semester" label="学期" width="140" />
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="scope">
          <div class="table-actions">
            <el-button type="primary" link size="small" @click="viewCourse(scope.row)">
              <el-icon><View /></el-icon>
              详情
            </el-button>
            <el-button type="primary" link size="small" @click="editCourse(scope.row)">
              <el-icon><Edit /></el-icon>
              编辑
            </el-button>
            <el-button type="danger" link size="small" @click="deleteCourse(scope.row)">
              <el-icon><Delete /></el-icon>
              删除
            </el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="currentPage"
      v-model:page-size="pageSize"
      :page-sizes="[10, 20, 50, 100]"
      :total="total"
      layout="total, sizes, prev, pager, next, jumper"
      style="margin-top: 20px; justify-content: flex-end;"
    />

    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑课程' : '新增课程'"
      width="600px"
      :close-on-click-modal="false"
    >
      <el-form :model="courseForm" :rules="formRules" ref="formRef" label-width="100px">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="课程代码" prop="courseCode">
              <el-input v-model="courseForm.courseCode" placeholder="请输入课程代码" :disabled="isEdit" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="课程名称" prop="courseName">
              <el-input v-model="courseForm.courseName" placeholder="请输入课程名称" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="任课教师" prop="teacherName">
              <el-input v-model="courseForm.teacherName" placeholder="请输入教师姓名" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="院系" prop="department">
              <el-select v-model="courseForm.department" placeholder="请选择院系" style="width: 100%;">
                <el-option label="计算机学院" value="计算机学院" />
                <el-option label="数学学院" value="数学学院" />
                <el-option label="外国语学院" value="外国语学院" />
                <el-option label="物理学院" value="物理学院" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="课程类型" prop="courseType">
              <el-select v-model="courseForm.courseType" placeholder="请选择课程类型" style="width: 100%;">
                <el-option label="必修" value="必修" />
                <el-option label="专业核心" value="专业核心" />
                <el-option label="专业选修" value="专业选修" />
                <el-option label="公共必修" value="公共必修" />
                <el-option label="公共选修" value="公共选修" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学期" prop="semester">
              <el-select v-model="courseForm.semester" placeholder="请选择学期" style="width: 100%;">
                <el-option label="2024-2025学年第一学期" value="2024-2025-1" />
                <el-option label="2024-2025学年第二学期" value="2024-2025-2" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="学分" prop="credit">
              <el-input-number v-model="courseForm.credit" :min="0.5" :max="10" :step="0.5" style="width: 100%;" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="学时" prop="totalHours">
              <el-input-number v-model="courseForm.totalHours" :min="1" :max="200" style="width: 100%;" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="最大人数" prop="maxStudents">
              <el-input-number v-model="courseForm.maxStudents" :min="1" :max="500" style="width: 100%;" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-form-item label="核心课程">
          <el-switch v-model="courseForm.isCoreCourse" />
        </el-form-item>
        
        <el-form-item label="先修课程">
          <el-input v-model="courseForm.prerequisiteCourses" placeholder="请输入先修课程，多个用逗号分隔" />
        </el-form-item>
      </el-form>
      
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="detailDialogVisible"
      title="课程详情"
      width="500px"
    >
      <el-descriptions :column="2" border>
        <el-descriptions-item label="课程代码">{{ currentCourse.courseCode }}</el-descriptions-item>
        <el-descriptions-item label="课程名称">{{ currentCourse.courseName }}</el-descriptions-item>
        <el-descriptions-item label="任课教师">{{ currentCourse.teacherName }}</el-descriptions-item>
        <el-descriptions-item label="院系">{{ currentCourse.department }}</el-descriptions-item>
        <el-descriptions-item label="课程类型">
          <el-tag :type="getCourseTypeTag(currentCourse.courseType)" size="small">
            {{ currentCourse.courseType }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="学期">{{ currentCourse.semester }}</el-descriptions-item>
        <el-descriptions-item label="学分">{{ currentCourse.credit }}</el-descriptions-item>
        <el-descriptions-item label="学时">{{ currentCourse.totalHours }}</el-descriptions-item>
        <el-descriptions-item label="难度等级" :span="2">
          <el-tag :type="getDifficultyTagType(currentCourse.difficultyLevel)" size="small">
            {{ getDifficultyText(currentCourse.difficultyLevel) }} ({{ currentCourse.difficultyLevel }})
          </el-tag>
          <span style="margin-left: 10px; font-size: 12px; color: #909399;">
            {{ currentCourse.difficultyDescription }}
          </span>
        </el-descriptions-item>
        <el-descriptions-item label="核心课程" :span="2">
          <el-tag v-if="currentCourse.isCoreCourse" type="danger" size="small">是</el-tag>
          <span v-else>否</span>
        </el-descriptions-item>
        <el-descriptions-item label="先修课程" :span="2">
          {{ currentCourse.prerequisiteCourses || '无' }}
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { courseApi } from '@/api'

const courses = ref([])
const loading = ref(false)
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const searchKeyword = ref('')
const filterDepartment = ref('')
const filterDifficulty = ref(null)

const dialogVisible = ref(false)
const detailDialogVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const formRef = ref(null)
const currentCourse = ref({})

const courseForm = reactive({
  courseCode: '',
  courseName: '',
  teacherName: '',
  department: '',
  courseType: '',
  credit: 3,
  totalHours: 48,
  maxStudents: 100,
  isCoreCourse: false,
  prerequisiteCourses: '',
  semester: '2024-2025-1'
})

const formRules = {
  courseCode: [{ required: true, message: '请输入课程代码', trigger: 'blur' }],
  courseName: [{ required: true, message: '请输入课程名称', trigger: 'blur' }],
  department: [{ required: true, message: '请选择院系', trigger: 'change' }],
  courseType: [{ required: true, message: '请选择课程类型', trigger: 'change' }],
  semester: [{ required: true, message: '请选择学期', trigger: 'change' }]
}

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

function getDifficultyTagType(level) {
  if (level >= 4) return 'danger'
  if (level >= 3) return 'warning'
  return 'success'
}

function getDifficultyText(level) {
  const texts = { 1: '简单', 2: '较易', 3: '中等', 4: '较难', 5: '困难' }
  return texts[level] || '未知'
}

async function loadCourses() {
  loading.value = true
  try {
    const res = await courseApi.getAll()
    courses.value = res || []
    total.value = courses.value.length
  } catch (error) {
    ElMessage.error('加载课程列表失败')
  } finally {
    loading.value = false
  }
}

async function searchCourses() {
  if (!searchKeyword.value && !filterDepartment.value && filterDifficulty.value === null) {
    await loadCourses()
    return
  }
  
  loading.value = true
  try {
    let res = []
    if (searchKeyword.value) {
      res = await courseApi.search(searchKeyword.value)
    } else {
      res = await courseApi.getAll()
    }
    
    if (filterDepartment.value) {
      res = res.filter(c => c.department === filterDepartment.value)
    }
    
    if (filterDifficulty.value !== null) {
      res = res.filter(c => c.difficultyLevel === filterDifficulty.value)
    }
    
    courses.value = res
    total.value = courses.value.length
  } catch (error) {
    ElMessage.error('搜索课程失败')
  } finally {
    loading.value = false
  }
}

function showCreateDialog() {
  isEdit.value = false
  Object.assign(courseForm, {
    courseCode: '',
    courseName: '',
    teacherName: '',
    department: '',
    courseType: '',
    credit: 3,
    totalHours: 48,
    maxStudents: 100,
    isCoreCourse: false,
    prerequisiteCourses: '',
    semester: '2024-2025-1'
  })
  dialogVisible.value = true
}

function editCourse(course) {
  isEdit.value = true
  Object.assign(courseForm, { ...course })
  dialogVisible.value = true
}

function viewCourse(course) {
  currentCourse.value = course
  detailDialogVisible.value = true
}

async function deleteCourse(course) {
  try {
    await ElMessageBox.confirm(
      `确定要删除课程「${course.courseName}」吗？',
      '确认删除',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    await courseApi.delete(course.id)
    ElMessage.success('删除成功')
    await loadCourses()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

async function submitForm() {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitting.value = true
      try {
        if (isEdit.value) {
          await courseApi.update(courseForm.id, courseForm)
          ElMessage.success('更新成功')
        } else {
          await courseApi.create(courseForm)
          ElMessage.success('创建成功')
        }
        dialogVisible.value = false
        await loadCourses()
      } catch (error) {
        ElMessage.error(isEdit.value ? '更新失败' : '创建失败')
      } finally {
        submitting.value = false
      }
    }
  })
}

async function updateAllDifficulty() {
  try {
    await ElMessageBox.confirm(
      '确定要重新预测所有课程的难度吗？',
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
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('难度预测失败')
    }
  }
}

onMounted(() => {
  loadCourses()
})
</script>

<style lang="scss" scoped>
.header-actions {
  display: flex;
  align-items: center;
}

.search-bar {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}
</style>
