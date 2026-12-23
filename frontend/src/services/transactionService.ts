import { api } from './api'
import type {
  BankTransaction,
  TransactionRequest,
  TransferRequest,
  TransactionPage,
} from '../types/transaction'

export const transactionService = {
  async deposit(
    request: TransactionRequest,
    key: string,
  ): Promise<BankTransaction> {
    const response = await api.post<BankTransaction>(
      '/transactions/deposit',
      request,
      { headers: { 'Idempotency-Key': key } },
    )

    return response.data
  },

  async withdraw(
    request: TransactionRequest,
    key: string,
  ): Promise<BankTransaction> {
    const response = await api.post<BankTransaction>(
      '/transactions/withdraw',
      request,
      { headers: { 'Idempotency-Key': key } },
    )

    return response.data
  },

  async transfer(
    request: TransferRequest,
    key: string,
  ): Promise<BankTransaction> {
    const response = await api.post<BankTransaction>(
      '/transactions/transfer',
      request,
      { headers: { 'Idempotency-Key': key } },
    )

    return response.data
  },

  async getHistory(
    accountId: number,
    page = 0,
    size = 20,
  ): Promise<TransactionPage> {
    const response = await api.get<TransactionPage>(
      `/accounts/${accountId}/transactions`,
      { params: { page, size } },
    )

    return response.data
  },

  async getTransaction(
    referenceNumber: string,
  ): Promise<BankTransaction> {
    const response = await api.get<BankTransaction>(
      `/transactions/${referenceNumber}`,
    )

    return response.data
  },
}
