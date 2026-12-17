import http from './http'

export const dashboardSummary = (params) => http.get('/dashboard/summary', { params })

export const dashboardCharts = (params) => http.get('/dashboard/charts', { params })
