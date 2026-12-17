import http from './http'

export const listTeams = (params) => http.get('/teams', { params })

export const getTeam = (id) => http.get(`/teams/${id}`)

export const createTeam = (payload) => http.post('/teams', payload)

export const addTeamMembers = (teamId, payload) =>
  http.post(`/teams/${teamId}/members`, payload)

export const updateTeamMemberRole = (teamId, userId, role) =>
  http.put(`/teams/${teamId}/members/${userId}`, { role })

export const removeTeamMember = (teamId, userId) =>
  http.delete(`/teams/${teamId}/members/${userId}`)
