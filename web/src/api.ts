export type Role = 'USER' | 'AGENT'
export type Priority = 'CRITICAL' | 'HIGH' | 'MEDIUM' | 'LOW'
export type TicketStatus = 'OPEN' | 'IN_PROGRESS' | 'WAITING_USER' | 'RESOLVED' | 'CLOSED'
export type Category = 'ACCESS' | 'HARDWARE' | 'SOFTWARE' | 'NETWORK' | 'OTHER'
export type SlaStatus = 'ON_TRACK' | 'AT_RISK' | 'BREACHED' | 'MET'

export interface User {
  id: number
  name: string
  email: string
  role: Role
}

export interface SlaInfo {
  dueAt: string
  status: SlaStatus
  minutesRemaining: number
}

export interface TicketSummary {
  id: number
  title: string
  category: Category
  priority: Priority
  status: TicketStatus
  requester: User
  assignee: User | null
  createdAt: string
  firstResponseSla: SlaInfo
  resolutionSla: SlaInfo
}

export interface Comment {
  id: number
  author: User
  body: string
  internal: boolean
  createdAt: string
}

export interface TicketEvent {
  id: number
  actor: User
  field: string
  oldValue: string | null
  newValue: string | null
  createdAt: string
}

export interface TicketDetail {
  ticket: TicketSummary
  description: string
  comments: Comment[]
  events: TicketEvent[]
  allowedTransitions: TicketStatus[]
}

export interface Dashboard {
  open: number
  inProgress: number
  waitingUser: number
  breachedActive: number
  avgFirstResponseMinutes: number | null
  avgResolutionMinutes: number | null
  firstResponseSlaCompliance: number
  resolutionSlaCompliance: number
  activeByCategory: Partial<Record<Category, number>>
  activeByPriority: Partial<Record<Priority, number>>
}

export interface TicketFilters {
  status?: TicketStatus | ''
  priority?: Priority | ''
  category?: Category | ''
  assignee?: string
  breachedOnly?: boolean
}

export interface NewTicket {
  title: string
  description: string
  category: Category
  priority: Priority
}

const BASE_URL = (import.meta.env.VITE_API_URL as string | undefined) ?? 'http://localhost:8090'
const TOKEN_KEY = 'mesa.token'
const USER_KEY = 'mesa.user'

export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

export const session = {
  token: () => localStorage.getItem(TOKEN_KEY),
  user: (): User | null => {
    const raw = localStorage.getItem(USER_KEY)
    return raw ? (JSON.parse(raw) as User) : null
  },
  save(token: string, user: User) {
    localStorage.setItem(TOKEN_KEY, token)
    localStorage.setItem(USER_KEY, JSON.stringify(user))
  },
  clear() {
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
  },
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const token = session.token()
  const headers: Record<string, string> = { 'Content-Type': 'application/json' }
  if (token) headers.Authorization = `Bearer ${token}`

  let res: Response
  try {
    res = await fetch(BASE_URL + path, { ...init, headers })
  } catch {
    throw new ApiError(0, 'No se pudo conectar con el servidor.')
  }

  if (res.status === 401 && token) {
    // Token vencido o inválido: se vuelve al login.
    session.clear()
    window.location.hash = '#/login'
    window.location.reload()
  }
  if (!res.ok) {
    let detail = `Error ${res.status}`
    try {
      const body = await res.json()
      if (body?.detail) detail = body.detail
    } catch {
      /* respuesta sin cuerpo JSON */
    }
    throw new ApiError(res.status, detail)
  }
  return (await res.json()) as T
}

function query(filters: TicketFilters): string {
  const params = new URLSearchParams()
  if (filters.status) params.set('status', filters.status)
  if (filters.priority) params.set('priority', filters.priority)
  if (filters.category) params.set('category', filters.category)
  if (filters.assignee) params.set('assignee', filters.assignee)
  if (filters.breachedOnly) params.set('breachedOnly', 'true')
  const qs = params.toString()
  return qs ? `?${qs}` : ''
}

const json = (body: unknown) => JSON.stringify(body)

export const api = {
  login: (email: string, password: string) =>
    request<{ token: string; user: User }>('/api/auth/login', { method: 'POST', body: json({ email, password }) }),
  tickets: (filters: TicketFilters = {}) => request<TicketSummary[]>(`/api/tickets${query(filters)}`),
  ticket: (id: number) => request<TicketDetail>(`/api/tickets/${id}`),
  createTicket: (ticket: NewTicket) => request<TicketSummary>('/api/tickets', { method: 'POST', body: json(ticket) }),
  updateTicket: (id: number, change: { status?: TicketStatus; priority?: Priority }) =>
    request<TicketSummary>(`/api/tickets/${id}`, { method: 'PATCH', body: json(change) }),
  assign: (id: number, assigneeId?: number) =>
    request<TicketSummary>(`/api/tickets/${id}/assign`, { method: 'POST', body: json({ assigneeId: assigneeId ?? null }) }),
  comment: (id: number, body: string, internal: boolean) =>
    request<Comment>(`/api/tickets/${id}/comments`, { method: 'POST', body: json({ body, internal }) }),
  dashboard: () => request<Dashboard>('/api/dashboard'),
  agents: () => request<User[]>('/api/users/agents'),
}
