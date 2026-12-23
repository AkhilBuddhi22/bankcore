import {
  useState,
  useEffect,
  useCallback,
} from 'react'
import type { ReactNode } from 'react'
import { AuthContext } from './AuthContext'
import { authService } from '../services/authService'
import { setAccessToken, setUnauthorizedHandler } from '../services/api'
import type {
  AuthResponse,
  AuthUser,
  LoginRequest,
  RegisterRequest,
} from '../types/auth'

export default function AuthProvider({
  children,
}: {
  children: ReactNode
}) {
  const [user, setUser] = useState<AuthUser | null>(null)
  const [expiresAt, setExpiresAt] = useState<number | null>(null)

  const logout = useCallback(() => {
    setAccessToken(null)
    setUser(null)
    setExpiresAt(null)
  }, [])

  useEffect(() => {
    setUnauthorizedHandler(logout)

    return () => setUnauthorizedHandler(null)
  }, [logout])

  function createSession(response: AuthResponse): AuthUser {
    const authenticatedUser: AuthUser = {
      userId: response.userId,
      fullName: response.fullName,
      email: response.email,
      role: response.role,
    }

    setAccessToken(response.accessToken)
    setUser(authenticatedUser)
    setExpiresAt(Date.now() + response.expiresIn * 1000)

    return authenticatedUser
  }

  async function login(request: LoginRequest) {
    const response = await authService.login(request)
    return createSession(response)
  }

  async function register(request: RegisterRequest) {
    const response = await authService.register(request)
    return createSession(response)
  }

  useEffect(() => {
    if (expiresAt === null) return

    const remaining = Math.max(0, expiresAt - Date.now())
    const timer = window.setTimeout(logout, remaining)

    return () => window.clearTimeout(timer)
  }, [expiresAt, logout])

  return (
    <AuthContext.Provider
      value={{
        user,
        isAuthenticated: user !== null,
        login,
        register,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  )
}

