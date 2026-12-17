import http from './http'

export const login = (payload) => http.post('/login', payload)

export const fetchMe = () => http.get('/me')
