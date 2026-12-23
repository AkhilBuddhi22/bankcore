import { useState, useEffect, useCallback, useRef, lazy, Suspense } from 'react'
import {
  LayoutDashboard,
  Eye,
  EyeOff,
  ArrowDownLeft,
  ArrowUpRight,
  Wallet,
  ArrowLeftRight,
  History,
  Send,
  LogOut,
  Menu,
  X,
  ShieldCheck,
  Landmark,
  ArrowRight,
  RefreshCw,
  LoaderCircle,
  AlertCircle,
  Plus,
} from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../../hooks/useAuth'
import Logo from '../../components/ui/Logo'
import AccountsPage from './AccountsPage'
import TransactionsPage from './TransactionsPage'
import HistoryPage from './HistoryPage'

import { accountService } from '../../services/accountService'
import { getApiError } from '../../services/api'
import { formatCurrency } from '../../utils/currency'
import type { BankAccount } from '../../types/account'

const FinancialAnalytics = lazy(() => import('./FinancialAnalytics'))

const navigation = [
  { icon: LayoutDashboard, label: 'Overview', enabled: true },
  { icon: Wallet, label: 'My Accounts', enabled: true },
  { icon: ArrowLeftRight, label: 'Transactions', enabled: true },
  { icon: Send, label: 'Transfer Money', enabled: true },
  { icon: History, label: 'Transaction History', enabled: true },
]

