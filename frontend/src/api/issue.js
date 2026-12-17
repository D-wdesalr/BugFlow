import http from './http'

export const listIssues = (params) => http.get('/issues', { params })

export const getIssue = (id) => http.get(`/issues/${id}`)

export const createIssue = (payload) => http.post('/issues', payload)

export const transitionIssue = (id, payload) => http.put(`/issues/${id}/transition`, payload)

export const favoriteIssue = (id, favorite) => http.put(`/issues/${id}/favorite`, { favorite })
