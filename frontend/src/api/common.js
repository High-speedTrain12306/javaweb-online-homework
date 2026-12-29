import request from './request'

export const getColleges = () => request.get('/common/colleges')
export const getMajors = (collegeId) => request.get('/common/majors', { params: { collegeId } })
export const getClasses = (majorId) => request.get('/common/classes', { params: { majorId } })
export const getSemesters = () => request.get('/common/semesters')