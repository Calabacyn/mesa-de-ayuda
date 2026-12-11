import { createContext, useContext, useState, type ReactNode } from 'react'
import { api, session, type User } from './api'

interface AuthContextValue {
  user: User | null
  login: (email: string, password: string) => Promise<User>
  logout: () => void
}

const AuthContext = createContext<AuthContextValue | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(session.user())

  async function login(email: string, password: string) {
    const res = await api.login(email, password)
    session.save(res.token, res.user)
    setUser(res.user)
    return res.user
  }

  function logout() {
    session.clear()
    setUser(null)
  }

  return <AuthContext.Provider value={{ user, login, logout }}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth fuera de AuthProvider')
  return ctx
}

/** Ruta de inicio según el rol. */
export const homeFor = (user: User) => (user.role === 'AGENT' ? '/cola' : '/mis-tickets')
