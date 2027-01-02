import { request } from './httpClient'

export interface CatalogIndexSettings {
  intervalDays: number | null
  productChangeThreshold: number | null
  lastIndexedAt: string | null
  nextRunAt: string | null
  pendingProductChanges: number
  updatedAt: string
}

export interface CatalogIndexRunSummary {
  id: number
  triggerType: 'MANUAL' | 'SCHEDULE' | 'PRODUCT_THRESHOLD'
  status: 'RUNNING' | 'COMPLETED' | 'FAILED'
  totalProducts: number
  processedProducts: number
  indexedCount: number
  removedCount: number
  dimensions: number
  currentStep: string | null
  currentProductName: string | null
  errorMessage: string | null
  startedAt: string
  finishedAt: string | null
}

export interface CatalogIndexStatusResponse {
  settings: CatalogIndexSettings
  activeProductCount: number
  pendingChanges: number
  running: boolean
  currentRun: CatalogIndexRunSummary | null
  recentRuns: CatalogIndexRunSummary[]
}

export interface CatalogIndexScheduleRequest {
  intervalDays: number | null
  productChangeThreshold: number | null
}

export function getCatalogIndexStatus(signal?: AbortSignal) {
  return request<CatalogIndexStatusResponse>({
    method: 'GET',
    url: '/catalog-index/status',
    signal,
  })
}

export function updateCatalogIndexSchedule(data: CatalogIndexScheduleRequest) {
  return request<CatalogIndexStatusResponse>({
    method: 'PUT',
    url: '/catalog-index/schedule',
    data,
  })
}

export function startCatalogIndexRun() {
  return request<CatalogIndexRunSummary>({
    method: 'POST',
    url: '/catalog-index/runs',
  })
}
