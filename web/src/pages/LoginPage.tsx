import { useEffect, useState, type FormEvent } from 'react'
import { Navigate, useNavigate } from 'react-router-dom'
import { homeFor, useAuth } from '../auth'

const DEMO_PASSWORD = 'demo1234'
const DEMO_ACCOUNTS = [
  { email: 'usuario@demo.com', name: 'Martina Gómez', role: 'Usuaria', hint: 'Abre tickets y sigue sus pedidos' },
  { email: 'agente@demo.com', name: 'Lucía Romero', role: 'Agente', hint: 'Atiende la cola y ve el tablero' },
]

export default function LoginPage() {
  const { user, login } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const [slow, setSlow] = useState(false)

  // El servidor gratuito se duerme: si tarda, se avisa en vez de dejar la pantalla congelada.
  useEffect(() => {
    if (!busy) return setSlow(false)
    const timer = setTimeout(() => setSlow(true), 3000)
    return () => clearTimeout(timer)
  }, [busy])

  if (user) return <Navigate to={homeFor(user)} replace />

  async function enter(mail: string, pass: string) {
    setBusy(true)
    setError(null)
    try {
      const logged = await login(mail, pass)
      navigate(homeFor(logged), { replace: true })
    } catch (e) {
      setError(e instanceof Error ? e.message : 'No se pudo ingresar')
    } finally {
      setBusy(false)
    }
  }

  function submit(e: FormEvent) {
    e.preventDefault()
    void enter(email, password)
  }

  return (
    <div className="login">
      <section className="login-intro">
        <div className="brand big">
          <svg viewBox="0 0 32 32" aria-hidden="true">
            <path d="M6 10h20v4a2.5 2.5 0 0 0 0 5v4H6v-4a2.5 2.5 0 0 0 0-5z" fill="currentColor" />
          </svg>
          Mesa de ayuda
        </div>
        <h1>Pedidos de soporte con plazos que se cumplen.</h1>
        <p>
          Cada ticket tiene un plazo de primera respuesta y otro de resolución según su prioridad. La cola marca lo que
          está en riesgo o vencido antes de que sea tarde.
        </p>
        <ul className="stack">
          <li>Java 21 · Spring Boot · JPA</li>
          <li>React · TypeScript</li>
          <li>JWT · roles</li>
          <li>JUnit · Playwright</li>
        </ul>
      </section>

      <section className="login-card">
        <h2>Probar la demo</h2>
        <p className="muted">Entrá con una cuenta de prueba, sin registrarte.</p>
        <div className="demo-accounts">
          {DEMO_ACCOUNTS.map((a) => (
            <button key={a.email} className="demo" disabled={busy} onClick={() => void enter(a.email, DEMO_PASSWORD)}>
              <span className="demo-role">{a.role}</span>
              <strong>{a.name}</strong>
              <small>{a.hint}</small>
            </button>
          ))}
        </div>

        <div className="divider">
          <span>o con email y contraseña</span>
        </div>

        <form onSubmit={submit} className="form">
          <label>
            Email
            <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} autoComplete="username" required />
          </label>
          <label>
            Contraseña
            <input
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              autoComplete="current-password"
              required
            />
          </label>
          {error && (
            <p className="error" role="alert">
              {error}
            </p>
          )}
          {slow && <p className="notice">El servidor de la demo se estaba durmiendo; puede tardar hasta un minuto en despertar.</p>}
          <button className="primary" disabled={busy}>
            {busy ? 'Ingresando…' : 'Ingresar'}
          </button>
        </form>
        <p className="muted small">
          Cuentas de prueba: <code>usuario@demo.com</code> y <code>agente@demo.com</code>, contraseña <code>{DEMO_PASSWORD}</code>.
        </p>
      </section>
    </div>
  )
}
