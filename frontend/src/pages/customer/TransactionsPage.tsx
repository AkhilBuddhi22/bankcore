import { useState, useRef } from 'react'
import axios from 'axios'
import { useAuth } from '../../hooks/useAuth'
import { readPendingTransaction, savePendingTransaction, clearPendingTransaction } from '../../utils/pendingTransaction'
import type { FormEvent } from 'react'
import {
  ArrowDownLeft,
  ArrowUpRight,
  Send,
  ShieldCheck,
  CheckCircle2,
  AlertCircle,
  LoaderCircle,
  ArrowRight,
  Wallet,
} from 'lucide-react'
import type { BankAccount } from '../../types/account'
import type { BankTransaction } from '../../types/transaction'
import { transactionService } from '../../services/transactionService'
import { getApiError } from '../../services/api'
import { formatCurrency } from '../../utils/currency'
import { validateAmount } from '../../utils/validateAmount'

type Operation = 'deposit' | 'withdraw' | 'transfer'

interface Props {
  accounts: BankAccount[]
  initialOperation?: Operation
  onCompleted: () => Promise<void>
}

const operations = [
  {
    id: 'deposit' as const,
    label: 'Deposit',
    description: 'Add money to your account',
    icon: ArrowDownLeft,
    color: 'bg-emerald-50 text-emerald-600',
  },
  {
    id: 'withdraw' as const,
    label: 'Withdraw',
    description: 'Withdraw from your account',
    icon: ArrowUpRight,
    color: 'bg-orange-50 text-orange-600',
  },
  {
    id: 'transfer' as const,
    label: 'Transfer',
    description: 'Send money to another account',
    icon: Send,
    color: 'bg-blue-50 text-blue-600',
  },
]

const inputClass =
  'mt-2 w-full rounded-xl border border-slate-200 bg-slate-50 px-4 py-3.5 text-sm outline-none focus:border-blue-500 focus:ring-4 focus:ring-blue-500/10'

