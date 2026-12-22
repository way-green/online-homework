import service from './request'

// ==================== 认证 ====================
export const login = (data) => service.post('/auth/login', data)
export const register = (data) => service.post('/auth/register', data)
export const getMe = () => service.get('/auth/me')
export const changePassword = (data) => service.put('/auth/password', data)
export const getRegisterOptions = () => service.get('/public/register-options')

// ==================== 公共 ====================
export const getCourses = () => service.get('/common/courses')
export const getTeachClasses = () => service.get('/common/teach-classes')

// ==================== 管理员 ====================
export const getAdminOptions = () => service.get('/admin/options')

export const listMajors = () => service.get('/admin/majors')
export const createMajor = (data) => service.post('/admin/majors', data)
export const updateMajor = (id, data) => service.put(`/admin/majors/${id}`, data)
export const deleteMajor = (id) => service.delete(`/admin/majors/${id}`)

export const listClasses = () => service.get('/admin/classes')
export const createClass = (data) => service.post('/admin/classes', data)
export const updateClass = (id, data) => service.put(`/admin/classes/${id}`, data)
export const deleteClass = (id) => service.delete(`/admin/classes/${id}`)

export const listAdminCourses = () => service.get('/admin/courses')
export const createCourse = (data) => service.post('/admin/courses', data)
export const updateCourse = (id, data) => service.put(`/admin/courses/${id}`, data)
export const deleteCourse = (id) => service.delete(`/admin/courses/${id}`)

export const listUsers = (params) => service.get('/admin/users', { params })
export const createUser = (data) => service.post('/admin/users', data)
export const updateUser = (id, data) => service.put(`/admin/users/${id}`, data)
export const updateUserStatus = (id, status) => service.put(`/admin/users/${id}/status`, null, { params: { status } })
export const resetUserPassword = (id) => service.put(`/admin/users/${id}/reset-password`)

export const listTeachClasses = () => service.get('/admin/teach-classes')
export const getTeachClass = (id) => service.get(`/admin/teach-classes/${id}`)
export const createTeachClass = (data) => service.post('/admin/teach-classes', data)
export const updateTeachClass = (id, data) => service.put(`/admin/teach-classes/${id}`, data)
export const deleteTeachClass = (id) => service.delete(`/admin/teach-classes/${id}`)
export const listTeachClassStudents = (id) => service.get(`/admin/teach-classes/${id}/students`)
export const addTeachClassStudent = (id, studentId) => service.post(`/admin/teach-classes/${id}/students/${studentId}`)
export const removeTeachClassStudent = (id, studentId) => service.delete(`/admin/teach-classes/${id}/students/${studentId}`)

// ==================== 题库 ====================
export const listKnowledgePoints = (courseId) => service.get('/knowledge-points', { params: { courseId } })
export const createKnowledgePoint = (data) => service.post('/knowledge-points', data)
export const updateKnowledgePoint = (id, data) => service.put(`/knowledge-points/${id}`, data)
export const deleteKnowledgePoint = (id) => service.delete(`/knowledge-points/${id}`)

export const listQuestions = (params) => service.get('/questions', { params })
export const getQuestion = (id) => service.get(`/questions/${id}`)
export const createQuestion = (data) => service.post('/questions', data)
export const updateQuestion = (id, data) => service.put(`/questions/${id}`, data)
export const deleteQuestion = (id) => service.delete(`/questions/${id}`)

// ==================== 作业管理（教师/助教/管理员） ====================
export const listAssignments = (params) => service.get('/assignments', { params })
export const getAssignment = (id) => service.get(`/assignments/${id}`)
export const createAssignment = (data) => service.post('/assignments', data)
export const updateAssignment = (id, data) => service.put(`/assignments/${id}`, data)
export const publishAssignment = (id) => service.post(`/assignments/${id}/publish`)
export const closeAssignment = (id) => service.post(`/assignments/${id}/close`)
export const deleteAssignment = (id) => service.delete(`/assignments/${id}`)

// ==================== 学生端 ====================
export const getStudentAssignments = () => service.get('/student/assignments')
export const getStudentAssignment = (id) => service.get(`/student/assignments/${id}`)
export const getStudentDashboard = () => service.get('/student/dashboard')
export const getStudentAnalytics = () => service.get('/student/analytics')
export const getWrongBook = (courseId) => service.get('/student/wrong-book', { params: courseId ? { courseId } : {} })

// ==================== 提交与批改 ====================
export const saveDraft = (assignmentId, data) => service.post(`/submissions/${assignmentId}/draft`, data)
export const submitAssignment = (assignmentId, data) => service.post(`/submissions/${assignmentId}/submit`, data)
export const listSubmissions = (params) => service.get('/submissions', { params })
export const getSubmission = (id) => service.get(`/submissions/${id}`)
export const gradeSubmission = (id, data) => service.put(`/submissions/${id}/grade`, data)
export const exportSubmissions = (assignmentId) =>
  service.get('/submissions/export', { params: { assignmentId }, responseType: 'blob' })

// ==================== 申诉 ====================
export const createAppeal = (data) => service.post('/appeals', data)
export const myAppeals = () => service.get('/appeals/mine')
export const listAppeals = (status) => service.get('/appeals', { params: status ? { status } : {} })
export const handleAppeal = (id, data) => service.put(`/appeals/${id}/handle`, data)

// ==================== 学情分析 ====================
export const getClassAnalytics = (teachClassId) => service.get(`/analytics/class/${teachClassId}`)
export const getAssignmentQuestionStats = (assignmentId) => service.get(`/analytics/assignment/${assignmentId}/questions`)
export const getAdminDashboard = () => service.get('/analytics/admin/dashboard')
export const getTeacherDashboard = () => service.get('/analytics/teacher/dashboard')

// ==================== 通知 ====================
export const listNotifications = () => service.get('/notifications')
export const getUnreadCount = () => service.get('/notifications/unread-count')
export const markNotificationRead = (id) => service.put(`/notifications/${id}/read`)
export const markAllNotificationsRead = () => service.put('/notifications/read-all')