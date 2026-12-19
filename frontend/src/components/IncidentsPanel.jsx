import React from 'react'
import { Badge, Empty, Panel, formatTime } from './UI'

export default function IncidentsPanel({ incidents, onAction, busy }) {
  const ordered = [...incidents].sort((a, b) => new Date(b.updatedAt) - new Date(a.updatedAt))
  return <Panel title="Incidents" subtitle="Review and manage fleet alerts" icon="incident"
    action={<span className="count-pill">{incidents.length} total</span>}>
    {ordered.length === 0 ? <Empty title="No incidents">Matching rules will create incidents here.</Empty> :
      <div className="divide-y divide-slate-100">{ordered.map(incident => <article key={incident.id} className="incident-row">
        <div className="flex flex-wrap items-start justify-between gap-2">
          <h3 className="font-semibold text-slate-800">{incident.ruleName}</h3><Badge value={incident.status} />
        </div>
        <p className="mt-1 text-xs font-medium text-slate-500">{incident.deviceId} · {incident.severity || '—'} · {incident.occurrenceCount} occurrences</p>
        <p className="mt-2 text-sm text-slate-600">{incident.summary}</p>
        <p className="mt-2 text-xs text-slate-500">Created {formatTime(incident.createdAt)} · Updated {formatTime(incident.updatedAt)}</p>
        {incident.resolvedAt && <p className="mt-1 text-xs text-slate-500">Resolved {formatTime(incident.resolvedAt)}</p>}
        {incident.status !== 'RESOLVED' && <div className="mt-3 flex flex-wrap gap-2">
          <button className="button-secondary" disabled={busy || incident.status === 'ACKNOWLEDGED'}
            onClick={() => onAction(incident.id, 'acknowledge')}>Acknowledge</button>
          <button className="button-secondary" disabled={busy}
            onClick={() => onAction(incident.id, 'resolve')}>Resolve</button>
        </div>}
      </article>)}</div>}
  </Panel>
}
