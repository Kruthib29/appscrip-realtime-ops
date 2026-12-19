import React from 'react'

const paths = {
  activity: <><path d="M2 12h4l3-8 4 16 3-8h6" /></>,
  devices: <><rect x="3" y="4" width="18" height="13" rx="2" /><path d="M8 21h8m-4-4v4" /></>,
  online: <><path d="M4 9a12 12 0 0 1 16 0M7 12a8 8 0 0 1 10 0m-7 3a3 3 0 0 1 4 0" /><circle cx="12" cy="18" r="1" /></>,
  incident: <><path d="m10.3 4.8-8 13.5A2 2 0 0 0 4 21h16a2 2 0 0 0 1.7-2.7l-8-13.5a2 2 0 0 0-3.4 0Z" /><path d="M12 9v4m0 4h.01" /></>,
  events: <><path d="m13 2-9 12h7l-1 8 10-13h-7l1-7Z" /></>,
  rules: <><path d="M4 7h10m4 0h2M4 17h2m4 0h10" /><circle cx="16" cy="7" r="2" /><circle cx="8" cy="17" r="2" /></>,
  bell: <><path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9m-8 12a2 2 0 0 0 4 0" /></>,
  plus: <path d="M12 5v14M5 12h14" />,
  send: <><path d="m22 2-7 20-4-9-9-4 20-7ZM22 2 11 13" /></>,
  clock: <><circle cx="12" cy="12" r="9" /><path d="M12 7v5l3 2" /></>,
  close: <path d="m6 6 12 12M18 6 6 18" />,
  refresh: <><path d="M20 7v5h-5M4 17v-5h5" /><path d="M5.5 9a7 7 0 0 1 12-2L20 12M4 12l2.5 5a7 7 0 0 0 12-2" /></>,
  list: <><path d="M9 6h12M9 12h12M9 18h12M3 6h2M3 12h2M3 18h2" /></>,
  check: <path d="m5 12 4 4L19 6" />
}

export function Icon({ name, size = 20, className = '' }) {
  return <svg className={className} width={size} height={size} viewBox="0 0 24 24" fill="none"
    stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
    {paths[name]}
  </svg>
}

export function Badge({ value }) {
  const colors = {
    ONLINE: 'badge-green', SENT: 'badge-green', RESOLVED: 'badge-green',
    OFFLINE: 'badge-red', FAILED: 'badge-red', OPEN: 'badge-amber',
    PENDING: 'badge-amber', ACKNOWLEDGED: 'badge-blue', PROCESSED: 'badge-green'
  }
  return <span className={`badge ${colors[value] || 'badge-neutral'}`}>{value || 'UNKNOWN'}</span>
}

export function Panel({ title, subtitle, icon, action, children }) {
  return <section className="panel">
    <div className="panel-heading">
      <div className="flex min-w-0 items-center gap-3">
        <span className="panel-icon"><Icon name={icon} /></span>
        <div><h2 className="panel-title">{title}</h2><p className="panel-subtitle">{subtitle}</p></div>
      </div>
      {action}
    </div>
    {children}
  </section>
}

export function Empty({ title, children }) {
  return <div className="empty-state"><Icon name="list" size={24} className="text-slate-400" />
    <p className="mt-2 font-semibold text-slate-600">{title}</p>
    {children && <p className="mt-1 text-sm text-slate-500">{children}</p>}
  </div>
}

export function formatTime(value) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return '—'
  return new Intl.DateTimeFormat(undefined, {
    month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit', second: '2-digit'
  }).format(date)
}

export function JsonBlock({ value }) {
  let content = value
  if (typeof value === 'string') {
    try { content = JSON.parse(value) } catch { content = value }
  }
  return <pre className="json-block">{typeof content === 'string' ? content : JSON.stringify(content ?? {}, null, 2)}</pre>
}
