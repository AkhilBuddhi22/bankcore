export type PendingOperation = 'deposit' | 'withdraw' | 'transfer'

export interface PendingTransaction {
  key: string
  operation: PendingOperation
  accountId: string
  targetAccount: string
  amount: string
  description: string
}

function storageKey(userId: number) {
  return `bankcore.pending.v1.${userId}`
}

export function readPendingTransaction(
  userId: number,
): PendingTransaction | null {
  const raw = sessionStorage.getItem(storageKey(userId))

  if (!raw) return null

  const value = JSON.parse(raw) as PendingTransaction

  if (
    !value ||
    typeof value.key !== 'string' ||
    !value.key ||
    !['deposit', 'withdraw', 'transfer'].includes(value.operation) ||
    typeof value.accountId !== 'string' ||
    !/^\d+$/.test(value.accountId) ||
    typeof value.amount !== 'string' ||
    typeof value.targetAccount !== 'string' ||
    typeof value.description !== 'string'
  ) {
    throw new Error('Invalid pending transaction data.')
  }

  return value
}

export function savePendingTransaction(
  userId: number,
  transaction: PendingTransaction,
) {
  sessionStorage.setItem(
    storageKey(userId),
    JSON.stringify(transaction),
  )
}

export function clearPendingTransaction(
  userId: number,
  key: string,
) {
  const current = readPendingTransaction(userId)

  if (current?.key === key) {
    sessionStorage.removeItem(storageKey(userId))
  }
}
