import { useState, useEffect, useRef } from 'react'
import {
  ArrowDownLeft,
  ArrowUpRight,
  ArrowLeftRight,
  Search,
  History,
  RefreshCw,
  ChevronLeft,
  ChevronRight,
  LoaderCircle,
  AlertCircle,
  X,
  CheckCircle2,
} from 'lucide-react'
import type { BankAccount } from '../../types/account'
import type {
  BankTransaction,
  TransactionPage,
} from '../../types/transaction'
import { transactionService } from '../../services/transactionService'
import { getApiError } from '../../services/api'
import { formatCurrency } from '../../utils/currency'

interface Props {
  accounts: BankAccount[]
}

export default function HistoryPage({ accounts }: Props) {
  const [accountId, setAccountId] = useState(
    accounts[0] ? String(accounts[0].id) : '',
  )
  const [page, setPage] = useState(0)
  const [data, setData] = useState<TransactionPage | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')
  const [filter, setFilter] = useState('ALL')
  const [refresh, setRefresh] = useState(0)
  const [selected, setSelected] =
    useState<BankTransaction | null>(null)

  const receiptDialog = useRef<HTMLDialogElement>(null)

  useEffect(() => {
    const dialog = receiptDialog.current

    if (!selected || !dialog) return

    dialog.showModal()

    return () => {
      if (dialog.open) dialog.close()
    }
  }, [selected])

  const account = accounts.find(
    item => String(item.id) === accountId,
  )

  useEffect(() => {
    if (!accountId) return

    let cancelled = false
    let running = false

    async function fetchHistory() {
      if (running || cancelled) return

      running = true

      try {
        const result = await transactionService.getHistory(
          Number(accountId),
          page,
          10,
        )

        if (!cancelled) {
          setData(result)
          setError('')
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

    void fetchHistory()

    const interval = window.setInterval(() => {
      if (document.visibilityState === 'visible') {
        void fetchHistory()
      }
    }, 5000)

    const onFocus = () => {
      void fetchHistory()
    }

    window.addEventListener('focus', onFocus)

    return () => {
      cancelled = true
      window.clearInterval(interval)
      window.removeEventListener('focus', onFocus)
    }
  }, [accountId, page, refresh])

  const transactions = (data?.content ?? []).filter(item => {
    const matchesType = filter === 'ALL' || item.type === filter
    const query = search.trim().toLowerCase()

    const matchesSearch = [
      item.referenceNumber,
      item.description ?? '',
      item.sourceAccountNumber ?? '',
      item.targetAccountNumber ?? '',
      item.type,
    ].some(value => value.toLowerCase().includes(query))

    return matchesType && matchesSearch
  })

  function changeAccount(value: string) {
    setAccountId(value)
    setPage(0)
    setData(null)
    setError('')
    setLoading(true)
    setSelected(null)
  }

  function changePage(value: number) {
    setPage(value)
    setData(null)
    setLoading(true)
    setSelected(null)
  }

  function isIncoming(transaction: BankTransaction) {
    return transaction.targetAccountNumber === account?.accountNumber
  }

  return (
    <section>

      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="text-3xl font-bold tracking-tight">
            Transaction History
          </h2>

          <p className="mt-2 text-sm text-slate-500">
            Track and review your banking activity.
          </p>
        </div>

        <button
          onClick={() => setRefresh(value => value + 1)}
          className="flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm font-medium"
        >
          <RefreshCw size={17} />
          Refresh
        </button>
      </div>

      <div className="mt-7 rounded-2xl bg-gradient-to-br from-blue-600 to-indigo-950 p-7 text-white">

        <p className="text-sm text-blue-200">
          Selected account balance
        </p>

        <h3 className="mt-3 break-words text-3xl font-bold sm:text-4xl">
          {account
            ? formatCurrency(account.balance, account.currency)
            : '--'}
        </h3>

        <div className="mt-5 flex flex-wrap items-center gap-4 text-sm text-blue-200">
          <span>{account?.accountType ?? 'No account selected'}</span>
          <span>{account?.accountNumber}</span>
        </div>
      </div>

      <div className="mt-6 rounded-2xl border border-slate-200 bg-white p-5">

        <div className="grid gap-4 lg:grid-cols-3">

          <div>
            <label htmlFor="historyAccount" className="text-xs font-semibold text-slate-500">
              Bank account
            </label>

            <select
              id="historyAccount"
              value={accountId}
              onChange={event => changeAccount(event.target.value)}
              className="mt-2 w-full rounded-xl border border-slate-200 bg-slate-50 p-3 text-sm"
            >
              {accounts.length === 0 && (
                <option value="">No bank accounts</option>
              )}

              {accounts.map(item => (
                <option key={item.id} value={item.id}>
                  {item.accountType} - {item.accountNumber}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label htmlFor="historyFilter" className="text-xs font-semibold text-slate-500">
              Transaction type
            </label>

            <select
              id="historyFilter"
              value={filter}
              onChange={event => setFilter(event.target.value)}
              className="mt-2 w-full rounded-xl border border-slate-200 bg-slate-50 p-3 text-sm"
            >
              <option value="ALL">All transactions</option>
              <option value="DEPOSIT">Deposits</option>
              <option value="WITHDRAWAL">Withdrawals</option>
              <option value="TRANSFER">Transfers</option>
            </select>
          </div>

          <div>
            <label htmlFor="historySearch" className="text-xs font-semibold text-slate-500">
              Search transactions
            </label>

            <div className="mt-2 flex items-center gap-2 rounded-xl border border-slate-200 bg-slate-50 px-3">
              <Search size={18} className="shrink-0 text-slate-400" />

              <input
                id="historySearch"
                value={search}
                onChange={event => setSearch(event.target.value)}
                placeholder="Reference, account, note..."
                className="min-w-0 flex-1 bg-transparent py-3 text-sm outline-none"
              />
            </div>
          </div>

        </div>

        <p className="mt-3 text-xs text-slate-400">
          Search and filters apply to the currently loaded page.
        </p>
      </div>

      {error && (
        <div role="alert" className="mt-5 flex items-center gap-3 rounded-xl bg-red-50 p-4 text-sm text-red-700">
          <AlertCircle size={20} />
          {error}
        </div>
      )}

      <div className="mt-6 overflow-hidden rounded-2xl border border-slate-200 bg-white">

        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 p-6">
          <div>
            <h3 className="text-lg font-bold">
              Account activity
            </h3>

            <p className="mt-1 text-xs text-slate-500">
              {data?.totalElements ?? 0} recorded transactions
            </p>
          </div>

          <span className="rounded-full bg-emerald-50 px-3 py-1.5 text-xs font-medium text-emerald-700">
            Auto-sync enabled
          </span>
        </div>

        {accounts.length === 0 ? (
          <div className="p-12 text-center text-sm text-slate-500">
            Open a bank account to view transaction history.
          </div>
        ) : loading ? (
          <div className="flex items-center justify-center gap-3 p-12 text-sm text-slate-500">
            <LoaderCircle size={24} className="animate-spin text-blue-600" />
            Loading transactions...
          </div>
        ) : transactions.length === 0 ? (
          <div className="p-12 text-center">
            <History size={38} className="mx-auto text-slate-300" />

            <p className="mt-4 font-semibold">
              No matching transactions
            </p>

            <p className="mt-2 text-sm text-slate-500">
              {error
                ? 'Unable to retrieve the latest history.'
                : 'Try changing your search or filters.'}
            </p>
          </div>
        ) : (
          <div className="overflow-x-auto" tabIndex={0} role="region" aria-label="Scrollable transaction history">

            <table className="w-full whitespace-nowrap text-left text-sm">

              <thead className="bg-slate-50 text-xs text-slate-500">
                <tr>
                  {[
                    'Transaction',
                    'Date & time',
                    'Reference',
                    'Amount',
                    'Status',
                    'Details',
                  ].map(title => (
                    <th scope="col" key={title} className="px-5 py-4 font-semibold">
                      {title}
                    </th>
                  ))}
                </tr>
              </thead>

              <tbody className="divide-y divide-slate-100">

                {transactions.map(item => {
                  const incoming = isIncoming(item)

                  const Icon = item.type === 'TRANSFER'
                    ? ArrowLeftRight
                    : incoming
                      ? ArrowDownLeft
                      : ArrowUpRight

                  return (
                    <tr key={item.referenceNumber} className="hover:bg-slate-50">

                      <td className="px-5 py-5">
                        <div className="flex items-center gap-3">
                          <div className={`rounded-xl p-3 ${
                            incoming
                              ? 'bg-emerald-50 text-emerald-600'
                              : 'bg-orange-50 text-orange-600'
                          }`}>
                            <Icon size={21} />
                          </div>

                          <div>
                            <p className="font-semibold capitalize">
                              {item.type.toLowerCase()}
                            </p>

                            <p className="mt-1 text-xs text-slate-400">
                              {incoming ? 'Money received' : 'Money sent'}
                            </p>
                          </div>
                        </div>
                      </td>

                      <td className="px-5 py-5 text-xs text-slate-500">
                        {new Date(item.createdAt).toLocaleString('en-IN')}
                      </td>

                      <td className="px-5 py-5 font-mono text-xs text-slate-500">
                        {item.referenceNumber.slice(0, 8)}...
                      </td>

                      <td className={`px-5 py-5 font-bold ${
                        incoming ? 'text-emerald-600' : 'text-slate-900'
                      }`}>
                        {incoming ? '+' : '-'}
                        {formatCurrency(item.amount, item.currency)}
                      </td>

                      <td className="px-5 py-5">
                        <span className={`rounded-full px-3 py-1 text-xs font-semibold ${
                          item.status === 'SUCCESS'
                            ? 'bg-emerald-50 text-emerald-700'
                            : item.status === 'FAILED'
                              ? 'bg-red-50 text-red-700'
                              : 'bg-amber-50 text-amber-700'
                        }`}>
                          {item.status}
                        </span>
                      </td>

                      <td className="px-5 py-5">
                        <button
                          onClick={() => setSelected(item)}
                          className="text-xs font-semibold text-blue-600 hover:underline"
                        >
                          View receipt
                        </button>
                      </td>

                    </tr>
                  )
                })}

              </tbody>
            </table>
          </div>
        )}

        <div className="flex flex-wrap items-center justify-between gap-4 border-t border-slate-100 p-5">

          <p className="text-xs text-slate-500">
            Page {data?.totalPages ? page + 1 : 0} of {data?.totalPages ?? 0}
          </p>

          <div className="flex gap-2">

            <button
              disabled={page === 0 || loading}
              onClick={() => changePage(page - 1)}
              className="flex items-center gap-1 rounded-lg border border-slate-200 px-3 py-2 text-xs font-medium disabled:opacity-40"
            >
              <ChevronLeft size={17} />
              Previous
            </button>

            <button
              disabled={loading || page + 1 >= (data?.totalPages ?? 0)}
              onClick={() => changePage(page + 1)}
              className="flex items-center gap-1 rounded-lg border border-slate-200 px-3 py-2 text-xs font-medium disabled:opacity-40"
            >
              Next
              <ChevronRight size={17} />
            </button>

          </div>
        </div>
      </div>

      {selected && (
        <dialog
          ref={receiptDialog}
          aria-labelledby="receiptTitle"
          onCancel={event => {
            event.preventDefault()
            setSelected(null)
          }}
          className="fixed inset-0 m-auto max-h-[90dvh] w-[calc(100%-2rem)] max-w-lg overflow-y-auto rounded-3xl bg-white p-5 shadow-2xl backdrop:bg-slate-950/60 sm:p-7"
        >
            <div className="flex items-center justify-between">
              <h3 id="receiptTitle" className="text-xl font-bold">
                Transaction receipt
              </h3>

              <button
                onClick={() => setSelected(null)}
                aria-label="Close receipt"
                className="rounded-lg p-2 text-slate-500 hover:bg-slate-100"
              >
                <X size={22} />
              </button>
            </div>

            <div className="py-7 text-center">
              {selected.status === 'SUCCESS' && (
                <CheckCircle2 size={48} className="mx-auto text-emerald-500" />
              )}

              <p className="mt-4 text-sm font-medium text-slate-500">
                {selected.status}
              </p>

              <p className="mt-2 text-4xl font-bold">
                {formatCurrency(selected.amount, selected.currency)}
              </p>
            </div>

            <div className="space-y-4 rounded-xl bg-slate-50 p-5 text-sm">

              {[
                ['Transaction type', selected.type],
                ['Reference number', selected.referenceNumber],
                ['Source account', selected.sourceAccountNumber ?? 'Not applicable'],
                ['Target account', selected.targetAccountNumber ?? 'Not applicable'],
                ['Date', new Date(selected.createdAt).toLocaleString('en-IN')],
                ['Description', selected.description ?? 'No description'],
              ].map(([label, value]) => (
                <div key={label}>
                  <p className="text-xs text-slate-500">{label}</p>
                  <p className="mt-1 break-all font-medium">{value}</p>
                </div>
              ))}

            </div>

            <button
              onClick={() => setSelected(null)}
              className="mt-6 w-full rounded-xl bg-blue-600 py-3.5 text-sm font-semibold text-white"
            >
              Done
            </button>

        </dialog>
      )}

    </section>
  )
}


