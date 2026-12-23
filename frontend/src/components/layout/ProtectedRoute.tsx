import type { ReactNode } from 'react'
import { Navigate } from 'react-router-dom'
import { useAuth } from '../../hooks/useAuth'
import type { Role } from '../../types/auth'

export default function ProtectedRoute({
  children,
  role,
}: {
  children: ReactNode
  role: Role
}) {
  const { user, isAuthenticated } = useAuth()

  if (!isAuthenticated || !user) {
    return <Navigate to="/login" replace />
  }

  if (user.role !== role) {
    return (
      <Navigate
        to={user.role === 'ADMIN' ? '/admin' : '/dashboard'}
        replace
      />
    )
  }

  return <>{children}</>
}
