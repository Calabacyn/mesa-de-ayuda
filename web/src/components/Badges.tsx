import type { Priority, SlaInfo, TicketStatus } from '../api'
import { PRIORITY, SLA, STATUS, slaText } from '../labels'

export function StatusPill({ status }: { status: TicketStatus }) {
  return <span className={`pill status-${status}`}>{STATUS[status]}</span>
}

export function PriorityTag({ priority }: { priority: Priority }) {
  return (
    <span className={`priority priority-${priority}`}>
      <i aria-hidden="true" />
      {PRIORITY[priority]}
    </span>
  )
}

/** Estado de un plazo: color + texto, nunca solo color. */
export function SlaBadge({ sla, compact = false }: { sla: SlaInfo; compact?: boolean }) {
  return (
    <span className={`sla sla-${sla.status}`} title={`${SLA[sla.status]} · vence ${new Date(sla.dueAt).toLocaleString('es-AR')}`}>
      <i aria-hidden="true" />
      {compact ? SLA[sla.status] : slaText(sla)}
    </span>
  )
}
