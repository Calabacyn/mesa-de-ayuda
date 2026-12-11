import { StrictMode, type ReactNode } from 'react'
import { createRoot } from 'react-dom/client'
import { HashRouter, Navigate, Route, Routes } from 'react-router-dom'
import type { Role } from './api'
import { AuthProvider, homeFor, useAuth } from './auth'
import Layout from './components/Layout'
import DashboardPage from './pages/DashboardPage'
import LoginPage from './pages/LoginPage'
import MyTicketsPage from './pages/MyTicketsPage'
import QueuePage from './pages/QueuePage'
import TicketDetailPage from './pages/TicketDetailPage'
import './index.css'

/** Exige sesión y, si se indica, un rol; si no, redirige. */
function RequireAuth({ role, children }: { role?: Role; children: ReactNode }) {
  const { user } = useAuth()
  if (!user) return <Navigate to="/login" replace />
  if (role && user.role !== role) return <Navigate to={homeFor(user)} replace />
  return children
}

function Home() {
  const { user } = useAuth()
  return <Navigate to={user ? homeFor(user) : '/login'} replace />
}

// HashRouter: GitHub Pages sirve archivos estáticos y no reescribe rutas.
createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <AuthProvider>
      <HashRouter>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route
            element={
              <RequireAuth>
                <Layout />
              </RequireAuth>
            }
          >
            <Route path="/mis-tickets" element={<RequireAuth role="USER"><MyTicketsPage /></RequireAuth>} />
            <Route path="/cola" element={<RequireAuth role="AGENT"><QueuePage /></RequireAuth>} />
            <Route path="/tablero" element={<RequireAuth role="AGENT"><DashboardPage /></RequireAuth>} />
            <Route path="/tickets/:id" element={<TicketDetailPage />} />
          </Route>
          <Route path="*" element={<Home />} />
        </Routes>
      </HashRouter>
    </AuthProvider>
  </StrictMode>,
)
