import http from './http'

export const listUsers = (params) => http.get('/users', { params })

export const userOptions = () => http.get('/users/options')

export const createUser = (payload) => http.post('/users', payload)

export const updateUser = (id, payload) => http.put(`/users/${id}`, payload)

export const resetPassword = (id, password) =>
  http.put(`/users/${id}/reset-password`, { password })

export const updateUserStatus = (id, active) =>
  http.put(`/users/${id}/status`, { active })
