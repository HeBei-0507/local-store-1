import request from './request'

export const getDashboard = () => request.get('/api/analysis/dashboard')
export const getJobs = () => request.get('/api/analysis/jobs')
export const getCandidates = () => request.get('/api/analysis/candidates')
export const getMatches = () => request.get('/api/analysis/matches')

export const uploadToHdfs = () => request.post('/api/tasks/upload')
export const runHiveAnalysis = () => request.post('/api/tasks/hive')
export const refreshPipeline = () => request.post('/api/tasks/refresh')
export const getTaskStatus = (taskId) => request.get(`/api/tasks/${taskId}`)
