import { Landmark } from 'lucide-react'

interface LogoProps {
  light?: boolean
}

export default function Logo({ light = false }: LogoProps) {
  return (
    <div className="flex items-center gap-3">
      <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-gradient-to-br from-blue-500 to-blue-700 text-white shadow-lg shadow-blue-600/20">
        <Landmark size={24} strokeWidth={2} />
      </div>

      <div>
        <span className={`text-2xl font-bold tracking-tight ${
          light ? 'text-white' : 'text-slate-900'
        }`}>
          Bank<span className="text-blue-500">Core</span>
        </span>
        <p className="text-[9px] font-semibold tracking-[0.2em] text-slate-400">
          DIGITAL BANKING
        </p>
      </div>
    </div>
  )
}