export default function DashboardPage() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [menuOpen, setMenuOpen] = useState(false)

  const [activePage, setActivePage] = useState('Overview')
  const [showBalance, setShowBalance] = useState(true)
  const [transactionOperation, setTransactionOperation] = useState<'deposit' | 'withdraw' | 'transfer'>('deposit')
  const [accounts, setAccounts] = useState<BankAccount[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [loaded, setLoaded] = useState(false)

  const [lastSynced, setLastSynced] = useState<string | null>(null)
  const requestVersion = useRef(0)
  const activeRequest = useRef<AbortController | null>(null)

  const loadAccounts = useCallback(async () => {
    const version = ++requestVersion.current

    activeRequest.current?.abort()

    const controller = new AbortController()
    activeRequest.current = controller

    try {
      const data = await accountService.getAccounts(controller.signal)

      if (!controller.signal.aborted && version === requestVersion.current) {
        setAccounts(data)
        setLoaded(true)
        setError('')
        setLastSynced(new Date().toISOString())
      }
    } catch (err) {
      if (!controller.signal.aborted && version === requestVersion.current) {
        setError(getApiError(err))
      }
    } finally {
      if (version === requestVersion.current) {
        activeRequest.current = null

        if (!controller.signal.aborted) {
          setLoading(false)
        }
      }
    }
  }, [])

  useEffect(() => {
    const refresh = () => {
      if (
        document.visibilityState === 'visible' &&
        !activeRequest.current
      ) {
        void loadAccounts()
      }
    }

    const initialTimer = window.setTimeout(refresh, 0)
    const interval = window.setInterval(refresh, 5000)

    window.addEventListener('focus', refresh)
    document.addEventListener('visibilitychange', refresh)

    return () => {
      window.clearTimeout(initialTimer)
      window.clearInterval(interval)
      window.removeEventListener('focus', refresh)
      document.removeEventListener('visibilitychange', refresh)
      activeRequest.current?.abort()
      activeRequest.current = null
    }
  }, [loadAccounts])

  const totalBalance = accounts.reduce(
    (sum, account) => sum + Number(account.balance),
    0,
  )

  const activeAccounts = accounts.filter(
    account => account.status === 'ACTIVE',
  ).length

  function handleLogout() {
    logout()
    navigate('/login', { replace: true })
  }

  return (
    <div className="min-h-screen bg-[#f4f7fb] lg:flex">

      <aside className="flex flex-col bg-[#071120] p-6 text-white lg:sticky lg:top-0 lg:h-screen lg:w-64 lg:shrink-0 lg:overflow-y-auto">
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

        <p className="mb-3 mt-7 text-[10px] font-semibold uppercase tracking-[0.2em] text-slate-500">
          Main menu
        </p>

        <nav className="space-y-2">
          {navigation.map(({ icon: Icon, label, enabled }) => (
            <button
              key={label}
              disabled={!enabled}
              onClick={() => { setTransactionOperation('deposit'); setActivePage(label); setMenuOpen(false) }}
              className={`flex w-full items-center gap-3 rounded-xl px-4 py-3 text-left text-sm font-medium ${
                activePage === label
                  ? 'bg-blue-600 text-white shadow-lg shadow-blue-600/20'
                  : enabled
                    ? 'text-slate-300 hover:bg-white/10'
                    : 'cursor-not-allowed text-slate-600'
              }`}
            >
              <Icon size={20} />
              {label}
            </button>
          ))}
        </nav>

        <div className="mt-auto pt-5">
          <button
            onClick={handleLogout}
            className="flex w-full items-center gap-3 rounded-xl px-4 py-3 text-sm text-slate-400 hover:bg-red-500/10 hover:text-red-400"
          >
            <LogOut size={20} />
            Sign out
          </button>
        </div>
        </div>
      </aside>

      <main className="min-w-0 flex-1">

        <header className="sticky top-0 z-20 flex items-center flex-wrap justify-between gap-3 border-b border-slate-200 bg-white px-3 py-4 sm:px-6 lg:px-10">
          <div>
            <p className="text-xs text-slate-400">
              Customer portal
            </p>
            <h1 className="mt-1 text-xl font-bold">
              {activePage}
            </h1>
          </div>

          <div className="flex items-center gap-4">
            <button
              onClick={handleLogout}
              className="flex items-center gap-2 rounded-xl border border-red-100 bg-red-50 px-3 py-2 text-sm font-semibold text-red-600 hover:bg-red-100"
            >
              <LogOut size={19} />
              Sign out
            </button>

            <div className="flex items-center gap-3">
              <div className="flex h-11 w-11 items-center justify-center rounded-full bg-blue-100 font-bold text-blue-700">
                {user?.fullName.charAt(0).toUpperCase()}
              </div>

              <div className="hidden sm:block">
                <p className="text-sm font-semibold">
                  {user?.fullName}
                </p>
                <p className="text-xs text-slate-400">
                  Customer
                </p>
              </div>
            </div>
          </div>
        </header>

        <section className="p-3 sm:p-6 lg:p-10">

          {error && (
            <div role="alert" className="mb-6 flex flex-wrap items-center gap-3 rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">
              <AlertCircle size={20} />
              {error}

              <button
                onClick={loadAccounts}
                className="ml-auto font-semibold underline"
              >
                Retry
              </button>
            </div>
          )}

          {loading ? (
            <div className="flex min-h-64 items-center justify-center gap-3 text-slate-500">
              <LoaderCircle size={25} className="animate-spin text-blue-600" />
              Loading your accounts...
            </div>
          ) : loaded && (activePage === 'Transactions' || activePage === 'Transfer Money') ? (
            <TransactionsPage
              key={activePage}
              accounts={accounts}
              initialOperation={activePage === 'Transfer Money' ? 'transfer' : transactionOperation}
              onCompleted={loadAccounts}
            />
          ) : loaded && activePage === 'Transaction History' ? (
            <HistoryPage accounts={accounts} />
          ) : loaded && activePage === 'My Accounts' ? (
            <AccountsPage
              accounts={accounts}
              onCreated={loadAccounts}
            />
          ) : loaded ? (
            <>

              <div className="flex flex-wrap items-center justify-between gap-4">
                <div>
                  <h2 className="text-3xl font-bold tracking-tight">
                    Welcome back, {user?.fullName.split(' ')[0]}!
                  </h2>

                  <p className="mt-2 text-sm text-slate-500">
                    Here is your personal banking overview.
                  </p>
                </div>

                <button
                  onClick={loadAccounts}
                  className="flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm font-medium text-slate-600"
                >
                  <RefreshCw size={17} />
                  Refresh
                </button>
              </div>

              <div className="mt-8 rounded-3xl bg-gradient-to-br from-blue-600 via-blue-700 to-indigo-950 p-5 text-white sm:p-8 shadow-xl shadow-blue-900/15">

                <div className="flex items-center justify-between">
                  <p className="text-sm text-blue-200">
                    Total account balance
                  </p>
                  <button
                    onClick={() => setShowBalance(value => !value)}
                    aria-label={showBalance ? 'Hide total balance' : 'Show total balance'}
                    className="rounded-xl bg-white/10 p-3 hover:bg-white/20"
                  >
                    {showBalance ? <Eye size={23} /> : <EyeOff size={23} />}
                  </button>
                </div>

                <h3 className="mt-5 break-words text-4xl font-bold sm:text-5xl">
                  {showBalance ? formatCurrency(totalBalance) : '********'}
                </h3>

                <p className="mt-3 text-sm text-blue-200">
                  Across {accounts.length} bank accounts
                </p>

                <div className="mt-8 flex items-center gap-2 text-xs text-blue-200">
                  <ShieldCheck size={18} className="text-emerald-300" />
                  {error
  ? 'Connection interrupted - showing last retrieved balance'
  : lastSynced
    ? `Auto-sync enabled | Last synced: ${new Date(lastSynced).toLocaleTimeString('en-IN')}`
    : 'Waiting for first synchronization'}
                </div>
              </div>

              <div className="mt-8">
                <h3 className="text-xl font-bold">
                  Quick actions
                </h3>

                <div className="mt-4 grid gap-4 sm:grid-cols-3">
                  {[
                    {
                      icon: ArrowDownLeft,
                      label: 'Deposit',
                      operation: 'deposit' as const,
                      color: 'bg-emerald-50 text-emerald-600',
                    },
                    {
                      icon: ArrowUpRight,
                      label: 'Withdraw',
                      operation: 'withdraw' as const,
                      color: 'bg-orange-50 text-orange-600',
                    },
                    {
                      icon: Send,
                      label: 'Transfer',
                      operation: 'transfer' as const,
                      color: 'bg-blue-50 text-blue-600',
                    },
                  ].map(({ icon: Icon, label, operation, color }) => (
                    <button
                      key={operation}
                      onClick={() => {
                        setTransactionOperation(operation)
                        setActivePage('Transactions')
                      }}
                      className="flex items-center gap-4 rounded-2xl border border-slate-200 bg-white p-5 text-left transition hover:border-blue-300 hover:shadow-md"
                    >
                      <div className={`rounded-xl p-3 ${color}`}>
                        <Icon size={25} />
                      </div>

                      <span className="font-semibold">
                        {label}
                      </span>

                      <ArrowRight size={17} className="ml-auto text-slate-400" />
                    </button>
                  ))}
                </div>
              </div>

              <div className="mt-6 grid gap-5 md:grid-cols-3">
                {[
                  {
                    icon: Wallet,
                    title: 'Total accounts',
                    value: accounts.length,
                  },
                  {
                    icon: ShieldCheck,
                    title: 'Active accounts',
                    value: activeAccounts,
                  },
                  {
                    icon: Landmark,
                    title: 'Savings accounts',
                    value: accounts.filter(
                      a => a.accountType === 'SAVINGS',
                    ).length,
                  },
                ].map(({ icon: Icon, title, value }) => (
                  <div key={title} className="rounded-2xl border border-slate-200 bg-white p-6">
                    <div className="inline-flex rounded-xl bg-blue-50 p-3 text-blue-600">
                      <Icon size={24} />
                    </div>

                    <p className="mt-4 text-sm text-slate-500">
                      {title}
                    </p>

                    <p className="mt-2 text-3xl font-bold">
                      {value}
                    </p>
                  </div>
                ))}
              </div>

              <Suspense fallback={
                <div className="mt-8 flex items-center justify-center gap-3 rounded-2xl border border-slate-200 bg-white p-12 text-sm text-slate-500">
                  <LoaderCircle size={24} className="animate-spin text-blue-600" />
                  Loading financial insights...
                </div>
              }>
                <FinancialAnalytics
                  accounts={accounts}
                  onViewHistory={() => setActivePage('Transaction History')}
                />
              </Suspense>

              <div className="mt-8 rounded-2xl border border-slate-200 bg-white p-6">

                <div className="flex flex-wrap items-center justify-between gap-3">
                  <h3 className="text-xl font-bold">
                    My Accounts
                  </h3>

                  <button
                    onClick={() => setActivePage('My Accounts')}
                    className="flex items-center gap-2 text-sm font-semibold text-blue-600"
                  >
                    View all accounts
                    <ArrowRight size={18} />
                  </button>
                </div>

                <div className="mt-5 divide-y divide-slate-100">
                  {accounts.slice(0, 4).map(account => (
                    <div
                      key={account.id}
                      className="flex flex-wrap items-center gap-4 py-5"
                    >
                      <div className="rounded-xl bg-blue-50 p-3 text-blue-600">
                        <Landmark size={23} />
                      </div>

                      <div className="flex-1">
                        <p className="text-sm font-semibold">
                          {account.accountType === 'SAVINGS'
                            ? 'Savings Account'
                            : 'Current Account'}
                        </p>

                        <p className="mt-1 text-xs text-slate-400">
                          **** {account.accountNumber.slice(-4)}
                        </p>
                      </div>

                      <div className="text-right">
                        <p className="font-bold">
                          {formatCurrency(account.balance, account.currency)}
                        </p>

                        <p className="mt-1 text-xs text-slate-500">
                          {account.status}
                        </p>
                      </div>
                    </div>
                  ))}
                </div>

                {accounts.length === 0 && (
                  <div className="py-8 text-center">
                    <p className="text-sm text-slate-500">
                      You have not opened a bank account yet.
                    </p>

                    <button
                      onClick={() => setActivePage('My Accounts')}
                      className="mx-auto mt-4 flex items-center gap-2 rounded-xl bg-blue-600 px-5 py-3 text-sm font-semibold text-white"
                    >
                      <Plus size={18} />
                      Open your first account
                    </button>
                  </div>
                )}
              </div>

            </>
          ) : null}

        </section>
      </main>
    </div>
  )
}













