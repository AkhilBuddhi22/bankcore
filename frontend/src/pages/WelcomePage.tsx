import {
  ArrowRight,
  ArrowUpRight,
  ArrowDownLeft,
  ShieldCheck,
  Wallet,
  ArrowLeftRight,
  ChartNoAxesCombined,
  LockKeyhole,
  CheckCircle2,
  Menu,
  X,
  Code2,
} from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import Logo from '../components/ui/Logo'
import BankCard from '../components/ui/BankCard'

const features = [
  {
    icon: Wallet,
    title: 'All your accounts. One place.',
    description: 'Create and manage savings and current accounts with a clear view of your available balance.',
  },
  {
    icon: ArrowLeftRight,
    title: 'Seamless money transfers',
    description: 'Send funds between BankCore accounts with reliable and consistent transaction processing.',
  },
  {
    icon: ShieldCheck,
    title: 'Security by design',
    description: 'Protected authentication, role-based access and account ownership verification.',
  },
  {
    icon: ChartNoAxesCombined,
    title: 'Understand your finances',
    description: 'Explore your transaction history and track your financial activity from one dashboard.',
  },
  {
    icon: LockKeyhole,
    title: 'Protected transactions',
    description: 'Idempotent requests help prevent accidental duplicate financial operations.',
  },
  {
    icon: CheckCircle2,
    title: 'Transparent activity',
    description: 'Review transaction references, statuses and account activity whenever you need.',
  },
]

