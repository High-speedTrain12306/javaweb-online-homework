import request from './request'

// 工作台
export const getDashboardStats = () => request.get('/admin/dashboard/stats')

// 学院
export const pageColleges = (params) => request.get('/admin/colleges', { params })
export const createCollege = (data) => request.post('/admin/colleges', data)
export const updateCollege = (id, data) => request.put(`/admin/colleges/${id}`, data)
export const deleteCollege = (id) => request.delete(`/admin/colleges/${id}`)

// 专业
export const pageMajors = (params) => request.get('/admin/majors', { params })
export const createMajor = (data) => request.post('/admin/majors', data)
export const updateMajor = (id, data) => request.put(`/admin/majors/${id}`, data)
export const deleteMajor = (id) => request.delete(`/admin/majors/${id}`)

// 行政班
export const pageClasses = (params) => request.get('/admin/classes', { params })
export const createClass = (data) => request.post('/admin/classes', data)
export const updateClass = (id, data) => request.put(`/admin/classes/${id}`, data)
export const deleteClass = (id) => request.delete(`/admin/classes/${id}`)

// 用户
export const pageUsers = (params) => request.get('/admin/users', { params })
export const getUserOptions = (params) => request.get('/admin/users/options', { params })
export const createUser = (data) => request.post('/admin/users', data)
export const updateUser = (id, data) => request.put(`/admin/users/${id}`, data)
export const updateUserStatus = (id, status) => request.put(`/admin/users/${id}/status`, { status })
export const resetUserPassword = (id) => request.put(`/admin/users/${id}/reset-password`)
export const deleteUser = (id) => request.delete(`/admin/users/${id}`)

// 课程
export const pageCourses = (params) => request.get('/admin/courses', { params })
export const createCourse = (data) => request.post('/admin/courses', data)
export const updateCourse = (id, data) => request.put(`/admin/courses/${id}`, data)
export const deleteCourse = (id) => request.delete(`/admin/courses/${id}`)

// 教学班
export const pageTeachingClasses = (params) => request.get('/admin/teaching-classes', { params })
export const getTeachingClass = (id) => request.get(`/admin/teaching-classes/${id}`)
export const createTeachingClass = (data) => request.post('/admin/teaching-classes', data)
export const updateTeachingClass = (id, data) => request.put(`/admin/teaching-classes/${id}`, data)
export const deleteTeachingClass = (id) => request.delete(`/admin/teaching-classes/${id}`)
export const getClassStudents = (id, params) => request.get(`/admin/teaching-classes/${id}/students`, { params })
export const getStudentCandidates = (id, params) => request.get(`/admin/teaching-classes/${id}/student-candidates`, { params })
export const addClassStudents = (id, studentIds) => request.post(`/admin/teaching-classes/${id}/students`, { studentIds })
export const batchAddClassStudents = (id, classIds) => request.post(`/admin/teaching-classes/${id}/students/batch`, { classIds })
export const removeClassStudent = (id, studentId) => request.delete(`/admin/teaching-classes/${id}/students/${studentId}`)