import request from './request'

export const getStudentDashboard = () => request.get('/student/dashboard')
export const pageStudentClasses = (params) => request.get('/student/teaching-classes', { params })
export const getStudentClass = (id) => request.get(`/student/teaching-classes/${id}`)
export const pageStudentHomeworks = (params) => request.get('/student/homeworks', { params })
export const getStudentHomework = (id) => request.get(`/student/homeworks/${id}`)
export const submitHomework = (id, data) => request.post(`/student/homeworks/${id}/submission`, data)
export const pageStudentScores = (params) => request.get('/student/scores', { params })