import { useEffect, useState } from 'react'
import {
  LoaderCircle,
  CheckCircle2,
  AlertCircle,
} from 'lucide-react'
import { api } from '../../services/api'

type ServerStatus = 'checking' | 'ready' | 'unavailable'

export default function ServerReadiness() {
  const [status, setStatus] = useState<ServerStatus>('checking')
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    const controller = new AbortController()
    const deadline = Date.now() + 240000
    let timer: ReturnType<typeof setTimeout> | undefined

    async function checkServer() {
      if (controller.signal.aborted) return

      if (Date.now() >= deadline) {
        setStatus('unavailable')
        return
      }

      try {
        const response = await api.get('/health', {
          timeout: 15000,
          signal: controller.signal,
        })

        if (controller.signal.aborted) return

        if (response.data?.status === 'UP') {
          setStatus('ready')
          return
        }
      } catch {
        if (controller.signal.aborted) return
      }

      timer = setTimeout(checkServer, 5000)
    }

    void checkServer()

    return () => {
      controller.abort()
      clearTimeout(timer)
    }
  }, [attempt])

  return (
    <div
      role="status"
      aria-live="polite"
      className={`mb-5 flex items-start gap-3 rounded-xl border p-4 text-sm ${
        status === 'ready'
          ? 'border-emerald-200 bg-emerald-50 text-emerald-700'
          : status === 'checking'
            ? 'border-blue-200 bg-blue-50 text-blue-700'
            : 'border-amber-200 bg-amber-50 text-amber-800'
      }`}
    >
      {status === 'checking' && (
        <>
          <LoaderCircle size={20} className="shrink-0 animate-spin" />
          <div>
            <p className="font-semibold">Connecting to BankCore</p>
            <p className="mt-1 text-xs leading-5">
              The cloud server may take a few minutes to wake up.
              Please wait before signing in or registering.
            </p>
          </div>
        </>
      )}

      {status === 'ready' && (
        <>
          <CheckCircle2 size={20} className="shrink-0" />
          <p className="font-medium">BankCore server is ready</p>
        </>
      )}

      {status === 'unavailable' && (
        <>
          <AlertCircle size={20} className="shrink-0" />
          <div>
            <p className="font-semibold">Unable to connect</p>
            <p className="mt-1 text-xs">
              The server may be unavailable. Please try again.
            </p>
            <button
              type="button"
              className="mt-2 font-semibold underline"
              onClick={() => {
                setStatus('checking')
                setAttempt(value => value + 1)
              }}
            >
              Retry connection
            </button>
          </div>
        </>
      )}
    </div>
  )
}
