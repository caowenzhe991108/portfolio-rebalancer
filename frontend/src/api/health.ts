import http from './http'

export interface HealthInfo {
  status: string
  database: string
  app: string
  timestamp: string
}

export function fetchHealth() {
  return http.get<HealthInfo>('/health').then((response) => response.data)
}
