import { Link } from 'react-router-dom'
import { api, type Category, type Priority } from '../api'
import { CATEGORIES, CATEGORY, PRIORITIES, PRIORITY, duration } from '../labels'
import { useLoad } from '../useLoad'

function Breakdown<K extends string>({ title, keys, labels, values }: {
  title: string
  keys: K[]
  labels: Record<K, string>
  values: Partial<Record<K, number>>
}) {
  const max = Math.max(1, ...keys.map((k) => values[k] ?? 0))
  return (
    <section className="panel">
      <h2>{title}</h2>
      <ul className="bars">
        {keys.map((k) => {
          const v = values[k] ?? 0
          return (
            <li key={k}>
              <span>{labels[k]}</span>
              <span className="bar" aria-hidden="true">
                <i style={{ width: `${(v / max) * 100}%` }} />
              </span>
              <span className="num">{v}</span>
            </li>
          )
        })}
      </ul>
    </section>
  )
}

function Compliance({ label, value }: { label: string; value: number }) {
  const tone = value >= 90 ? 'good' : value >= 75 ? 'warn' : 'bad'
  return (
    <div className="compliance">
      <div className="compliance-head">
        <span>{label}</span>
        <strong className={`tone-${tone}`}>{value.toLocaleString('es-AR')} %</strong>
      </div>
      <span className="meter" aria-hidden="true">
        <i className={`tone-${tone}`} style={{ width: `${value}%` }} />
      </span>
    </div>
  )
}

export default function DashboardPage() {
  const { data, error, loading } = useLoad(() => api.dashboard(), [])

  if (loading && !data) return <p className="muted">Cargando…</p>
  if (error || !data) return <p className="error">{error}</p>

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Tablero</h1>
          <p className="muted">Estado de la mesa en este momento y cumplimiento de los plazos.</p>
        </div>
      </div>

      <div className="kpis">
        <div className="kpi">
          <span>Abiertos sin tomar</span>
          <strong>{data.open}</strong>
        </div>
        <div className="kpi">
          <span>En curso</span>
          <strong>{data.inProgress}</strong>
        </div>
        <div className="kpi">
          <span>Esperando al usuario</span>
          <strong>{data.waitingUser}</strong>
        </div>
        <Link to="/cola" className={`kpi alert ${data.breachedActive > 0 ? 'on' : ''}`}>
          <span>Activos con plazo vencido</span>
          <strong>{data.breachedActive}</strong>
        </Link>
      </div>

      <div className="grid-2">
        <section className="panel">
          <h2>Cumplimiento de plazos</h2>
          <Compliance label="Primera respuesta a tiempo" value={data.firstResponseSlaCompliance} />
          <Compliance label="Resolución a tiempo" value={data.resolutionSlaCompliance} />
          <dl className="averages">
            <dt>Primera respuesta promedio</dt>
            <dd>{data.avgFirstResponseMinutes != null ? duration(data.avgFirstResponseMinutes) : '—'}</dd>
            <dt>Resolución promedio</dt>
            <dd>{data.avgResolutionMinutes != null ? duration(data.avgResolutionMinutes) : '—'}</dd>
          </dl>
        </section>
        <Breakdown<Priority> title="Activos por prioridad" keys={PRIORITIES} labels={PRIORITY} values={data.activeByPriority} />
        <Breakdown<Category> title="Activos por categoría" keys={CATEGORIES} labels={CATEGORY} values={data.activeByCategory} />
      </div>
    </>
  )
}