export default function TransactionsPage({
  accounts,
  initialOperation = 'deposit',
  onCompleted,
}: Props) {
  const { user } = useAuth()
  const userId = user?.userId ?? 0

  const [recovery] = useState(() => {
    try {
      return {
        pending: readPendingTransaction(userId),
        error: '',
      }
    } catch {
      return {
        pending: null,
        error: 'Transaction recovery storage is unavailable or invalid. Submissions are blocked for safety.',
      }
    }
  })

  const pending = recovery.pending

  const [operation, setOperation] =
    useState<Operation>(pending?.operation ?? initialOperation)

  const [accountId, setAccountId] = useState(pending?.accountId ?? '')
  const [targetAccount, setTargetAccount] = useState(pending?.targetAccount ?? '')
  const [amount, setAmount] = useState(pending?.amount ?? '')
  const [description, setDescription] = useState(pending?.description ?? '')
  const [reviewing, setReviewing] = useState(Boolean(pending))
  const [loading, setLoading] = useState(false)
  const [attempted, setAttempted] = useState(Boolean(pending))
  const [error, setError] = useState(
    recovery.error || (pending
      ? 'An unfinished transaction was recovered. Retry using its original key.'
      : ''),
  )
  const [receipt, setReceipt] =
    useState<BankTransaction | null>(null)

  const keyRef = useRef(pending?.key ?? '')
  const submittingRef = useRef(false)

  const activeAccounts = accounts.filter(
    account => account.status === 'ACTIVE',
  )

  const selectedAccount = activeAccounts.find(
    account => String(account.id) === accountId,
  )

  const selectedOperation = operations.find(
    item => item.id === operation,
  )!

  function resetForm() {
    setAmount('')
    setDescription('')
    setTargetAccount('')
    setError('')
    setReceipt(null)
    setReviewing(false)
    setAttempted(false)
    keyRef.current = ''
  }

  function changeOperation(value: Operation) {
    if (reviewing || loading) return

    resetForm()
    setOperation(value)
  }

  function reviewTransaction(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (recovery.error || !userId) return
    setError('')

    if (!selectedAccount) {
      setError('Please select an active bank account.')
      return
    }

    const amountError = validateAmount(amount)

    if (amountError) {
      setError(amountError)
      return
    }

    if (operation === 'transfer') {
      if (!/^\d{12}$/.test(targetAccount.trim())) {
        setError('Enter a valid 12-digit recipient account number.')
        return
      }

      if (targetAccount.trim() === selectedAccount.accountNumber) {
        setError('You cannot transfer money to the same account.')
        return
      }
    }

    keyRef.current = crypto.randomUUID()
    setAttempted(false)
    setReviewing(true)
  }

  async function confirmTransaction() {
    if (submittingRef.current || !userId || recovery.error) return

    submittingRef.current = true
    setLoading(true)
    setError('')

    let requestSent = false
    let previouslyAttempted = attempted

    try {
      const existing = readPendingTransaction(userId)

      if (existing && existing.key !== keyRef.current) {
        throw new Error('Another unresolved transaction exists. Reopen the transaction page.')
      }

      if (existing) previouslyAttempted = true

      if (!existing && !selectedAccount) {
        throw new Error('Please select an active account.')
      }

      const saved = existing ?? {
        key: keyRef.current,
        operation,
        accountId,
        targetAccount: targetAccount.trim(),
        amount: amount.trim(),
        description: description.trim(),
      }

      savePendingTransaction(userId, saved)

      setAttempted(true)

      const request = {
        accountId: Number(saved.accountId),
        amount: saved.amount,
        description: saved.description || undefined,
      }

      let result: BankTransaction

      requestSent = true

      if (saved.operation === 'deposit') {
        result = await transactionService.deposit(request, saved.key)
      } else if (saved.operation === 'withdraw') {
        result = await transactionService.withdraw(request, saved.key)
      } else {
        result = await transactionService.transfer({
          sourceAccountId: Number(saved.accountId),
          targetAccountNumber: saved.targetAccount,
          amount: saved.amount,
          description: saved.description || undefined,
        }, saved.key)
      }

      clearPendingTransaction(userId, saved.key)

      setReceipt(result)
      setReviewing(false)
      setAttempted(false)
      keyRef.current = ''

      void onCompleted()

    } catch (err) {
      const status = axios.isAxiosError(err)
        ? err.response?.status
        : undefined

      const backendMessage = axios.isAxiosError(err)
        ? err.response?.data?.message
        : undefined

      const confirmedBusinessRejection =
        status === 409 &&
        [
          'Insufficient balance',
          'Account is not active',
          'Maximum account balance exceeded',
        ].includes(backendMessage)

      const definitiveRejection =
        requestSent &&
        (
          confirmedBusinessRejection ||
          (
            !previouslyAttempted &&
            status !== undefined &&
            [400, 401, 403, 404, 409, 415].includes(status)
          )
        )

      if (definitiveRejection) {
        try {
          clearPendingTransaction(userId, keyRef.current)
          setAttempted(false)
          setReviewing(false)
          keyRef.current = ''
        } catch {
          setError('Unable to clear recovery data. Reopen the transaction page.')
          return
        }
      }

      setError(
        requestSent
          ? getApiError(err)
          : err instanceof Error
            ? err.message
            : 'Unable to prepare the transaction safely.',
      )
    } finally {
      submittingRef.current = false
      setLoading(false)
    }
  }

  async function finishTransaction() {
    resetForm()
    await onCompleted()
  }

  return (
    <section>

      <h2 className="text-3xl font-bold tracking-tight">
        Banking Transactions
      </h2>

      <p className="mt-2 text-sm text-slate-500">
        Manage your funds through the BankCore platform.
      </p>

      <div className="mt-7 grid gap-4 md:grid-cols-3">
        {operations.map(({ id, label, description, icon: Icon, color }) => (
          <button
            key={id}
            disabled={reviewing || loading || receipt !== null}
            onClick={() => changeOperation(id)}
            className={`rounded-2xl border-2 bg-white p-5 text-left ${
              operation === id
                ? 'border-blue-600 shadow-md'
                : 'border-slate-200'
            }`}
          >
            <div className={`inline-flex rounded-xl p-3 ${color}`}>
              <Icon size={25} />
            </div>

            <h3 className="mt-4 text-lg font-bold">{label}</h3>

            <p className="mt-1 text-xs text-slate-500">
              {description}
            </p>
          </button>
        ))}
      </div>

      <div className="mt-7 grid items-start gap-6 xl:grid-cols-[1fr_300px]">

        <div className="rounded-2xl border border-slate-200 bg-white p-6 sm:p-8">

          {error && (
            <div role="alert" className="mb-5 flex items-start gap-3 rounded-xl bg-red-50 p-4 text-sm text-red-700">
              <AlertCircle size={20} className="shrink-0" />
              {error}
            </div>
          )}

          {receipt ? (
            <div className="text-center">

              <div className="mx-auto flex h-20 w-20 items-center justify-center rounded-full bg-emerald-50 text-emerald-600">
                <CheckCircle2 size={44} />
              </div>

              <h3 className="mt-5 text-2xl font-bold">
                Transaction {receipt.status === 'SUCCESS' ? 'successful' : receipt.status.toLowerCase()}
              </h3>

              <p className="mt-4 text-4xl font-bold text-slate-900">
                {formatCurrency(receipt.amount, receipt.currency)}
              </p>

              <div className="mt-6 space-y-4 rounded-xl bg-slate-50 p-5 text-left text-sm">
                <div className="flex justify-between">
                  <span className="text-slate-500">Type</span>
                  <strong>{receipt.type}</strong>
                </div>

                <div className="flex justify-between">
                  <span className="text-slate-500">Status</span>
                  <strong>{receipt.status}</strong>
                </div>

                <div>
                  <p className="text-slate-500">Reference number</p>
                  <p className="mt-2 break-all font-mono text-xs">
                    {receipt.referenceNumber}
                  </p>
                </div>

                <div>
                  <p className="text-slate-500">Transaction date</p>
                  <p className="mt-2 font-medium">
                    {new Date(receipt.createdAt).toLocaleString('en-IN')}
                  </p>
                </div>
              </div>

              <button
                onClick={finishTransaction}
                className="mt-6 w-full rounded-xl bg-blue-600 py-4 text-sm font-semibold text-white"
              >
                Done
              </button>
            </div>

          ) : reviewing ? (

            <div>
              <h3 className="text-2xl font-bold">
                Review your transaction
              </h3>

              <p className="mt-2 text-sm text-slate-500">
                Verify the details before confirming.
              </p>

              <div className="mt-6 space-y-5 rounded-xl bg-slate-50 p-5 text-sm">
                <div className="flex justify-between">
                  <span className="text-slate-500">Operation</span>
                  <strong>{selectedOperation.label}</strong>
                </div>

                <div className="flex justify-between">
                  <span className="text-slate-500">Account</span>
                  <strong>{accounts.find(account => String(account.id) === accountId)?.accountNumber ?? `Account ID: ${accountId}`}</strong>
                </div>

                {operation === 'transfer' && (
                  <div className="flex justify-between">
                    <span className="text-slate-500">Recipient</span>
                    <strong>{targetAccount}</strong>
                  </div>
                )}

                <div className="flex justify-between border-t border-slate-200 pt-5">
                  <span className="text-slate-500">Amount</span>
                  <strong className="text-xl">
                    {formatCurrency(Number(amount))}
                  </strong>
                </div>

                {description.trim() && (
                  <p className="break-words text-slate-500">
                    Note: {description}
                  </p>
                )}
              </div>

              {attempted && error && (
                <p className="mt-4 rounded-xl bg-amber-50 p-4 text-xs leading-5 text-amber-800">
                  Retrying uses the same transaction reference key.
                  Do not start a duplicate transaction if the previous
                  request may have succeeded.
                </p>
              )}

              <button
                disabled={loading || Boolean(recovery.error)}
                onClick={confirmTransaction}
                className="mt-6 flex w-full items-center justify-center gap-2 rounded-xl bg-blue-600 py-4 text-sm font-semibold text-white disabled:opacity-60"
              >
                {loading
                  ? <LoaderCircle size={20} className="animate-spin" />
                  : <ShieldCheck size={20} />}

                {loading
                  ? 'Processing...'
                  : attempted
                    ? 'Retry same transaction'
                    : 'Confirm transaction'}
              </button>

              {!attempted && (
                <button
                  onClick={() => setReviewing(false)}
                  className="mt-3 w-full rounded-xl border border-slate-200 py-3 text-sm font-medium"
                >
                  Edit details
                </button>
              )}
            </div>

          ) : (

            <form onSubmit={reviewTransaction} className="space-y-6">

              <div className="flex items-center gap-4">
                <div className={`rounded-xl p-3 ${selectedOperation.color}`}>
                  <selectedOperation.icon size={27} />
                </div>

                <div>
                  <h3 className="text-xl font-bold">
                    {selectedOperation.label} money
                  </h3>
                  <p className="mt-1 text-xs text-slate-500">
                    {selectedOperation.description}
                  </p>
                </div>
              </div>

              <div>
                <label htmlFor="account" className="text-sm font-semibold">
                  Select account
                </label>

                <select
                  id="account"
                  required
                  value={accountId}
                  onChange={event => setAccountId(event.target.value)}
                  className={inputClass}
                >
                  <option value="">Choose a bank account</option>

                  {activeAccounts.map(account => (
                    <option key={account.id} value={account.id}>
                      {account.accountType} - {account.accountNumber}
                    </option>
                  ))}
                </select>

                {selectedAccount && (
                  <p className="mt-2 text-xs text-slate-500">
                    Latest available balance: {formatCurrency(selectedAccount.balance)}
                  </p>
                )}
              </div>

              {operation === 'transfer' && (
                <div>
                  <label htmlFor="recipient" className="text-sm font-semibold">
                    Recipient account number
                  </label>

                  <input
                    id="recipient"
                    required
                    inputMode="numeric"
                    maxLength={12}
                    pattern="[0-9]{12}"
                    value={targetAccount}
                    onChange={event => setTargetAccount(event.target.value)}
                    placeholder="Enter 12-digit account number"
                    className={inputClass}
                  />
                </div>
              )}

              <div>
                <label htmlFor="amount" className="text-sm font-semibold">
                  Amount (INR)
                </label>

                <input
                  id="amount"
                  required
                  inputMode="decimal"
                  value={amount}
                  onChange={event => setAmount(event.target.value)}
                  placeholder="0.00"
                  className={inputClass + ' text-xl font-semibold'}
                />

                <div className="mt-3 flex flex-wrap gap-2">
                  {['500', '1000', '2000', '5000'].map(value => (
                    <button
                      type="button"
                      key={value}
                      onClick={() => setAmount(value)}
                      className="rounded-lg border border-blue-100 bg-blue-50 px-3 py-2 text-xs font-semibold text-blue-600"
                    >
                      {formatCurrency(Number(value))}
                    </button>
                  ))}
                </div>
              </div>

              <div>
                <label htmlFor="description" className="text-sm font-semibold">
                  Description (optional)
                </label>

                <textarea
                  id="description"
                  rows={3}
                  maxLength={255}
                  value={description}
                  onChange={event => setDescription(event.target.value)}
                  placeholder="Add a transaction note"
                  className={inputClass}
                />
              </div>

              <button
                type="submit"
                disabled={activeAccounts.length === 0 || Boolean(recovery.error)}
                className="flex w-full items-center justify-center gap-2 rounded-xl bg-blue-600 py-4 text-sm font-semibold text-white disabled:opacity-50"
              >
                Review {selectedOperation.label.toLowerCase()}
                <ArrowRight size={19} />
              </button>

              {activeAccounts.length === 0 && (
                <p className="text-center text-sm text-slate-500">
                  Open an active bank account before making transactions.
                </p>
              )}
            </form>
          )}
        </div>

        <aside className="space-y-5">

          <div className="rounded-2xl bg-[#071120] p-6 text-white">
            <ShieldCheck size={32} className="text-blue-400" />

            <h3 className="mt-4 font-bold">
              Protected transactions
            </h3>

            <p className="mt-3 text-xs leading-6 text-slate-400">
              BankCore uses authenticated requests, server-side
              validation and duplicate transaction protection.
            </p>
          </div>

          <div className="rounded-2xl border border-slate-200 bg-white p-6">
            <Wallet size={26} className="text-blue-600" />

            <p className="mt-4 text-sm font-semibold">
              Banking simulation
            </p>

            <p className="mt-2 text-xs leading-6 text-slate-500">
              All transactions use simulated funds.
              No real money is processed.
            </p>
          </div>

        </aside>
      </div>
    </section>
  )
}






