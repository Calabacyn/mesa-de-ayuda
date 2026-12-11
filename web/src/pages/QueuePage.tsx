import { useState } from 'react'
import { api, type Category, type Priority, type TicketFilters, type TicketStatus } from '../api'
import TicketTable from '../components/TicketTable'
import { CATEGORIES, CATEGORY, PRIORITIES, PRIORITY, STATUS, STATUSES } from '../labels'
import { useLoad } from '../useLoad'

const ACTIVE: TicketStatus[] = ['OPEN', 'IN_PROGRESS', 'WAITING_USER']

export default function QueuePage() {
  const [filters, setFilters] = useState<TicketFilters>({ status: '', priority: '', category: '', assignee: '', breachedOnly: false })
  const [onlyActive, setOnlyActive] = useState(true)
  const { data: agents } = useLoad(() => api.agents(), [])
  const { data, error, loading } = useLoad(() => api.tickets(filters), [JSON.stringify(filters)])

  const set = (patch: Partial<TicketFilters>) => setFilters((f) => ({ ...f, ...patch }))
  const tickets = (data ?? []).filter((t) => filters.status || !onlyActive || ACTIVE.includes(t.status))

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Cola de tickets</h1>
          <p className="muted">Ordenada del más nuevo al más viejo. Los plazos se recalculan en cada carga.</p>
        </div>
      </div>

      <div className="filters" role="search">
        <label>
          Estado
          <select value={filters.status} onChange={(e) => set({ status: e.target.value as TicketStatus | '' })}>
            <option value="">{onlyActive ? 'Activos' : 'Todos'}</option>
            {STATUSES.map((s) => (
              <option key={s} value={s}>
                {STATUS[s]}
              </option>
            ))}
          </select>
        </label>
        <label>
          Prioridad
          <select value={filters.priority} onChange={(e) => set({ priority: e.target.value as Priority | '' })}>
            <option value="">Todas</option>
            {PRIORITIES.map((p) => (
              <option key={p} value={p}>
                {PRIORITY[p]}
              </option>
            ))}
          </select>
        </label>
        <label>
          Categoría
          <select value={filters.category} onChange={(e) => set({ category: e.target.value as Category | '' })}>
            <option value="">Todas</option>
            {CATEGORIES.map((c) => (
              <option key={c} value={c}>
                {CATEGORY[c]}
              </option>
            ))}
          </select>
        </label>
        <label>
          Asignado
          <select value={filters.assignee} onChange={(e) => set({ assignee: e.target.value })}>
            <option value="">Cualquiera</option>
            <option value="me">A mí</option>
            <option value="unassigned">Sin asignar</option>
            {agents?.map((a) => (
              <option key={a.id} value={String(a.id)}>
                {a.name}
              </option>
            ))}
          </select>
        </label>
        <label className="check">
          <input type="checkbox" checked={onlyActive} onChange={(e) => setOnlyActive(e.target.checked)} disabled={!!filters.status} />
          Solo activos
        </label>
        <label className="check">
          <input type="checkbox" checked={!!filters.breachedOnly} onChange={(e) => set({ breachedOnly: e.target.checked })} />
          Solo vencidos
        </label>
      </div>

      {loading && !data && <p className="muted">Cargando…</p>}
      {error && <p className="error">{error}</p>}
      {data && (
        <>
          <p className="count">{tickets.length} tickets</p>
          <TicketTable tickets={tickets} showRequester />
        </>
      )}
    </>
  )
}
