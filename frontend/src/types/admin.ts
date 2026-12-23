export interface AuditLog {
  id: number
  userId: number | null
  action: string
  details: string
  createdAt: string
}

export interface AuditLogPage {
  content: AuditLog[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}

export interface AuditLogQuery {
  page?: number
  size?: number
  userId?: number
  action?: string
}
