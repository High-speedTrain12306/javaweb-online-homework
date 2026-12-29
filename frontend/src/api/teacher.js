import request from './request'

export const getTeacherDashboard = () => request.get('/teacher/dashboard')
export const pageTeacherClasses = (params) => request.get('/teacher/teaching-classes', { params })
export const getTeacherClass = (id) => request.get(`/teacher/teaching-classes/${id}`)
export const getTeacherClassStudents = (id, params) => request.get(`/teacher/teaching-classes/${id}/students`, { params })
export const getTeacherClassGrades = (id, params) => request.get(`/teacher/teaching-classes/${id}/grades`, { params })

export const pageTeacherHomeworks = (params) => request.get('/teacher/homeworks', { params })
export const getTeacherHomework = (id) => request.get(`/teacher/homeworks/${id}`)
export const createHomework = (data) => request.post('/teacher/homeworks', data)
export const updateHomework = (id, data) => request.put(`/teacher/homeworks/${id}`, data)
export const publishHomework = (id) => request.put(`/teacher/homeworks/${id}/publish`)
export const deleteHomework = (id) => request.delete(`/teacher/homeworks/${id}`)

export const getHomeworkSubmissions = (id, params) => request.get(`/teacher/homeworks/${id}/submissions`, { params })
export const getHomeworkStatistics = (id) => request.get(`/teacher/homeworks/${id}/statistics`)
export const getSubmissionDetail = (id) => request.get(`/teacher/submissions/${id}`)
export const gradeSubmission = (id, data) => request.put(`/teacher/submissions/${id}/grade`, data)