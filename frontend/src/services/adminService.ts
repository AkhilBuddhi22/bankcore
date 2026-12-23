import { api } from './api'
import type {
  AuditLogPage,
  AuditLogQuery,
} from '../types/admin'

export const adminService = {
  async getAuditLogs(
    query: AuditLogQuery = {},
  ): Promise<AuditLogPage> {
    const response = await api.get<AuditLogPage>(
      '/admin/audit-logs',
      {
        params: {
          page: 0,
          size: 20,
          ...query,
        },
      },
    )

    return response.data
  },
}
