export type AccountType = 'SAVINGS' | 'CURRENT'

export type AccountStatus = 'ACTIVE' | 'FROZEN' | 'CLOSED'

export interface BankAccount {
  id: number
  accountNumber: string
  accountType: AccountType
  status: AccountStatus
  balance: number
  currency: string
  createdAt: string
  updatedAt: string
}

export interface CreateAccountRequest {
  accountType: AccountType
}
