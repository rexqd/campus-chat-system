const developmentDefault = 'http://localhost:18080'

export const API_BASE_URL = (process.env.VUE_APP_API_BASE_URL ||
  (process.env.NODE_ENV === 'development' ? developmentDefault : window.location.origin)
).replace(/\/$/, '')

export const WS_BASE_URL = process.env.VUE_APP_WS_BASE_URL || API_BASE_URL.replace(/^http/, 'ws')
