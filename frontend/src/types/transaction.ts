export type TransactionType =
  'DEPOSIT' | 'WITHDRAWAL' | 'TRANSFER'

export type TransactionStatus =
  'PENDING' | 'SUCCESS' | 'FAILED'

export interface TransactionRequest {
  accountId: number
  amount: string
  description?: string
}

export interface TransferRequest {
  sourceAccountId: number
  targetAccountNumber: string
  amount: string
  description?: string
}

export interface BankTransaction {
  referenceNumber: string
  type: TransactionType
  status: TransactionStatus
  sourceAccountNumber: string | null
  targetAccountNumber: string | null
  amount: number
  currency: string
  description: string | null
  createdAt: string
}

export interface TransactionPage {
  content: BankTransaction[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}
