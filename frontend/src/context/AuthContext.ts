import { createContext } from 'react'
import type {
  AuthUser,
  LoginRequest,
  RegisterRequest,
} from '../types/auth'

export interface AuthContextValue {
  user: AuthUser | null
  isAuthenticated: boolean
  login: (request: LoginRequest) => Promise<AuthUser>
  register: (request: RegisterRequest) => Promise<AuthUser>
  logout: () => void
}

export const AuthContext =
  createContext<AuthContextValue | null>(null)
