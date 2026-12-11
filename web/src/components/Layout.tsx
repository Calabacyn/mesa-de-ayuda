import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth'

export default function Layout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  if (!user) return null
  const isAgent = user.role === 'AGENT'

  return (
    <div className="shell">
      <header className="topbar">
        <div className="brand">
          <svg viewBox="0 0 32 32" aria-hidden="true">
            <path d="M6 10h20v4a2.5 2.5 0 0 0 0 5v4H6v-4a2.5 2.5 0 0 0 0-5z" fill="currentColor" />
          </svg>
          Mesa de ayuda
        </div>
        <nav>
          {isAgent ? (
            <>
              <NavLink to="/cola">Cola de tickets</NavLink>
              <NavLink to="/tablero">Tablero</NavLink>
            </>
          ) : (
            <NavLink to="/mis-tickets">Mis tickets</NavLink>
          )}
        </nav>
        <div className="who">
          <span>
            {user.name}
            <small>{isAgent ? 'Agente' : 'Usuario'}</small>
          </span>
          <button
            className="link"
            onClick={() => {
              logout()
              navigate('/login')
            }}
          >
            Salir
          </button>
        </div>
      </header>
      <main className="content">
        <Outlet />
      </main>
    </div>
  )
}
