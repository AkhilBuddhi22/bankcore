import { useState } from 'react'
import {
  Wallet,
  Plus,
  Landmark,
  CheckCircle2,
  LoaderCircle,
  AlertCircle,
} from 'lucide-react'
import type {
  BankAccount,
  AccountType,
} from '../../types/account'
import { accountService } from '../../services/accountService'
import { getApiError } from '../../services/api'
import { formatCurrency } from '../../utils/currency'

interface Props {
  accounts: BankAccount[]
  onCreated: () => Promise<void>
}

export default function AccountsPage({
  accounts,
  onCreated,
}: Props) {
  const [showForm, setShowForm] = useState(false)
  const [accountType, setAccountType] =
    useState<AccountType>('SAVINGS')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')

  async function createAccount() {
    if (loading) return

    setLoading(true)
    setError('')
    setSuccess('')

    try {
      await accountService.createAccount({ accountType })
      setSuccess('Your new bank account has been created.')
      setShowForm(false)
      await onCreated()
    } catch (err) {
      setError(getApiError(err))
    } finally {
      setLoading(false)
    }
  }

  return (
    <section>
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="text-3xl font-bold tracking-tight">
            My Accounts
          </h2>
          <p className="mt-2 text-sm text-slate-500">
            View and manage your BankCore accounts.
          </p>
        </div>

        <button
          onClick={() => setShowForm(!showForm)}
          className="flex items-center gap-2 rounded-xl bg-blue-600 px-5 py-3 text-sm font-semibold text-white hover:bg-blue-700"
        >
          <Plus size={20} />
          Open new account
        </button>
      </div>

      {error && (
        <div role="alert" className="mt-5 flex items-center gap-3 rounded-xl bg-red-50 p-4 text-sm text-red-700">
          <AlertCircle size={20} />
          {error}
        </div>
      )}

      {success && (
        <div role="status" className="mt-5 flex items-center gap-3 rounded-xl bg-emerald-50 p-4 text-sm text-emerald-700">
          <CheckCircle2 size={20} />
          {success}
        </div>
      )}

      {showForm && (
        <div className="mt-6 rounded-2xl border border-slate-200 bg-white p-6">
          <h3 className="text-xl font-bold">
            Open a bank account
          </h3>

          <p className="mt-2 text-sm text-slate-500">
            Choose the account type that suits your needs.
          </p>

          <div className="mt-5 grid gap-4 sm:grid-cols-2">
            {(['SAVINGS', 'CURRENT'] as const).map(type => (
              <button
                key={type}
                disabled={loading}
                onClick={() => setAccountType(type)}
                className={`rounded-xl border-2 p-5 text-left ${
                  accountType === type
                    ? 'border-blue-600 bg-blue-50'
                    : 'border-slate-200 bg-white'
                }`}
              >
                <Landmark size={25} className="text-blue-600" />

                <p className="mt-3 font-semibold">
                  {type === 'SAVINGS'
                    ? 'Savings Account'
                    : 'Current Account'}
                </p>

                <p className="mt-2 text-xs text-slate-500">
                  {type === 'SAVINGS'
                    ? 'For personal savings and daily banking.'
                    : 'For everyday financial transactions.'}
                </p>
              </button>
            ))}
          </div>

          <div className="mt-5 flex gap-3">
            <button
              disabled={loading}
              onClick={createAccount}
              className="flex items-center gap-2 rounded-xl bg-blue-600 px-5 py-3 text-sm font-semibold text-white disabled:opacity-60"
            >
              {loading && (
                <LoaderCircle size={18} className="animate-spin" />
              )}
              {loading ? 'Creating...' : 'Create account'}
            </button>

            <button
              disabled={loading}
              onClick={() => setShowForm(false)}
              className="rounded-xl border border-slate-200 px-5 py-3 text-sm font-medium"
            >
              Cancel
            </button>
          </div>
        </div>
      )}

      <div className="mt-8 grid gap-6 xl:grid-cols-2">
        {accounts.map(account => (
          <article
            key={account.id}
            className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm"
          >
            <div className="bg-gradient-to-br from-blue-600 to-indigo-950 p-6 text-white">
              <div className="flex items-center justify-between">
                <Wallet size={26} />

                <span className="rounded-full bg-white/15 px-3 py-1 text-xs">
                  {account.status}
                </span>
              </div>

              <p className="mt-6 text-sm text-blue-200">
                {account.accountType === 'SAVINGS'
                  ? 'Savings Account'
                  : 'Current Account'}
              </p>

              <h3 className="mt-2 text-3xl font-bold">
                {formatCurrency(account.balance, account.currency)}
              </h3>

              <p className="mt-6 font-mono text-sm tracking-widest">
                {account.accountNumber}
              </p>
            </div>

            <div className="flex items-center justify-between p-5 text-xs text-slate-500">
              <span>Account opened</span>
              <span>
                {new Date(account.createdAt).toLocaleDateString('en-IN')}
              </span>
            </div>
          </article>
        ))}
      </div>

      {accounts.length === 0 && (
        <div className="mt-8 rounded-2xl border border-dashed border-slate-300 bg-white p-12 text-center">
          <Wallet size={40} className="mx-auto text-blue-500" />

          <h3 className="mt-4 text-xl font-bold">
            No bank accounts yet
          </h3>

          <p className="mt-2 text-sm text-slate-500">
            Open your first account to start banking.
          </p>

          <button
            onClick={() => setShowForm(true)}
            className="mt-5 rounded-xl bg-blue-600 px-5 py-3 text-sm font-semibold text-white"
          >
            Open an account
          </button>
        </div>
      )}
    </section>
  )
}
