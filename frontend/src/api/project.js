import http from './http'

export const listProjects = (params) => http.get('/projects', { params })

export const myProjects = () => http.get('/projects/my')

export const getProject = (id) => http.get(`/projects/${id}`)

export const listVersions = (projectId) => http.get(`/projects/${projectId}/versions`)

export const createProject = (payload) => http.post('/projects', payload)

export const createVersion = (projectId, payload) =>
  http.post(`/projects/${projectId}/versions`, payload)
