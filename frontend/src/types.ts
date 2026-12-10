export type Condition = 'GOOD' | 'MINOR_DAMAGE' | 'MAJOR_DAMAGE' | 'NOT_INSPECTABLE'
export type InspectionStatus = 'DRAFT' | 'SUBMITTED' | 'APPROVED' | 'RECHECK'

export interface Vehicle {
  id: number
  plate_number: string
  type: string
  brand: string
  model: string
  year: number
}

export interface InspectionItem {
  point_code: string
  condition: Condition
  note: string | null
  photo_refs: string[]
}

export interface Inspection {
  id: number
  vehicle_id: number
  inspector_name: string
  has_key: boolean
  status: InspectionStatus
  version: number
  items: InspectionItem[]
}

export interface ApiError {
  field: string
  reason: string
}

export interface ApiResponse<T> {
  success: boolean
  message: string
  data?: T
  errors?: ApiError[]
}

export interface ChecklistPoint {
  point_code: string
  section: 'EXTERIOR' | 'INTERIOR' | 'ENGINE'
  label: string
}
