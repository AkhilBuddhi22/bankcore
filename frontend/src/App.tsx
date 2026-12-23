import { BrowserRouter, Routes, Route, Link } from 'react-router-dom'
import WelcomePage from './pages/WelcomePage'
import Logo from './components/ui/Logo'

function AuthPlaceholder({ register = false }: { register?: boolean }) {
  return (
    <main className="flex min-h-screen items-center justify-center bg-slate-50 p-6">
      <div className="w-full max-w-md rounded-3xl border border-slate-200 bg-white p-10 shadow-xl">
        <Logo />
        <h1 className="mt-8 text-3xl font-bold">
          {register ? 'Create your account' : 'Welcome back'}
        </h1>
        <p className="mt-4 leading-7 text-slate-500">
          The authentication form will be connected in the next development step.
        </p>
        <Link to="/" className="mt-7 inline-block font-semibold text-blue-600">
          Return to home
        </Link>
      </div>
    </main>
  )
}

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<WelcomePage />} />
        <Route path="/login" element={<AuthPlaceholder />} />
        <Route path="/register" element={<AuthPlaceholder register />} />
        <Route path="*" element={<WelcomePage />} />
      </Routes>
    </BrowserRouter>
  )
}
