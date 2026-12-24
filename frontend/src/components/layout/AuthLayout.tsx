import type { ReactNode } from 'react'
import { Link } from 'react-router-dom'
import { ArrowLeft, ShieldCheck, CheckCircle2 } from 'lucide-react'
import Logo from '../ui/Logo'
import BankCard from '../ui/BankCard'
import ServerReadiness from '../ui/ServerReadiness'

export default function AuthLayout({
  children,
}: {
  children: ReactNode
}) {
  return (
    <main className="grid min-h-screen bg-white lg:grid-cols-2">

      <aside className="hero-grid relative hidden overflow-hidden bg-[#071120] p-12 text-white lg:flex lg:flex-col xl:p-16">

        <div className="pointer-events-none absolute right-0 top-1/4 h-96 w-96 rounded-full bg-blue-600/20 blur-[120px]" />

        <Link to="/" className="relative z-10 self-start">
          <Logo light />
        </Link>

        <div className="relative z-10 my-auto py-12">
          <div className="inline-flex items-center gap-2 rounded-full border border-blue-400/20 bg-blue-500/10 px-4 py-2 text-xs font-semibold text-blue-300">
            <ShieldCheck size={16} />
            SMARTER DIGITAL BANKING
          </div>

          <h1 className="mt-7 text-5xl font-bold leading-tight tracking-tight xl:text-6xl">
            Bank smarter.
            <span className="block bg-gradient-to-r from-blue-400 to-cyan-300 bg-clip-text text-transparent">
              Live better.
            </span>
          </h1>

          <p className="mt-5 max-w-md text-lg leading-relaxed text-slate-400">
            Your finances. Your freedom. Manage your accounts
            and transactions from one modern banking platform.
          </p>

          <div className="mx-auto my-14 flex max-w-md justify-center">
            <BankCard />
          </div>

          <div className="space-y-4 text-sm text-slate-300">
            {[
              'Protected account access',
              'Reliable financial transactions',
              'Complete transaction visibility',
            ].map(item => (
              <div key={item} className="flex items-center gap-3">
                <CheckCircle2 size={19} className="text-emerald-400" />
                {item}
              </div>
            ))}
          </div>
        </div>

        <p className="relative text-xs text-slate-500">
          BankCore - Educational Banking Simulation
        </p>
      </aside>

      <section className="flex min-h-screen flex-col px-6 py-8 sm:px-12 xl:px-20">

        <div className="mb-8 lg:hidden">
          <Link to="/">
            <Logo />
          </Link>
        </div>

        <Link
          to="/"
          className="inline-flex items-center gap-2 self-start text-sm font-medium text-slate-500 hover:text-blue-600"
        >
          <ArrowLeft size={17} />
          Back to home
        </Link>

        <div className="mx-auto flex w-full max-w-[440px] flex-1 flex-col justify-center py-10">
          <ServerReadiness />
          {children}
        </div>

        <footer className="text-center text-xs leading-6 text-slate-400">
          BankCore is an educational banking simulation.
          <br />
          No real money is processed.
        </footer>
      </section>
    </main>
  )
}
