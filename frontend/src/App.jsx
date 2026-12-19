import React, { useEffect, useRef, useState } from 'react'
import { api } from './api'
import { useDashboard } from './useDashboard'
import { Icon } from './components/UI'
import FleetPanel from './components/FleetPanel'
import IncidentsPanel from './components/IncidentsPanel'
import RulesPanel from './components/RulesPanel'
import ActivityPanel from './components/ActivityPanel'

const stats = [
  { key: 'totalDevices', label: 'Total Devices', icon: 'devices', color: 'stat-blue', hint: 'Registered fleet' },
  { key: 'onlineDevices', label: 'Online Devices', icon: 'online', color: 'stat-green', hint: 'Currently connected' },
  { key: 'openIncidents', label: 'Open Incidents', icon: 'incident', color: 'stat-amber', hint: 'Awaiting review' },
  { key: 'totalEvents', label: 'Total Events', icon: 'events', color: 'stat-purple', hint: 'Ingested telemetry' }
]

function Header({ connected }) {
  return <header className="topbar">
    <div className="topbar-inner">
      <div className="flex min-w-0 items-center gap-3">
        <span className="brand-mark"><Icon name="activity" size={26} /></span>
        <div className="min-w-0">
          <p className="brand-label">Fleet control center</p>
          <h1 className="brand-title">Real-Time Fleet Operations Platform</h1>
        </div>
      </div>
      <span role="status" className={`connection ${connected ? 'connection-live' : 'connection-wait'}`}>
        <span className="status-dot" />{connected ? 'LIVE (SSE Connected)' : 'RECONNECTING...'}
      </span>
    </div>
  </header>
}

function SummaryCards({ summary, loading }) {
  return <div className="stats-grid">
    {stats.map(stat => <article key={stat.key} className="stat-card">
      <div className="flex items-start justify-between gap-2">
        <p className="stat-label">{stat.label}</p>
        <span className={`stat-icon ${stat.color}`}><Icon name={stat.icon} size={21} /></span>
      </div>
      <p className="stat-value">{loading ? '—' : (summary[stat.key] ?? 0).toLocaleString()}</p>
      <p className="stat-hint">{stat.hint}</p>
    </article>)}
  </div>
}

export default function App() {
  const { snapshot, connected, loading, error, refresh } = useDashboard()
  const [busy, setBusy] = useState(false)
  const [outage, setOutage] = useState(false)
  const [notice, setNotice] = useState(null)
  const outageAction = useRef(0)

  useEffect(() => {
    let active = true
    const action = outageAction.current
    if (connected) {
      api('/api/v1/admin/notifications/simulate-failure')
        .then(result => { if (active && action === outageAction.current) setOutage(result.fail) })
        .catch(() => {}) // The dashboard connection indicator reports connection problems.
    }
    return () => { active = false }
  }, [connected])

  async function runAction(action, message) {
    setBusy(true)
    setNotice(null)
    try {
      await action()
      setNotice({ text: message, error: false })
      refresh()
      return true
    } catch (err) {
      setNotice({ text: err.message || 'Request failed', error: true })
      return false
    } finally { setBusy(false) }
  }

  function toggleOutage() {
    outageAction.current += 1
    const next = !outage
    runAction(async () => {
      const result = await api(`/api/v1/admin/notifications/simulate-failure?fail=${next}`, { method: 'POST' })
      setOutage(result.fail)
    }, next ? 'Simulated notification outage enabled.' : 'Simulated notification outage disabled.')
  }

  function sendSample() {
    const event = {
      eventId: globalThis.crypto?.randomUUID?.() || `sample-${Date.now()}`,
      deviceId: 'fleet-demo-01', eventType: 'READING',
      deviceTimestamp: new Date().toISOString(), payload: { temperature: 92 }
    }
    runAction(() => api('/api/v1/events/batch', { method: 'POST', body: JSON.stringify([event]) }),
      'Sample temperature event sent.')
  }

  return <div className="app-shell">
    <Header connected={connected} />
    <main className="main-content">
      <div className="overview-heading">
        <div>
          <p className="eyebrow">Operations console <span>/</span> Overview</p>
          <h2 className="overview-title">Operations overview</h2>
          <p className="overview-description">Monitor fleet health, incoming telemetry and operational alerts.</p>
        </div>
        <div className="admin-actions">
          <button className="button-secondary" disabled={busy} onClick={sendSample}><Icon name="send" size={16} />Send sample event</button>
          <button className={`button-secondary ${outage ? 'outage-active' : ''}`} disabled={busy}
            aria-pressed={outage} onClick={toggleOutage}><Icon name="bell" size={16} />Simulate Notification Outage</button>
        </div>
      </div>
      {error && <div role="alert" className="message message-error">Could not load dashboard. {error}
        <button className="ml-3 underline" onClick={refresh}>Retry</button></div>}
      {notice && <div role={notice.error ? 'alert' : 'status'} className={`message ${notice.error ? 'message-error' : 'message-success'}`}>
        <span>{notice.text}</span><button aria-label="Dismiss message" onClick={() => setNotice(null)}><Icon name="close" size={16} /></button>
      </div>}
      <SummaryCards summary={snapshot.summary} loading={loading} />
      <div className="overview-grid">
        <FleetPanel devices={snapshot.devices} />
        <IncidentsPanel incidents={snapshot.incidents} busy={busy}
          onAction={(id, action) => runAction(() => api(`/api/v1/incidents/${id}/${action}`, { method: 'PATCH' }), `Incident ${action === 'resolve' ? 'resolved' : 'acknowledged'}.`)} />
      </div>
      <RulesPanel rules={snapshot.rules} busy={busy}
        onCreate={rule => runAction(() => api('/api/v1/rules', { method: 'POST', body: JSON.stringify(rule) }), 'Rule created.')}
        onToggle={id => runAction(() => api(`/api/v1/rules/${id}/toggle`, { method: 'PATCH' }), 'Rule updated.')} />
      <ActivityPanel snapshot={snapshot} />
      <footer className="footer">Fleet Operations Console <span>·</span> Live monitoring workspace</footer>
    </main>
  </div>
}