export default function WelcomePage() {
  const [menuOpen, setMenuOpen] = useState(false)

  return (
    <div className="min-h-screen bg-white">

      {/* Navigation */}
      <header className="sticky top-0 z-50 border-b border-slate-200 bg-white/95 backdrop-blur-xl">
        <nav className="mx-auto flex h-20 max-w-7xl items-center justify-between px-6 lg:px-10">
          <Link to="/" aria-label="BankCore home">
            <Logo />
          </Link>

          <div className="hidden items-center gap-9 text-sm font-medium text-slate-600 md:flex">
            <a href="#home" className="hover:text-blue-600">Home</a>
            <a href="#features" className="hover:text-blue-600">Features</a>
            <a href="#security" className="hover:text-blue-600">Security</a>
          </div>

          <div className="hidden items-center gap-5 md:flex">
            <Link to="/login" className="text-sm font-semibold text-slate-700 hover:text-blue-600">
              Sign in
            </Link>
            <Link to="/register" className="rounded-xl bg-blue-600 px-6 py-3 text-sm font-semibold text-white shadow-lg shadow-blue-600/20 hover:bg-blue-700">
              Get started
            </Link>
          </div>

          <button
            className="rounded-lg p-2 text-slate-700 md:hidden"
            aria-label="Toggle navigation"
            aria-expanded={menuOpen}
            onClick={() => setMenuOpen(!menuOpen)}
          >
            {menuOpen ? <X /> : <Menu />}
          </button>
        </nav>

        {menuOpen && (
          <div className="space-y-4 border-t border-slate-200 px-6 py-5 md:hidden">
            <a href="#home" onClick={() => setMenuOpen(false)} className="block">Home</a>
            <a href="#features" onClick={() => setMenuOpen(false)} className="block">Features</a>
            <a href="#security" onClick={() => setMenuOpen(false)} className="block">Security</a>
            <Link to="/login" className="block font-semibold text-blue-600">Sign in</Link>
            <Link to="/register" className="block rounded-xl bg-blue-600 p-3 text-center font-semibold text-white">
              Get started
            </Link>
          </div>
        )}
      </header>

      {/* Hero */}
      <section id="home" className="hero-grid relative isolate overflow-hidden bg-[#071120] text-white">
        <div className="pointer-events-none absolute -right-32 top-0 h-[600px] w-[600px] rounded-full bg-blue-600/20 blur-[140px]" />
        <div className="pointer-events-none absolute -bottom-40 left-0 h-96 w-96 rounded-full bg-indigo-600/15 blur-[120px]" />

        <div className="relative mx-auto grid max-w-7xl items-center gap-12 px-6 py-20 lg:min-h-[650px] lg:grid-cols-2 lg:px-10 lg:py-24">

          <div>
            <div className="inline-flex items-center gap-2 rounded-full border border-blue-400/20 bg-blue-400/10 px-4 py-2 text-xs font-medium text-blue-300">
              <span className="h-2 w-2 rounded-full bg-blue-400" />
              THE NEXT GENERATION OF DIGITAL BANKING
            </div>

            <h1 className="mt-8 text-5xl font-bold leading-[1.08] tracking-tight sm:text-6xl xl:text-7xl">
              Your money.
              <br />
              Your control.
              <br />
              <span className="bg-gradient-to-r from-blue-400 to-cyan-300 bg-clip-text text-transparent">
                Your future.
              </span>
            </h1>

            <p className="mt-7 max-w-lg text-lg leading-relaxed text-slate-400">
              Experience a smarter way to manage your finances.
              Create accounts, transfer funds and take control
              of your financial activity with BankCore.
            </p>

            <div className="mt-9 flex flex-wrap gap-4">
              <Link to="/register" className="inline-flex items-center gap-3 rounded-xl bg-blue-600 px-7 py-4 font-semibold shadow-xl shadow-blue-600/25 hover:bg-blue-500">
                Open an account
                <ArrowRight size={19} />
              </Link>

              <a href="#features" className="inline-flex items-center gap-2 rounded-xl border border-slate-600 px-7 py-4 font-semibold hover:border-blue-400 hover:bg-white/5">
                Explore features
                <ArrowUpRight size={18} />
              </a>
            </div>

            <div className="mt-10 flex flex-wrap gap-x-6 gap-y-3 text-xs text-slate-400">
              <span className="flex items-center gap-2">
                <ShieldCheck size={17} className="text-emerald-400" />
                Protected access
              </span>
              <span className="flex items-center gap-2">
                <CheckCircle2 size={17} className="text-emerald-400" />
                No real money involved
              </span>
            </div>
          </div>

          {/* Illustrative banking interface */}
          <div className="relative mx-auto flex min-h-[430px] w-full max-w-[540px] items-center justify-center">

            <div className="absolute h-[350px] w-[350px] rounded-full border border-blue-400/10" />
            <div className="absolute h-[420px] w-[420px] max-w-full rounded-full border border-blue-400/10" />

            <div className="absolute right-0 -top-8 z-30 w-52 rounded-2xl border border-white/15 bg-slate-800/90 p-5 shadow-2xl backdrop-blur-xl sm:w-60">
              <div className="flex items-center justify-between">
                <p className="text-xs text-slate-400">Available balance</p>
                <Wallet size={18} className="text-blue-400" />
              </div>
              <p className="mt-3 text-2xl font-bold">INR 48,500.00</p>
              <p className="mt-2 text-xs text-slate-400">Illustrative balance</p>
              <div className="mt-4 flex h-10 items-end gap-1">
                {[35, 55, 45, 75, 50, 80, 65, 90, 75, 100].map((height, index) => (
                  <div
                    key={index}
                    className="flex-1 rounded-t-sm bg-gradient-to-t from-blue-700 to-blue-400"
                    style={{ height: `${height}%` }}
                  />
                ))}
              </div>
            </div>

            <div className="relative z-20 w-[85%]">
              <BankCard />
            </div>

            <div className="absolute bottom-3 left-0 z-30 flex items-center gap-3 rounded-2xl border border-white/15 bg-slate-800/95 p-4 shadow-2xl backdrop-blur-xl">
              <div className="rounded-xl bg-emerald-500/15 p-3 text-emerald-400">
                <ArrowDownLeft size={23} />
              </div>
              <div>
                <p className="text-sm font-semibold">Deposit successful</p>
                <p className="mt-1 text-xs text-slate-400">Example transaction</p>
              </div>
              <span className="ml-3 text-sm font-bold text-emerald-400">+5,000</span>
            </div>

            <div className="absolute bottom-0 right-0 text-[10px] uppercase tracking-widest text-slate-500">
              Product preview
            </div>
          </div>
        </div>
      </section>

      {/* Technical highlights */}
      <section className="border-b border-slate-200 bg-slate-50">
        <div className="mx-auto grid max-w-7xl grid-cols-2 gap-6 px-6 py-10 text-center md:grid-cols-4">
          {[
            ['96', 'Backend tests passed'],
            ['JWT', 'Authentication'],
            ['ACID', 'Database transactions'],
            ['RBAC', 'Access control'],
          ].map(([value, label]) => (
            <div key={label}>
              <p className="text-3xl font-bold tracking-tight text-blue-600">{value}</p>
              <p className="mt-2 text-sm text-slate-500">{label}</p>
            </div>
          ))}
        </div>
      </section>

      {/* Features */}
      <section id="features" className="scroll-mt-20 mx-auto max-w-7xl px-6 py-24 lg:px-10">
        <div className="mx-auto max-w-2xl text-center">
          <p className="text-sm font-bold uppercase tracking-[0.2em] text-blue-600">
            Built around you
          </p>
          <h2 className="mt-4 text-4xl font-bold tracking-tight text-slate-900 sm:text-5xl">
            Everything you need to bank smarter.
          </h2>
          <p className="mt-5 text-lg leading-relaxed text-slate-500">
            A modern banking experience backed by reliable
            financial transaction management.
          </p>
        </div>

        <div className="mt-14 grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
          {features.map(({ icon: Icon, title, description }) => (
            <article key={title} className="group rounded-2xl border border-slate-200 bg-white p-8 transition-all hover:-translate-y-1 hover:border-blue-200 hover:shadow-xl hover:shadow-blue-950/5">
              <div className="inline-flex rounded-2xl bg-blue-50 p-4 text-blue-600 transition-colors group-hover:bg-blue-600 group-hover:text-white">
                <Icon size={27} />
              </div>
              <h3 className="mt-6 text-xl font-bold text-slate-900">{title}</h3>
              <p className="mt-3 text-sm leading-7 text-slate-500">{description}</p>
            </article>
          ))}
        </div>
      </section>

      {/* Security */}
      <section id="security" className="scroll-mt-20 bg-slate-50 px-6 py-20">
        <div className="mx-auto grid max-w-6xl items-center gap-12 lg:grid-cols-2">
          <div className="flex min-h-80 items-center justify-center rounded-3xl bg-gradient-to-br from-slate-900 to-blue-950 p-12">
            <div className="rounded-full border border-blue-400/20 p-8">
              <div className="rounded-full border border-blue-400/30 bg-blue-500/10 p-10">
                <ShieldCheck size={100} strokeWidth={1.3} className="text-blue-400" />
              </div>
            </div>
          </div>

          <div>
            <p className="text-sm font-bold uppercase tracking-widest text-blue-600">Security first</p>
            <h2 className="mt-4 text-4xl font-bold tracking-tight">
              Built with protection at its core.
            </h2>
            <p className="mt-5 leading-7 text-slate-500">
              BankCore combines modern backend engineering
              with a simple digital banking experience.
            </p>

            <div className="mt-7 space-y-4">
              {[
                'JWT-based authentication',
                'BCrypt password hashing',
                'Role-based authorization',
                'Duplicate transaction prevention',
                'Administrative audit logging',
              ].map(item => (
                <div key={item} className="flex items-center gap-3 text-sm font-medium text-slate-700">
                  <CheckCircle2 size={20} className="text-emerald-500" />
                  {item}
                </div>
              ))}
            </div>
          </div>
        </div>
      </section>

      {/* Call to action */}
      <section className="px-6 py-20">
        <div className="mx-auto max-w-6xl overflow-hidden rounded-3xl bg-gradient-to-r from-blue-700 to-indigo-900 px-8 py-16 text-center text-white">
          <h2 className="text-3xl font-bold sm:text-5xl">
            Your smarter banking journey starts here.
          </h2>
          <p className="mx-auto mt-5 max-w-xl text-blue-200">
            Discover BankCore and explore a modern,
            full-stack digital banking experience.
          </p>
          <Link to="/register" className="mt-8 inline-flex items-center gap-3 rounded-xl bg-white px-7 py-4 font-bold text-blue-700 hover:bg-blue-50">
            Create your account
            <ArrowRight size={19} />
          </Link>
        </div>
      </section>

      {/* Footer */}
      <footer className="border-t border-slate-200 bg-slate-50 px-6 py-10">
        <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-6">
          <Logo />

          <p className="max-w-md text-xs leading-6 text-slate-500">
            BankCore is an educational banking simulation.
            It is not a licensed bank and does not process real money.
          </p>

          <a
            href="https://github.com/AkhilBuddhi22/bankcore"
            target="_blank"
            rel="noreferrer"
            className="flex items-center gap-2 text-sm font-medium text-slate-600 hover:text-blue-600"
          >
            <Code2 size={20} />
            Source code
          </a>
        </div>
        <div className="mx-auto mt-8 max-w-7xl border-t border-slate-200 pt-6 text-center text-xs text-slate-400">
          Copyright {new Date().getFullYear()} BankCore. Built by Akhil.
        </div>
      </footer>
    </div>
  )
}


