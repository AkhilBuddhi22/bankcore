import { useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import {
  Mail,
  LockKeyhole,
  ArrowRight,
  LoaderCircle,
  AlertCircle,
  ShieldCheck,
} from 'lucide-react'
import AuthLayout from '../../components/layout/AuthLayout'
import FormInput from '../../components/ui/FormInput'
import { useAuth } from '../../hooks/useAuth'
import { getApiError } from '../../services/api'

export default function LoginPage() {
  const navigate = useNavigate()
  const { login } = useAuth()

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    if (loading) return

    setError('')
    setLoading(true)

    try {
      const user = await login({
        email: email.trim(),
        password,
      })

      navigate(
        user.role === 'ADMIN' ? '/admin' : '/dashboard',
        { replace: true },
      )
    } catch (err) {
      setError(getApiError(err))
    } finally {
      setLoading(false)
    }
  }

  return (
    <AuthLayout>

      <div className="mb-8">
        <div className="mb-6 inline-flex rounded-2xl bg-blue-50 p-4 text-blue-600">
          <LockKeyhole size={28} />
        </div>

        <p className="text-xs font-bold uppercase tracking-[0.2em] text-blue-600">
          Welcome to BankCore
        </p>

        <h2 className="mt-3 text-4xl font-bold tracking-tight text-slate-900">
          Welcome back.
        </h2>

        <p className="mt-3 text-sm leading-6 text-slate-500">
          Enter your credentials to access your banking dashboard.
        </p>
      </div>

      {error && (
        <div role="alert" className="mb-5 flex items-start gap-3 rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">
          <AlertCircle size={19} className="shrink-0" />
          {error}
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-5">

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
          placeholder="Enter your password"
          value={password}
          onChange={event => setPassword(event.target.value)}
          autoComplete="current-password"
          maxLength={72}
          required
          disabled={loading}
        />

        <button
          type="submit"
          disabled={loading}
          className="flex w-full items-center justify-center gap-3 rounded-xl bg-blue-600 py-4 text-sm font-semibold text-white shadow-lg shadow-blue-600/20 hover:bg-blue-700"
        >
          {loading ? (
            <>
              <LoaderCircle size={20} className="animate-spin" />
              Signing in...
            </>
          ) : (
            <>
              Sign in
              <ArrowRight size={19} />
            </>
          )}
        </button>
      </form>

      <p className="mt-7 text-center text-sm text-slate-500">
        New to BankCore?{' '}
        <Link to="/register" className="font-semibold text-blue-600 hover:underline">
          Create an account
        </Link>
      </p>

      <div className="mt-8 flex items-center justify-center gap-2 border-t border-slate-200 pt-6 text-xs text-slate-400">
        <ShieldCheck size={17} className="text-emerald-500" />
        Protected by BankCore authentication
      </div>

    </AuthLayout>
  )
}
