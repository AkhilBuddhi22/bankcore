import { Landmark, Wifi } from 'lucide-react'

export default function BankCard() {
  return (
    <div className="floating-card relative aspect-[1.65] w-full max-w-[390px] overflow-hidden rounded-[26px] border border-white/20 bg-gradient-to-br from-blue-500 via-blue-700 to-indigo-950 p-7 text-white shadow-2xl shadow-blue-950/60">

      <div className="absolute -right-16 -top-24 h-64 w-64 rounded-full border-[35px] border-white/5" />
      <div className="absolute -bottom-24 -left-16 h-64 w-64 rounded-full border-[35px] border-white/5" />

      <div className="relative flex items-center justify-between">
        <div className="flex items-center gap-2">
          <Landmark size={26} />
          <span className="text-xl font-bold">BankCore</span>
        </div>
        <span className="text-[10px] tracking-[0.2em] text-blue-200">
          PREMIUM
        </span>
      </div>

      <div className="relative mt-7 flex items-center gap-3">
        <div className="h-9 w-12 rounded-md border border-yellow-200/40 bg-gradient-to-br from-yellow-100 to-yellow-600">
          <div className="mx-auto h-full w-4 border-x border-yellow-800/40" />
        </div>
        <Wifi size={23} className="rotate-90 text-blue-200" />
      </div>

      <div className="relative mt-5 font-mono text-xl tracking-[0.15em] sm:text-2xl">
        **** **** **** 8285
      </div>

      <div className="relative mt-5 flex items-end justify-between">
        <div>
          <p className="text-[9px] tracking-widest text-blue-200">
            CARD HOLDER
          </p>
          <p className="mt-1 text-xs font-semibold tracking-wider">
            BANKCORE CUSTOMER
          </p>
        </div>

        <div className="flex">
          <div className="h-8 w-8 rounded-full bg-red-500" />
          <div className="-ml-3 h-8 w-8 rounded-full bg-amber-400/90" />
        </div>
      </div>
    </div>
  )
}
