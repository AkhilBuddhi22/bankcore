export function validateAmount(amount: string): string | null {
  const value = amount.trim()

  if (!/^\d{1,8}(\.\d{1,2})?$/.test(value)) {
    return 'Enter a valid amount with up to two decimal places.'
  }

  const numericAmount = Number(value)

  if (numericAmount < 0.01) {
    return 'The minimum transaction amount is INR 0.01.'
  }

  if (numericAmount > 10000000) {
    return 'The maximum transaction amount is INR 1,00,00,000.'
  }

  return null
}
