import { api } from './api'
import type {
  AuthResponse,
  LoginRequest,
  RegisterRequest,
} from '../types/auth'

export const authService = {
  async login(request: LoginRequest): Promise<AuthResponse> {
    const response = await api.post<AuthResponse>(
      '/auth/login',
      request,
    )

    return response.data
  },

  async register(request: RegisterRequest): Promise<AuthResponse> {
    const response = await api.post<AuthResponse>(
      '/auth/register',
      request,
    )

    return response.data
  },
}
