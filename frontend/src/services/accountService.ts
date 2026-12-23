import { api } from './api'
import type {
  BankAccount,
  CreateAccountRequest,
} from '../types/account'

export const accountService = {
  async getAccounts(signal?: AbortSignal): Promise<BankAccount[]> {
    const response = await api.get<BankAccount[]>('/accounts', { signal })
    return response.data
  },

  async getAccount(id: number): Promise<BankAccount> {
    const response = await api.get<BankAccount>(`/accounts/${id}`)
    return response.data
  },

  async createAccount(
    request: CreateAccountRequest,
  ): Promise<BankAccount> {
    const response = await api.post<BankAccount>(
      '/accounts',
      request,
    )

    return response.data
  },
}

