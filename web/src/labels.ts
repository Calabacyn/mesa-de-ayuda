import type { Category, Priority, SlaInfo, SlaStatus, TicketStatus } from './api'

export const STATUS: Record<TicketStatus, string> = {
  OPEN: 'Abierto',
  IN_PROGRESS: 'En curso',
  WAITING_USER: 'Esperando al usuario',
  RESOLVED: 'Resuelto',
  CLOSED: 'Cerrado',
}

export const PRIORITY: Record<Priority, string> = {
  CRITICAL: 'Crítica',
  HIGH: 'Alta',
  MEDIUM: 'Media',
  LOW: 'Baja',
}

export const CATEGORY: Record<Category, string> = {
  ACCESS: 'Accesos',
  HARDWARE: 'Hardware',
  SOFTWARE: 'Software',
  NETWORK: 'Red',
  OTHER: 'Otro',
}

export const SLA: Record<SlaStatus, string> = {
  ON_TRACK: 'En plazo',
  AT_RISK: 'En riesgo',
  BREACHED: 'Vencido',
  MET: 'Cumplido',
}

/** Plazos por prioridad, igual que en el backend (Priority.java). */
export const SLA_TARGETS: Record<Priority, { response: string; resolution: string }> = {
  CRITICAL: { response: '1 h', resolution: '4 h' },
  HIGH: { response: '4 h', resolution: '1 día' },
  MEDIUM: { response: '1 día', resolution: '3 días' },
  LOW: { response: '2 días', resolution: '5 días' },
}

export const PRIORITIES: Priority[] = ['CRITICAL', 'HIGH', 'MEDIUM', 'LOW']
export const CATEGORIES: Category[] = ['ACCESS', 'HARDWARE', 'SOFTWARE', 'NETWORK', 'OTHER']
export const STATUSES: TicketStatus[] = ['OPEN', 'IN_PROGRESS', 'WAITING_USER', 'RESOLVED', 'CLOSED']

/** 135 → "2 h 15 min"; 3000 → "2 d 2 h". */
export function duration(totalMinutes: number): string {
  const m = Math.abs(Math.round(totalMinutes))
  const d = Math.floor(m / 1440)
  const h = Math.floor((m % 1440) / 60)
  const min = m % 60
  if (d > 0) return h > 0 ? `${d} d ${h} h` : `${d} d`
  if (h > 0) return min > 0 ? `${h} h ${min} min` : `${h} h`
  return `${min} min`
}

/** Texto corto del estado de un plazo. */
export function slaText(sla: SlaInfo): string {
  switch (sla.status) {
    case 'MET':
      return 'Cumplido'
    case 'BREACHED':
      return `Vencido por ${duration(sla.minutesRemaining)}`
    default:
      return `Vence en ${duration(sla.minutesRemaining)}`
  }
}

const dateFormat = new Intl.DateTimeFormat('es-AR', {
  day: 'numeric',
  month: 'short',
  hour: '2-digit',
  minute: '2-digit',
})

export function formatDate(iso: string): string {
  return dateFormat.format(new Date(iso))
}

/** Antigüedad en una sola unidad: "hace 5 min", "hace 3 h", "hace 2 d". */
export function ago(iso: string): string {
  const minutes = (Date.now() - new Date(iso).getTime()) / 60000
  if (minutes < 1) return 'recién'
  if (minutes < 60) return `hace ${Math.round(minutes)} min`
  if (minutes < 1440) return `hace ${Math.floor(minutes / 60)} h`
  return `hace ${Math.floor(minutes / 1440)} d`
}
