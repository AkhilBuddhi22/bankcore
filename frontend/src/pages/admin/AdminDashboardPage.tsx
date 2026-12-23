import { useEffect, useState } from 'react'
import {
  ShieldCheck,
  LogOut,
  Menu,
  X,
  LayoutDashboard,
  Activity,
  CheckCircle2,
  AlertCircle,
  UserPlus,
  RefreshCw,
  LoaderCircle,
  ChevronLeft,
  ChevronRight,
} from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../../hooks/useAuth'
import Logo from '../../components/ui/Logo'
import { adminService } from '../../services/adminService'
import { getApiError } from '../../services/api'
import {
  auditActions,
  getAuditStatistics,
} from '../../services/auditStatisticsService'
import type {
  AuditStatistics,
} from '../../services/auditStatisticsService'
import type { AuditLogPage } from '../../types/admin'

export default function AdminDashboardPage() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [menuOpen, setMenuOpen] = useState(false)
  const [activeSection, setActiveSection] = useState(window.location.hash === '#audit-logs' ? 'audit-logs' : 'overview')

  const [statistics, setStatistics] =
    useState<AuditStatistics | null>(null)

  const [logs, setLogs] =
    useState<AuditLogPage | null>(null)

  const [page, setPage] = useState(0)
  const [action, setAction] = useState('')
  const [userInput, setUserInput] = useState('')
  const [userId, setUserId] = useState<number | undefined>()
  const [refresh, setRefresh] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [statsError, setStatsError] = useState('')
  const [filterError, setFilterError] = useState('')
  const [lastUpdated, setLastUpdated] = useState('')

  useEffect(() => {
    let cancelled = false
    let running = false

    async function loadStatistics() {
      if (running) return
      running = true

      try {
        const result = await getAuditStatistics()

        if (!cancelled) {
          setStatistics(result)
          setStatsError('')
        }
      } catch (err) {
        if (!cancelled) setStatsError(getApiError(err))
      } finally {
        running = false
      }
    }

    void loadStatistics()

    const timer = window.setInterval(() => {
      if (!document.hidden) void loadStatistics()
    }, 30000)

    return () => {
      cancelled = true
      window.clearInterval(timer)
    }
  }, [refresh])

  useEffect(() => {
    let cancelled = false
    let running = false

    async function loadLogs() {
      if (running) return
      running = true

      try {
        const result = await adminService.getAuditLogs({
          page,
          size: 10,
          ...(action ? { action } : {}),
          ...(userId ? { userId } : {}),
        })

        if (!cancelled) {
          setLogs(result)
          setError('')
          setLastUpdated(new Date().toLocaleTimeString())
        }
      } catch (err) {
        if (!cancelled) setError(getApiError(err))
      } finally {
        running = false
        if (!cancelled) setLoading(false)
      }
    }

    void loadLogs()

    const timer = window.setInterval(() => {
      if (!document.hidden) void loadLogs()
    }, 10000)

    return () => {
      cancelled = true
      window.clearInterval(timer)
    }
  }, [page, action, userId, refresh])

  function handleLogout() {
    logout()
    navigate('/login', { replace: true })
  }

  function changeAction(value: string) {
    setLoading(true)
    setLogs(null)
    setAction(value)
    setUserId(undefined)
    setUserInput('')
    setFilterError('')
    setPage(0)
    setRefresh(value => value + 1)
  }

  function applyUserFilter() {
    const value = Number(userInput)

    if (!Number.isSafeInteger(value) || value <= 0) {
      setFilterError('Enter a valid positive user ID.')
      return
    }

    setFilterError('')
    setLoading(true)
    setLogs(null)
    setAction('')
    setUserId(value)
    setPage(0)
    setRefresh(value => value + 1)
  }

  function changePage(value: number) {
    setLoading(true)
    setLogs(null)
    setPage(value)
  }

  const cards = [
    {
      label: 'Total audit events',
      value: statistics?.total,
      icon: Activity,
      color: 'bg-blue-50 text-blue-600',
    },
    {
      label: 'Successful transactions',
      value: statistics?.successful,
      icon: CheckCircle2,
      color: 'bg-emerald-50 text-emerald-600',
    },
    {
      label: 'Failed transactions',
      value: statistics?.failed,
      icon: AlertCircle,
      color: 'bg-red-50 text-red-600',
    },
    {
      label: 'Account creation events',
      value: statistics?.accountsCreated,
      icon: UserPlus,
      color: 'bg-violet-50 text-violet-600',
    },
  ]

  return (
    <div className="min-h-screen bg-slate-50 lg:flex">
      <aside className="flex flex-col bg-[#071120] p-6 text-white lg:sticky lg:top-0 lg:h-screen lg:w-64 lg:shrink-0">
        <div className="flex items-center justify-between gap-3">
          <Logo light />

          <button
            type="button"
            aria-label={menuOpen ? 'Close navigation' : 'Open navigation'}
            aria-expanded={menuOpen}
            aria-controls="portal-navigation"
            onClick={() => setMenuOpen(value => !value)}
            className="rounded-xl border border-white/20 p-2 lg:hidden"
          >
            {menuOpen ? <X size={24} /> : <Menu size={24} />}
          </button>
        </div>

        <div
          id="portal-navigation"
          className={`${menuOpen ? 'flex' : 'hidden'} flex-1 flex-col lg:flex`}
        >

        <div className="mt-8 rounded-xl border border-blue-400/20 bg-blue-500/10 p-4">
          <div className="flex items-center gap-2 text-sm font-semibold text-blue-300">
            <ShieldCheck size={20} />
            Administrator
          </div>
          <p className="mt-2 text-xs text-slate-400">
            Authorized audit access
          </p>
        </div>

        <nav className="mt-8 space-y-2">
          <a
            href="#overview" onClick={() => { setActiveSection("overview"); setMenuOpen(false) }}
            className={`flex items-center gap-3 rounded-xl px-4 py-3 text-sm font-semibold ${activeSection === "overview" ? "bg-blue-600 text-white" : "text-slate-300 hover:bg-white/10"}`}
          >
            <LayoutDashboard size={20} />
            Overview
          </a>

          <a
            href="#audit-logs" onClick={() => { setActiveSection("audit-logs"); setMenuOpen(false) }}
            className={`flex items-center gap-3 rounded-xl px-4 py-3 text-sm font-semibold ${activeSection === "audit-logs" ? "bg-blue-600 text-white" : "text-slate-300 hover:bg-white/10"}`}
          >
            <Activity size={20} />
            Audit logs
          </a>
        </nav>

        <div className="mt-auto pt-10">
          <p className="truncate text-sm font-semibold">
            {user?.fullName}
          </p>
          <p className="mt-1 truncate text-xs text-slate-400">
            {user?.email}
          </p>

          <button
            onClick={handleLogout}
            className="mt-5 flex w-full items-center gap-3 rounded-xl border border-white/10 px-4 py-3 text-sm text-slate-300 hover:bg-red-500/10 hover:text-red-300"
          >
            <LogOut size={18} />
            Sign out
          </button>
        </div>
        </div>
      </aside>

      <main className="min-w-0 flex-1">
        <header className="flex flex-wrap items-center justify-between gap-4 border-b border-slate-200 bg-white px-6 py-5">
          <div>
            <h1 className="text-lg font-bold">
              Administration
            </h1>
            <p className="text-xs text-slate-500">
              BankCore Operations Center
            </p>
          </div>

          <button
            onClick={() => setRefresh(value => value + 1)}
            className="flex items-center gap-2 rounded-xl border border-slate-200 px-4 py-2.5 text-sm font-semibold hover:bg-slate-50"
          >
            <RefreshCw size={17} />
            Refresh
          </button>
        </header>

        <div className="mx-auto max-w-7xl space-y-7 p-3 sm:p-5 md:p-8">
          <section
            id="overview"
            className="rounded-3xl bg-gradient-to-r from-slate-900 to-blue-950 p-8 text-white"
          >
            <ShieldCheck size={36} className="text-blue-400" />

            <p className="mt-4 text-xs font-semibold uppercase tracking-widest text-blue-300">
              Administrator portal
            </p>

            <h2 className="mt-3 text-3xl font-bold">
              Operations overview
            </h2>

            <p className="mt-3 text-sm text-slate-300">
              Monitor recorded banking activity and transaction outcomes.
            </p>

            <p className="mt-5 text-xs text-slate-400">
              Audit logs sync every 10 seconds.
              Statistics sync every 30 seconds.
            </p>
          </section>

          {statsError && (
            <div role="alert" className="rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">
              Statistics refresh failed: {statsError}.
              Previously loaded values may be outdated.
            </div>
          )}

          <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            {cards.map(({ label, value, icon: Icon, color }) => (
              <div
                key={label}
                className="rounded-2xl border border-slate-200 bg-white p-5"
              >
                <div className={`inline-flex rounded-xl p-3 ${color}`}>
                  <Icon size={23} />
                </div>

                <p className="mt-4 text-sm text-slate-500">
                  {label}
                </p>

                <p className="mt-2 text-3xl font-bold">
                  {value?.toLocaleString('en-IN') ?? '--'}
                </p>
              </div>
            ))}
          </section>

          <section className="grid gap-5 xl:grid-cols-3">
            <div className="rounded-2xl border border-slate-200 bg-white p-6">
              <h3 className="font-bold">
                Transaction outcomes
              </h3>

              <div className="my-6 flex justify-center">
                <div
                  className="grid h-40 w-40 place-items-center rounded-full"
                  style={{
                    background: statistics?.successRate != null
                      ? `conic-gradient(#10b981 ${statistics.successRate}%, #ef4444 0)`
                      : '#e2e8f0',
                  }}
                >
                  <div className="grid h-32 w-32 place-content-center rounded-full bg-white text-center">
                    <p className="text-3xl font-bold">
                      {statistics?.successRate != null
                        ? `${statistics.successRate.toFixed(1)}%`
                        : '--'}
                    </p>
                    <p className="text-xs text-slate-500">
                      Success rate
                    </p>
                  </div>
                </div>
              </div>

              <div className="flex justify-between text-sm">
                <span className="text-emerald-600">
                  Successful: {statistics?.successful ?? '--'}
                </span>
                <span className="text-red-600">
                  Failed: {statistics?.failed ?? '--'}
                </span>
              </div>

              <p className="mt-4 text-xs leading-relaxed text-slate-500">
                Based on recorded transaction audit outcomes,
                not overall system availability.
              </p>
            </div>

            <div className="rounded-2xl border border-slate-200 bg-white p-6 xl:col-span-2">
              <h3 className="font-bold">
                Audit event distribution
              </h3>

              <div className="mt-6 space-y-4">
                {statistics?.distribution.map(item => (
                  <div key={item.action}>
                    <div className="mb-2 flex justify-between gap-3 text-xs">
                      <span className="font-medium text-slate-600">
                        {item.action.replaceAll('_', ' ')}
                      </span>
                      <span className="font-bold">
                        {item.count}
                      </span>
                    </div>

                    <div className="h-2.5 overflow-hidden rounded-full bg-slate-100">
                      <div
                        className={`h-full rounded-full ${
                          item.action.endsWith('_FAILED')
                            ? 'bg-red-500'
                            : item.action.endsWith('_SUCCESS')
                              ? 'bg-emerald-500'
                              : 'bg-blue-500'
                        }`}
                        style={{
                          width: `${item.count / Math.max(
                            1,
                            ...statistics.distribution.map(event => event.count),
                          ) * 100}%`,
                        }}
                      />
                    </div>
                  </div>
                ))}

                {!statistics && (
                  <p className="text-sm text-slate-500">
                    Statistics not yet available.
                  </p>
                )}
              </div>
            </div>
          </section>

          <section
            id="audit-logs"
            className="overflow-hidden rounded-2xl border border-slate-200 bg-white"
          >
            <div className="border-b border-slate-200 p-6">
              <h3 className="text-xl font-bold">
                Audit activity
              </h3>

              <p className="mt-1 text-sm text-slate-500">
                {logs?.totalElements ?? '--'} matching records
                {lastUpdated && ` | Last sync: ${lastUpdated}`}
              </p>

              <div className="mt-5 flex flex-wrap items-center gap-3">
                <select
                  aria-label="Filter by action"
                  value={action}
                  onChange={event => changeAction(event.target.value)}
                  className="max-w-full rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm"
                >
                  <option value="">All actions</option>

                  {auditActions.map(item => (
                    <option key={item} value={item}>
                      {item.replaceAll('_', ' ')}
                    </option>
                  ))}
                </select>

                <form
                  className="flex flex-wrap gap-2"
                  onSubmit={event => {
                    event.preventDefault()
                    applyUserFilter()
                  }}
                >
                  <input
                    aria-label="Filter by user ID"
                    type="number"
                    min="1"
                    value={userInput}
                    onChange={event => setUserInput(event.target.value)}
                    placeholder="User ID"
                    className="w-32 rounded-xl border border-slate-200 px-4 py-3 text-sm"
                  />

                  <button
                    type="submit"
                    className="rounded-xl bg-blue-600 px-4 py-3 text-sm font-semibold text-white hover:bg-blue-700"
                  >
                    Apply
                  </button>
                </form>

                <button
                  onClick={() => changeAction('')}
                  className="px-3 py-2 text-sm font-semibold text-slate-500 hover:text-blue-600"
                >
                  Clear filters
                </button>
              </div>

              <p className="mt-3 text-xs text-slate-500">
                Use one filter at a time.
                {userId && ` Active user filter: ${userId}`}
              </p>

              {filterError && (
                <p role="alert" className="mt-2 text-sm text-red-600">
                  {filterError}
                </p>
              )}
            </div>

            {error && (
              <div role="alert" className="m-5 rounded-xl bg-red-50 p-4 text-sm text-red-700">
                {error}. Previously loaded records may be outdated.
              </div>
            )}

            {loading ? (
              <div className="flex items-center justify-center gap-3 p-12 text-sm text-slate-500">
                <LoaderCircle size={24} className="animate-spin text-blue-600" />
                Loading audit records...
              </div>
            ) : logs ? (
              <>
                <div className="overflow-x-auto" tabIndex={0} role="region" aria-label="Scrollable audit records">
                  <table className="w-full text-left text-sm">
                    <thead className="bg-slate-50 text-xs uppercase text-slate-500">
                      <tr>
                        {['Event ID', 'User ID', 'Action', 'Details', 'Timestamp'].map(label => (
                          <th scope="col" key={label} className="whitespace-nowrap px-5 py-4 font-semibold">
                            {label}
                          </th>
                        ))}
                      </tr>
                    </thead>

                    <tbody className="divide-y divide-slate-100">
                      {logs.content.map(log => (
                        <tr key={log.id} className="hover:bg-slate-50">
                          <td className="px-5 py-4 font-medium">
                            #{log.id}
                          </td>

                          <td className="px-5 py-4">
                            {log.userId ?? 'System'}
                          </td>

                          <td className="px-5 py-4">
                            <span className={`inline-block whitespace-nowrap rounded-lg px-3 py-1.5 text-xs font-semibold ${
                              log.action.endsWith('_FAILED')
                                ? 'bg-red-50 text-red-700'
                                : log.action.endsWith('_SUCCESS')
                                  ? 'bg-emerald-50 text-emerald-700'
                                  : 'bg-blue-50 text-blue-700'
                            }`}>
                              {log.action.replaceAll('_', ' ')}
                            </span>
                          </td>

                          <td className="min-w-56 break-all px-5 py-4 text-xs leading-relaxed text-slate-600">
                            {log.details}
                          </td>

                          <td className="whitespace-nowrap px-5 py-4 text-xs text-slate-500">
                            {new Date(log.createdAt).toLocaleString('en-IN')}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>

                {logs.content.length === 0 && (
                  <p className="p-12 text-center text-sm text-slate-500">
                    No matching audit records found.
                  </p>
                )}

                <div className="flex flex-wrap items-center justify-between gap-3 border-t border-slate-200 p-5">
                  <p className="text-sm text-slate-500">
                    Page {logs.totalPages ? page + 1 : 0} of {logs.totalPages}
                  </p>

                  <div className="flex gap-2">
                    <button
                      aria-label="Previous page"
                      disabled={page === 0}
                      onClick={() => changePage(page - 1)}
                      className="rounded-lg border border-slate-200 p-2 hover:bg-slate-50 disabled:opacity-40"
                    >
                      <ChevronLeft size={20} />
                    </button>

                    <button
                      aria-label="Next page"
                      disabled={page + 1 >= logs.totalPages}
                      onClick={() => changePage(page + 1)}
                      className="rounded-lg border border-slate-200 p-2 hover:bg-slate-50 disabled:opacity-40"
                    >
                      <ChevronRight size={20} />
                    </button>
                  </div>
                </div>
              </>
            ) : null}
          </section>

          <footer className="pb-4 text-center text-xs text-slate-400">
            BankCore Administration | Educational banking project
          </footer>
        </div>
      </main>
    </div>
  )
}



