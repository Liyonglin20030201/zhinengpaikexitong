import axios from 'axios'
import { ElMessage } from 'element-plus'

const request = axios.create({
  baseURL: '/api',
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json'
  }
})

request.interceptors.response.use(
  response => {
    return response.data
  },
  error => {
    ElMessage.error(error.message || '请求失败')
    return Promise.reject(error)
  }
)

export const courseApi = {
  getAll: () => request.get('/courses'),
  getById: (id) => request.get(`/courses/${id}`),
  getByCode: (code) => request.get(`/courses/code/${code}`),
  getByDepartment: (dept) => request.get(`/courses/department/${dept}`),
  getBySemester: (semester) => request.get(`/courses/semester/${semester}`),
  search: (keyword) => request.get('/courses/search', { params: { keyword } }),
  create: (data) => request.post('/courses', data),
  update: (id, data) => request.put(`/courses/${id}`, data),
  delete: (id) => request.delete(`/courses/${id}`),
  updateDifficulty: () => request.post('/courses/update-difficulty'),
  getDifficultyAnalysis: (id) => request.get(`/courses/${id}/difficulty-analysis`)
}

export const studentApi = {
  getAll: () => request.get('/students'),
  getById: (id) => request.get(`/students/${id}`),
  getByStudentId: (studentId) => request.get(`/students/studentId/${studentId}`),
  search: (keyword) => request.get('/students/search', { params: { keyword } }),
  create: (data) => request.post('/students', data),
  update: (id, data) => request.put(`/students/${id}`, data),
  delete: (id) => request.delete(`/students/${id}`)
}

export const selectionApi = {
  getByStudent: (studentId) => request.get(`/selections/student/${studentId}`),
  getByStudentAndSemester: (studentId, semester) => 
    request.get(`/selections/student/${studentId}/semester/${semester}`),
  getByCourse: (courseId) => request.get(`/selections/course/${courseId}`),
  add: (data) => request.post('/selections', null, { params: data }),
  remove: (studentId, courseId) => 
    request.delete('/selections', { params: { studentId, courseId } }),
  updateStatus: (studentId, courseId, status) => 
    request.put('/selections/status', null, { params: { studentId, courseId, status } }),
  updateConflicts: (studentId, semester) => 
    request.post('/selections/update-conflicts', null, { params: { studentId, semester } })
}

export const recommendationApi = {
  generate: (studentId, semester) => 
    request.get(`/recommendations/student/${studentId}`, { params: { semester } }),
  save: (studentId, data) => 
    request.post('/recommendations/save', data, { params: { studentId } })
}

export const scheduleApi = {
  getByStudent: (studentId, semester) => 
    request.get(`/schedule/student/${studentId}`, { params: { semester } }),
  getDemo: () => request.get('/schedule/demo')
}

export default request
