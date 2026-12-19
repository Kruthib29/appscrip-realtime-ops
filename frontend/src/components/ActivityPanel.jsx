import React, { useState } from 'react'
import { Badge, Empty, JsonBlock, Panel, formatTime } from './UI'

const tabs = [
  ['events', 'Live Event Stream'], ['evaluations', 'Rule Evaluation Logs'],
  ['outbox', 'Notification Outbox'], ['ingestionErrors', 'Ingestion Errors']
]

function EventList({ items }) {
  if (!items.length) return <Empty title="Waiting for events">Incoming device events will appear here live.</Empty>
  return <div className="table-wrap"><table className="data-table">
    <thead><tr><th>Device</th><th>Event type</th><th>Payload</th><th>Device timestamp</th><th>Processing</th></tr></thead>
    <tbody>{items.map(item => <tr key={item.id}>
      <td className="font-mono text-xs">{item.deviceId}</td><td className="font-semibold">{item.eventType}</td>
      <td><JsonBlock value={item.payloadJson} /></td><td className="whitespace-nowrap text-xs">{formatTime(item.deviceTimestamp)}</td>
      <td><Badge value={item.processingStatus} /></td>
    </tr>)}</tbody>
  </table></div>
}

function EvaluationList({ items }) {
  if (!items.length) return <Empty title="No evaluations yet">Rule results and their reasons appear after evaluation.</Empty>
  return <div className="table-wrap"><table className="data-table">
    <thead><tr><th>Rule</th><th>Device / event</th><th>Result</th><th>Reason</th><th>Evaluated</th></tr></thead>
    <tbody>{items.map(item => <tr key={item.id}>
      <td className="font-semibold">{item.ruleName}</td>
      <td>{item.deviceId}<div className="text-xs text-slate-500">{item.eventId || 'Scheduled check'}</div></td>
      <td><span className={`badge ${item.matched ? 'badge-amber' : 'badge-neutral'}`}>{item.matched ? 'MATCHED' : 'NO MATCH'}</span></td>
      <td>{item.reason}</td><td className="whitespace-nowrap text-xs">{formatTime(item.evaluatedAt)}</td>
    </tr>)}</tbody>
  </table></div>
}

function OutboxList({ items }) {
  if (!items.length) return <Empty title="No notifications yet">New incidents add notifications to the outbox.</Empty>
  return <div className="table-wrap"><table className="data-table">
    <thead><tr><th>Notification</th><th>Incident</th><th>Channel</th><th>Status</th><th>Retries</th><th>Next retry</th></tr></thead>
    <tbody>{items.map(item => <tr key={item.id}>
      <td>#{item.id}</td><td>#{item.incidentId}</td><td>{item.channel}</td>
      <td><Badge value={item.status} /></td><td>{item.retryCount}</td><td>{formatTime(item.nextRetryAt)}</td>
    </tr>)}</tbody>
  </table></div>
}

function ErrorList({ items }) {
  if (!items.length) return <Empty title="No ingestion errors">Rejected payloads will be listed here.</Empty>
  return <div className="table-wrap"><table className="data-table">
    <thead><tr><th>Occurred</th><th>Error</th><th>Raw payload</th></tr></thead>
    <tbody>{items.map(item => <tr key={item.id}>
      <td className="whitespace-nowrap text-xs">{formatTime(item.occurredAt)}</td>
      <td>{item.errorMessage}</td><td><JsonBlock value={item.rawPayload} /></td>
    </tr>)}</tbody>
  </table></div>
}

export default function ActivityPanel({ snapshot }) {
  const [tab, setTab] = useState('events')
  return <Panel title="Activity & audit" subtitle="Live telemetry and operational history" icon="activity">
    <div className="tabs" role="tablist" aria-label="Activity views">
      {tabs.map(([key, label]) => <button key={key} role="tab" id={`tab-${key}`}
        aria-selected={tab === key} aria-controls="activity-content"
        className={`tab ${tab === key ? 'tab-active' : ''}`} onClick={() => setTab(key)}>{label}</button>)}
    </div>
    <div id="activity-content" role="tabpanel" aria-labelledby={`tab-${tab}`} className="activity-content">
      {tab === 'events' && <EventList items={snapshot.events} />}
      {tab === 'evaluations' && <EvaluationList items={snapshot.evaluations} />}
      {tab === 'outbox' && <OutboxList items={snapshot.outbox} />}
      {tab === 'ingestionErrors' && <ErrorList items={snapshot.ingestionErrors} />}
    </div>
  </Panel>
}
