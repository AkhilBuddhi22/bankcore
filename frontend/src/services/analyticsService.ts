import { transactionService } from './transactionService'
import type { BankAccount } from '../types/account'
import type { BankTransaction } from '../types/transaction'

export async function getFinancialActivity(
  accounts: Pick<BankAccount, 'id'>[],
) {
  const unique = new Map<string, BankTransaction>()

  for (const account of accounts) {
    let page = 0
    let totalPages = 1

    while (page < totalPages) {
      const result = await transactionService.getHistory(
        account.id,
        page,
        100,
      )

      for (const transaction of result.content) {
        unique.set(transaction.referenceNumber, transaction)
      }

      page++

      totalPages = result.totalPages
    }
  }

  return [...unique.values()].sort(
    (a, b) =>
      new Date(b.createdAt).getTime() -
      new Date(a.createdAt).getTime(),
  )
}

export function calculateFinancialActivity(
  accounts: BankAccount[],
  transactions: BankTransaction[],
) {
  const ownedAccounts = new Set(
    accounts.map(account => account.accountNumber),
  )

  const dateKey = (date: Date) =>
    date.toLocaleDateString('en-CA', {
      timeZone: 'Asia/Kolkata',
    })

  const days = Array.from({ length: 7 }, (_, index) => {
    const date = new Date(
      Date.now() - (6 - index) * 86400000,
    )

    return {
      date: dateKey(date),
      day: date.toLocaleDateString('en-IN', {
        weekday: 'short',
        timeZone: 'Asia/Kolkata',
      }),
      inflow: 0,
      outflow: 0,
    }
  })

  for (const transaction of transactions) {
    if (transaction.status !== 'SUCCESS') continue

    const day = days.find(
      item =>
        item.date === dateKey(new Date(transaction.createdAt)),
    )

    if (!day) continue

    const incoming = ownedAccounts.has(
      transaction.targetAccountNumber ?? '',
    )

    const outgoing = ownedAccounts.has(
      transaction.sourceAccountNumber ?? '',
    )

    const amount = Math.round(Number(transaction.amount) * 100)

    if (incoming && !outgoing) {
      day.inflow += amount
    }

    if (outgoing && !incoming) {
      day.outflow += amount
    }
  }

  const chartData = days.map(day => ({
    ...day,
    inflow: day.inflow / 100,
    outflow: day.outflow / 100,
  }))

  return {
    chartData,
    totalInflow: days.reduce(
      (sum, day) => sum + day.inflow, 0,
    ) / 100,
    totalOutflow: days.reduce(
      (sum, day) => sum + day.outflow, 0,
    ) / 100,
    recentTransactions: transactions.slice(0, 5),
  }
}


