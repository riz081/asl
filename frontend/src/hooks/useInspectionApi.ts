import { useCallback, useState } from 'react'
import type { ApiError, ApiResponse, Inspection, InspectionItem, InspectionStatus, Vehicle } from '../types'

const API_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:8080'

class ApiRequestError extends Error {
  constructor(message: string, readonly errors: ApiError[] = []) {
    super(message)
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(`${API_URL}${path}`, {
    ...init,
    headers: { 'Content-Type': 'application/json', ...init?.headers },
  })
  const body = (await response.json()) as ApiResponse<T>
  if (!response.ok || !body.success || !body.data) {
    throw new ApiRequestError(body.message ?? 'Request failed', body.errors)
  }
  return body.data
}

export function useInspectionApi() {
  const [loading, setLoading] = useState(false)
  const [errors, setErrors] = useState<ApiError[]>([])

  const execute = useCallback(async <T,>(operation: () => Promise<T>) => {
    setLoading(true)
    setErrors([])
    try {
      return await operation()
    } catch (error) {
      if (error instanceof ApiRequestError) {
        setErrors(error.errors)
      }
      throw error
    } finally {
      setLoading(false)
    }
  }, [])

  return {
    loading,
    errors,
    getVehicles: () => execute(() => request<Vehicle[]>('/api/v1/vehicles')),
    getInspection: (id: string) => execute(() => request<Inspection>(`/api/v1/inspections/${id}`)),
    create: (payload: { vehicle_id: number; inspector_name: string; has_key: boolean; items: InspectionItem[] }) =>
      execute(() => request<Inspection>('/api/v1/inspections', { method: 'POST', body: JSON.stringify(payload) })),
    update: (id: number, payload: { version: number; inspector_name: string; has_key: boolean; items: InspectionItem[] }) =>
      execute(() => request<Inspection>(`/api/v1/inspections/${id}`, { method: 'PUT', body: JSON.stringify(payload) })),
    transition: (id: number, to: InspectionStatus) =>
      execute(() => request<Inspection>(`/api/v1/inspections/${id}/transition`, {
        method: 'POST', body: JSON.stringify({ to, actor: 'web-inspector', note: null }),
      })),
  }
}
