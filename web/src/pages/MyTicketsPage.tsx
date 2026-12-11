import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { api, type Category, type Priority } from '../api'
import TicketTable from '../components/TicketTable'
import { CATEGORIES, CATEGORY, PRIORITIES, PRIORITY, SLA_TARGETS } from '../labels'
import { useLoad } from '../useLoad'

function NewTicketForm({ onCancel }: { onCancel: () => void }) {
  const navigate = useNavigate()
  const [title, setTitle] = useState('')
  const [description, setDescription] = useState('')
  const [category, setCategory] = useState<Category>('SOFTWARE')
  const [priority, setPriority] = useState<Priority>('MEDIUM')
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  async function submit(e: FormEvent) {
    e.preventDefault()
    setBusy(true)
    setError(null)
    try {
      const created = await api.createTicket({ title, description, category, priority })
      navigate(`/tickets/${created.id}`)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No se pudo crear el ticket')
      setBusy(false)
    }
  }

  return (
    <form className="panel form new-ticket" onSubmit={submit}>
      <h2>Nuevo ticket</h2>
      <label>
        Asunto
        <input value={title} onChange={(e) => setTitle(e.target.value)} maxLength={150} required autoFocus />
      </label>
      <label>
        Descripción
        <textarea
          value={description}
          onChange={(e) => setDescription(e.target.value)}
          rows={5}
          maxLength={4000}
          placeholder="Qué pasa, desde cuándo y qué ya probaste."
          required
        />
      </label>
      <div className="row">
        <label>
          Categoría
          <select value={category} onChange={(e) => setCategory(e.target.value as Category)}>
            {CATEGORIES.map((c) => (
              <option key={c} value={c}>
                {CATEGORY[c]}
              </option>
            ))}
          </select>
        </label>
        <label>
          Prioridad
          <select value={priority} onChange={(e) => setPriority(e.target.value as Priority)}>
            {PRIORITIES.map((p) => (
              <option key={p} value={p}>
                {PRIORITY[p]}
              </option>
            ))}
          </select>
        </label>
      </div>
      <p className="muted small">
        Con prioridad {PRIORITY[priority].toLowerCase()}, la primera respuesta llega en menos de {SLA_TARGETS[priority].response} y
        la resolución en menos de {SLA_TARGETS[priority].resolution}.
      </p>
      {error && (
        <p className="error" role="alert">
          {error}
        </p>
      )}
      <div className="actions">
        <button type="button" className="secondary" onClick={onCancel}>
          Cancelar
        </button>
        <button className="primary" disabled={busy}>
          {busy ? 'Enviando…' : 'Crear ticket'}
        </button>
      </div>
    </form>
  )
}

export default function MyTicketsPage() {
  const [creating, setCreating] = useState(false)
  const { data, error, loading } = useLoad(() => api.tickets(), [])
  const active = data?.filter((t) => t.status !== 'CLOSED') ?? []
  const closed = data?.filter((t) => t.status === 'CLOSED') ?? []

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Mis tickets</h1>
          <p className="muted">Tus pedidos de soporte y en qué plazo se atienden.</p>
        </div>
        {!creating && (
          <button className="primary" onClick={() => setCreating(true)}>
            Nuevo ticket
          </button>
        )}
      </div>
      {creating && <NewTicketForm onCancel={() => setCreating(false)} />}
      {loading && <p className="muted">Cargando…</p>}
      {error && <p className="error">{error}</p>}
      {data && (
        <>
          <h2 className="section-title">Abiertos ({active.length})</h2>
          <TicketTable tickets={active} showRequester={false} />
          <h2 className="section-title">Cerrados ({closed.length})</h2>
          <TicketTable tickets={closed} showRequester={false} />
        </>
      )}
    </>
  )
}
