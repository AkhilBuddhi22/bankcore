import { ShieldCheck, LogOut } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../../hooks/useAuth'
import Logo from '../../components/ui/Logo'

export default function AdminDashboardPage() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  function handleLogout() {
    logout()
    navigate('/login', { replace: true })
  }

  return (
    <main className="min-h-screen bg-slate-50">
      <header className="flex items-center justify-between border-b border-slate-200 bg-white px-6 py-5">
        <Logo />

        <button
          onClick={handleLogout}
          className="flex items-center gap-2 text-sm font-semibold text-slate-600 hover:text-red-600"
        >
          <LogOut size={19} />
          Sign out
        </button>
      </header>

      <section className="mx-auto max-w-6xl p-8">
        <div className="rounded-3xl bg-gradient-to-r from-slate-900 to-blue-950 p-10 text-white">
          <ShieldCheck size={40} className="text-blue-400" />

          <p className="mt-5 text-xs font-semibold uppercase tracking-widest text-blue-300">
            Administrator portal
          </p>

          <h1 className="mt-3 text-4xl font-bold">
            Welcome, {user?.fullName}
          </h1>

          <p className="mt-4 text-sm text-slate-400">
            Administrator authentication successful.
            Audit log integration is planned for Phase 11.8.
          </p>
        </div>
      </section>
    </main>
  )
}
