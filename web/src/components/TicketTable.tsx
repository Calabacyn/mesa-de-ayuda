import { Link } from 'react-router-dom'
import type { TicketSummary } from '../api'
import { CATEGORY, ago } from '../labels'
import { PriorityTag, SlaBadge, StatusPill } from './Badges'

export default function TicketTable({ tickets, showRequester }: { tickets: TicketSummary[]; showRequester: boolean }) {
  if (tickets.length === 0) {
    return <p className="empty">No hay tickets con estos filtros.</p>
  }
  return (
    <div className="table-wrap">
      <table className="tickets">
        <thead>
          <tr>
            <th>#</th>
            <th>Asunto</th>
            <th>Prioridad</th>
            <th>Estado</th>
            <th>1.ª respuesta</th>
            <th>Resolución</th>
            {showRequester && <th>Solicitante</th>}
            <th>Asignado</th>
            <th>Creado</th>
          </tr>
        </thead>
        <tbody>
          {tickets.map((t) => (
            <tr key={t.id}>
              <td className="num">{t.id}</td>
              <td className="subject">
                <Link to={`/tickets/${t.id}`}>{t.title}</Link>
                <small>{CATEGORY[t.category]}</small>
              </td>
              <td>
                <PriorityTag priority={t.priority} />
              </td>
              <td>
                <StatusPill status={t.status} />
              </td>
              <td>
                <SlaBadge sla={t.firstResponseSla} compact={t.firstResponseSla.status === 'MET'} />
              </td>
              <td>
                <SlaBadge sla={t.resolutionSla} compact={t.resolutionSla.status === 'MET'} />
              </td>
              {showRequester && <td className="person">{t.requester.name}</td>}
              <td className={t.assignee ? 'person' : 'person muted'}>{t.assignee?.name ?? 'Sin asignar'}</td>
              <td className="muted nowrap">{ago(t.createdAt)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
