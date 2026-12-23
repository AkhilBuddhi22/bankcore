import { adminService } from './adminService'

export const auditActions = [
  'DEPOSIT_SUCCESS',
  'WITHDRAWAL_SUCCESS',
  'TRANSFER_SUCCESS',
  'ACCOUNT_CREATED',
  'DEPOSIT_FAILED',
  'WITHDRAWAL_FAILED',
  'TRANSFER_FAILED',
] as const

export async function getAuditStatistics() {
  const [all, ...results] = await Promise.all([
    adminService.getAuditLogs({ page: 0, size: 1 }),
    ...auditActions.map(action =>
      adminService.getAuditLogs({
        page: 0,
        size: 1,
        action,
      }),
    ),
  ])

  const distribution = auditActions.map((action, index) => ({
    action,
    count: results[index].totalElements,
  }))

  const successful = distribution
    .filter(item => item.action.endsWith('_SUCCESS'))
    .reduce((sum, item) => sum + item.count, 0)

  const failed = distribution
    .filter(item => item.action.endsWith('_FAILED'))
    .reduce((sum, item) => sum + item.count, 0)

  const accountsCreated = distribution.find(
    item => item.action === 'ACCOUNT_CREATED',
  )?.count ?? 0

  return {
    total: all.totalElements,
    successful,
    failed,
    accountsCreated,
    successRate: successful + failed > 0
      ? (successful / (successful + failed)) * 100
      : null,
    distribution,
  }
}

export type AuditStatistics = Awaited<
  ReturnType<typeof getAuditStatistics>
>
