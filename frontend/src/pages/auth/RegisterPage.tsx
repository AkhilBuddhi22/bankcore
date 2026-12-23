import { useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import {
  User,
  Mail,
  LockKeyhole,
  ArrowRight,
  LoaderCircle,
  AlertCircle,
  UserPlus,
} from 'lucide-react'
import AuthLayout from '../../components/layout/AuthLayout'
import FormInput from '../../components/ui/FormInput'
import { useAuth } from '../../hooks/useAuth'
import { getApiError } from '../../services/api'

export default function RegisterPage() {
  const navigate = useNavigate()
  const { register } = useAuth()

  const [fullName, setFullName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  const strength = [
    password.length >= 8,
    /[A-Z]/.test(password),
    /[0-9]/.test(password),
    /[^A-Za-z0-9]/.test(password),
  ].filter(Boolean).length

  const strengthLabels = [
    'Very weak',
    'Weak',
    'Fair',
    'Good',
    'Strong',
  ]

  const strengthColors = [
    'bg-slate-200',
    'bg-red-500',
    'bg-amber-500',
    'bg-blue-500',
    'bg-emerald-500',
  ]

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    if (loading) return

    setError('')

    if (fullName.trim().length < 2) {
      setError('Please enter your full name.')
      return
    }

    if (password.length < 8) {
      setError('Password must contain at least 8 characters.')
      return
    }

    if (new TextEncoder().encode(password).length > 72) {
      setError('Password exceeds the supported 72-byte limit.')
      return
    }

    if (password !== confirmPassword) {
      setError('Passwords do not match.')
      return
    }

    setLoading(true)

    try {
      await register({
        fullName: fullName.trim(),
        email: email.trim(),
        password,
      })

      navigate('/dashboard', { replace: true })
    } catch (err) {
      setError(getApiError(err))
    } finally {
      setLoading(false)
    }
  }

  return (
    <AuthLayout>

      <div className="mb-7">
        <div className="mb-5 inline-flex rounded-2xl bg-blue-50 p-4 text-blue-600">
          <UserPlus size={28} />
        </div>

        <p className="text-xs font-bold uppercase tracking-[0.2em] text-blue-600">
          Start your journey
        </p>

        <h2 className="mt-3 text-4xl font-bold tracking-tight">
          Create your account.
        </h2>

        <p className="mt-3 text-sm leading-6 text-slate-500">
          Join BankCore and explore smarter digital banking.
        </p>
      </div>

      {error && (
        <div role="alert" className="mb-5 flex items-start gap-3 rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">
          <AlertCircle size={19} className="shrink-0" />
          {error}
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-4">

        <FormInput
          id="fullName"
          label="Full name"
          icon={<User size={19} />}
          placeholder="Enter your full name"
          value={fullName}
          onChange={event => setFullName(event.target.value)}
          autoComplete="name"
          minLength={2}
          maxLength={100}
          required
          disabled={loading}
        />

        <FormInput
          id="email"
          label="Email address"
          type="email"
          icon={<Mail size={19} />}
          placeholder="you@example.com"
          value={email}
          onChange={event => setEmail(event.target.value)}
          autoComplete="email"
          maxLength={254}
          required
          disabled={loading}
        />

        <FormInput
          id="password"
          label="Password"
          type="password"
          icon={<LockKeyhole size={19} />}
          placeholder="Create a strong password"
          value={password}
          onChange={event => setPassword(event.target.value)}
          autoComplete="new-password"
          minLength={8}
          maxLength={72}
          required
          disabled={loading}
        />

        {password && (
          <div>
            <div className="flex gap-1.5">
              {[1, 2, 3, 4].map(level => (
                <div
                  key={level}
                  className={`h-1.5 flex-1 rounded-full ${
                    level <= strength
                      ? strengthColors[strength]
                      : 'bg-slate-200'
                  }`}
                />
              ))}
            </div>

            <p className="mt-2 text-xs text-slate-500">
              Password strength: {strengthLabels[strength]}
            </p>
          </div>
        )}

        <FormInput
          id="confirmPassword"
          label="Confirm password"
          type="password"
          icon={<LockKeyhole size={19} />}
          placeholder="Re-enter your password"
          value={confirmPassword}
          onChange={event => setConfirmPassword(event.target.value)}
          autoComplete="new-password"
          required
          disabled={loading}
        />

        <button
          type="submit"
          disabled={loading}
          className="mt-2 flex w-full items-center justify-center gap-3 rounded-xl bg-blue-600 py-4 text-sm font-semibold text-white shadow-lg shadow-blue-600/20 hover:bg-blue-700"
        >
          {loading ? (
            <>
              <LoaderCircle size={20} className="animate-spin" />
              Creating account...
            </>
          ) : (
            <>
              Create account
              <ArrowRight size={19} />
            </>
          )}
        </button>
      </form>

      <p className="mt-6 text-center text-sm text-slate-500">
        Already have an account?{' '}
        <Link to="/login" className="font-semibold text-blue-600 hover:underline">
          Sign in
        </Link>
      </p>

    </AuthLayout>
  )
}
