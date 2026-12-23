import { useState, useEffect } from 'react'
import {
  ArrowDownLeft,
  ArrowUpRight,
  ArrowLeftRight,
  ArrowRight,
  LoaderCircle,
  AlertCircle,
} from 'lucide-react'
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  Legend,
  ResponsiveContainer,
} from 'recharts'
import type { BankAccount } from '../../types/account'
import type { BankTransaction } from '../../types/transaction'
import {
  getFinancialActivity,
  calculateFinancialActivity,
} from '../../services/analyticsService'
import { getApiError } from '../../services/api'
import { formatCurrency } from '../../utils/currency'

interface Props {
  accounts: BankAccount[]
  onViewHistory: () => void
}

export default function FinancialAnalytics({
  accounts,
  onViewHistory,
}: Props) {
  const [transactions, setTransactions] =
    useState<BankTransaction[]>([])

  const [loading, setLoading] = useState(true)
  const [loaded, setLoaded] = useState(false)
  const [error, setError] = useState('')
  const [lastUpdated, setLastUpdated] = useState('')

  const accountIds = accounts
    .map(account => account.id)
    .sort((a, b) => a - b)
    .join(',')

  useEffect(() => {
    let cancelled = false
    let running = false

    const requestedAccounts = accountIds
      ? accountIds.split(',').map(id => ({
          id: Number(id),
        }))
      : []

    async function refreshActivity() {
      if (cancelled || running) return

      running = true

      try {
        const result = await getFinancialActivity(
          requestedAccounts,
        )

        if (!cancelled) {
          setTransactions(result)
          setLoaded(true)
          setError('')
          setLastUpdated(
            new Date().toLocaleTimeString('en-IN'),
          )
        }
      } catch (err) {
        if (!cancelled) {
          setError(getApiError(err))
        }
      } finally {
        running = false

        if (!cancelled) {
          setLoading(false)
        }
      }
    }

    void refreshActivity()

    const refresh = () => {
      if (document.visibilityState === 'visible') {
        void refreshActivity()
      }
    }

    const interval = window.setInterval(refresh, 15000)

    window.addEventListener('focus', refresh)
    document.addEventListener('visibilitychange', refresh)

    return () => {
      cancelled = true
      window.clearInterval(interval)
      window.removeEventListener('focus', refresh)
      document.removeEventListener('visibilitychange', refresh)
    }
  }, [accountIds])

  const {
    chartData,
    totalInflow,
    totalOutflow,
    recentTransactions,
  } = calculateFinancialActivity(accounts, transactions)

  const ownedAccounts = new Set(
    accounts.map(account => account.accountNumber),
  )

  if (loading) {
    return (
      <div className="mt-8 flex items-center justify-center gap-3 rounded-2xl border border-slate-200 bg-white p-12 text-sm text-slate-500">
        <LoaderCircle size={24} className="animate-spin text-blue-600" />
        Loading financial activity...
      </div>
    )
  }

  return (
    <section className="mt-8">

      {error && (
        <div role="alert" className="mb-5 flex items-center gap-3 rounded-xl bg-amber-50 p-4 text-sm text-amber-800">
          <AlertCircle size={20} />
          {error}
          {loaded && ' Showing last retrieved activity.'}
        </div>
      )}

      {!loaded ? (
        <div className="rounded-2xl border border-slate-200 bg-white p-8 text-sm text-slate-500">
          Financial activity is currently unavailable.
        </div>
      ) : (
        <>
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h3 className="text-xl font-bold">
                Financial insights
              </h3>

              <p className="mt-1 text-xs text-slate-500">
                Last 7 calendar days - all your accounts
              </p>
            </div>

            <span className="text-xs text-slate-500">
              Last synced: {lastUpdated}
            </span>
          </div>

          <div className="mt-5 grid gap-5 md:grid-cols-3">

            <div className="rounded-2xl border border-slate-200 bg-white p-6">
              <div className="inline-flex rounded-xl bg-emerald-50 p-3 text-emerald-600">
                <ArrowDownLeft size={25} />
              </div>

              <p className="mt-4 text-sm text-slate-500">
                Total inflow
              </p>

              <p className="mt-2 break-words text-2xl font-bold text-emerald-600">
                {formatCurrency(totalInflow)}
              </p>
            </div>

            <div className="rounded-2xl border border-slate-200 bg-white p-6">
              <div className="inline-flex rounded-xl bg-orange-50 p-3 text-orange-600">
                <ArrowUpRight size={25} />
              </div>

              <p className="mt-4 text-sm text-slate-500">
                Total outflow
              </p>

              <p className="mt-2 break-words text-2xl font-bold text-orange-600">
                {formatCurrency(totalOutflow)}
              </p>
            </div>

            <div className="rounded-2xl border border-slate-200 bg-white p-6">
              <div className="inline-flex rounded-xl bg-blue-50 p-3 text-blue-600">
                <ArrowLeftRight size={25} />
              </div>

              <p className="mt-4 text-sm text-slate-500">
                Net cash flow
              </p>

              <p className="mt-2 break-words text-2xl font-bold">
                {formatCurrency(totalInflow - totalOutflow)}
              </p>
            </div>

          </div>

          <div className="mt-6 rounded-2xl border border-slate-200 bg-white p-5 sm:p-7">

            <h3 className="text-lg font-bold">
              Cash flow overview
            </h3>

            <p className="mt-1 text-xs text-slate-500">
              Daily incoming and outgoing funds
            </p>

            <div className="mt-6 h-72 min-w-0">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={chartData}>
                  <CartesianGrid
                    strokeDasharray="3 3"
                    vertical={false}
                    stroke="#e2e8f0"
                  />

                  <XAxis
                    dataKey="day"
                    axisLine={false}
                    tickLine={false}
                    tick={{ fontSize: 12, fill: '#64748b' }}
                  />

                  <YAxis
                    axisLine={false}
                    tickLine={false}
                    tick={{ fontSize: 11, fill: '#64748b' }}
                  />

                  <Tooltip
                    formatter={value =>
                      formatCurrency(Number(value))
                    }
                  />

                  <Legend />

                  <Bar
                    dataKey="inflow"
                    name="Inflow"
                    fill="#10b981"
                    radius={[5, 5, 0, 0]}
                    maxBarSize={32}
                  />

                  <Bar
                    dataKey="outflow"
                    name="Outflow"
                    fill="#f97316"
                    radius={[5, 5, 0, 0]}
                    maxBarSize={32}
                  />
                </BarChart>
              </ResponsiveContainer>
            </div>

            <p className="mt-3 text-xs text-slate-400">
              Successful transactions only. Transfers between
              your own accounts are excluded from cash flow.
            </p>
          </div>

          <div className="mt-6 rounded-2xl border border-slate-200 bg-white p-6">

            <div className="flex flex-wrap items-center justify-between gap-3">
              <h3 className="text-xl font-bold">
                Recent transactions
              </h3>

              <button
                onClick={onViewHistory}
                className="flex items-center gap-2 text-sm font-semibold text-blue-600"
              >
                View history
                <ArrowRight size={18} />
              </button>
            </div>

            <div className="mt-5 divide-y divide-slate-100">

              {recentTransactions.map(transaction => {
                const incoming = ownedAccounts.has(
                  transaction.targetAccountNumber ?? '',
                )

                const outgoing = ownedAccounts.has(
                  transaction.sourceAccountNumber ?? '',
                )

                const internal = incoming && outgoing

                const Icon = internal
                  ? ArrowLeftRight
                  : incoming
                    ? ArrowDownLeft
                    : ArrowUpRight

                return (
                  <div
                    key={transaction.referenceNumber}
                    className="flex flex-wrap items-center gap-4 py-5"
                  >
                    <div className={`rounded-xl p-3 ${
                      internal
                        ? 'bg-blue-50 text-blue-600'
                        : incoming
                          ? 'bg-emerald-50 text-emerald-600'
                          : 'bg-orange-50 text-orange-600'
                    }`}>
                      <Icon size={23} />
                    </div>

                    <div className="min-w-0 flex-1">
                      <p className="text-sm font-semibold capitalize">
                        {internal
                          ? 'Internal transfer'
                          : transaction.type.toLowerCase()}
                      </p>

                      <p className="mt-1 text-xs text-slate-400">
                        {new Date(
                          transaction.createdAt,
                        ).toLocaleString('en-IN')}
                      </p>
                    </div>

                    <div className="text-right">
                      <p className={`font-bold ${
                        incoming && !internal
                          ? 'text-emerald-600'
                          : 'text-slate-900'
                      }`}>
                        {internal ? '' : incoming ? '+' : '-'}
                        {formatCurrency(
                          transaction.amount,
                          transaction.currency,
                        )}
                      </p>

                      <p className="mt-1 text-xs text-slate-500">
                        {transaction.status}
                      </p>
                    </div>
                  </div>
                )
              })}

              {recentTransactions.length === 0 && (
                <p className="py-8 text-center text-sm text-slate-500">
                  No transactions recorded yet.
                </p>
              )}

            </div>
          </div>
        </>
      )}
    </section>
  )
}
