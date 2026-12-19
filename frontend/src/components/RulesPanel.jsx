import React, { useState } from 'react'
import { Empty, Icon, Panel } from './UI'

const initialForm = {
  name: '', ruleType: 'THRESHOLD', metricKey: 'temperature', operator: '>',
  thresholdValue: '80', targetEventType: '', offlineTimeoutSeconds: '30'
}

function ruleDescription(rule) {
  if (rule.ruleType === 'THRESHOLD') return `${rule.metricKey} ${rule.operator} ${rule.thresholdValue}`
  if (rule.ruleType === 'EVENT_TYPE') return `Event type: ${rule.targetEventType}`
  return `Offline after ${rule.offlineTimeoutSeconds}s`
}

export default function RulesPanel({ rules, onCreate, onToggle, busy }) {
  const [form, setForm] = useState(initialForm)
  const [showForm, setShowForm] = useState(false)
  const change = event => setForm(current => ({ ...current, [event.target.name]: event.target.value }))

  async function submit(event) {
    event.preventDefault()
    const rule = { name: form.name.trim(), ruleType: form.ruleType }
    if (form.ruleType === 'THRESHOLD') {
      rule.metricKey = form.metricKey.trim()
      rule.operator = form.operator
      rule.thresholdValue = Number(form.thresholdValue)
    } else if (form.ruleType === 'EVENT_TYPE') {
      rule.targetEventType = form.targetEventType.trim()
    } else {
      rule.offlineTimeoutSeconds = Number(form.offlineTimeoutSeconds)
    }
    if (await onCreate(rule)) { setForm(initialForm); setShowForm(false) }
  }

  return <Panel title="Rules" subtitle="Configure the conditions that create incidents" icon="rules"
    action={<button className="button-primary" onClick={() => setShowForm(!showForm)}>
      <Icon name={showForm ? 'close' : 'plus'} size={16} /> {showForm ? 'Close form' : 'Create rule'}
    </button>}>
    {showForm && <form className="rule-form" onSubmit={submit}>
      <h3 className="mb-3 text-sm font-semibold text-slate-800">New rule</h3>
      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <label className="field-label">Rule name<input className="field" name="name" value={form.name} onChange={change} required maxLength={255} placeholder="e.g. High pressure" /></label>
        <label className="field-label">Rule type<select className="field" name="ruleType" value={form.ruleType} onChange={change}>
          <option value="THRESHOLD">Threshold</option><option value="EVENT_TYPE">Event type</option><option value="OFFLINE">Offline timeout</option>
        </select></label>
        {form.ruleType === 'THRESHOLD' && <>
          <label className="field-label">Metric key<input className="field" name="metricKey" value={form.metricKey} onChange={change} required /></label>
          <div className="grid grid-cols-2 gap-2">
            <label className="field-label">Operator<select className="field" name="operator" value={form.operator} onChange={change}>
              {['>', '>=', '<', '<=', '==', '!='].map(op => <option key={op}>{op}</option>)}
            </select></label>
            <label className="field-label">Threshold<input className="field" type="number" step="any" name="thresholdValue" value={form.thresholdValue} onChange={change} required /></label>
          </div>
        </>}
        {form.ruleType === 'EVENT_TYPE' && <label className="field-label">Target event type<input className="field" name="targetEventType" value={form.targetEventType} onChange={change} required placeholder="e.g. ERROR" /></label>}
        {form.ruleType === 'OFFLINE' && <label className="field-label">Timeout (seconds)<input className="field" type="number" min="1" step="1" name="offlineTimeoutSeconds" value={form.offlineTimeoutSeconds} onChange={change} required /></label>}
      </div>
      <button className="button-primary mt-4" disabled={busy} type="submit">Save rule</button>
    </form>}
    {rules.length === 0 ? <Empty title="No rules configured" /> : <div className="rule-grid">
      {rules.map(rule => <article key={rule.id} className="rule-item">
        <div className="min-w-0"><p className="font-semibold text-slate-800">{rule.name}</p>
          <p className="mt-1 text-xs text-slate-500">{rule.ruleType} · {ruleDescription(rule)}</p></div>
        <button type="button" role="switch" aria-checked={rule.enabled} aria-label={`Enable ${rule.name}`}
          className={`switch ${rule.enabled ? 'switch-on' : ''}`} disabled={busy} onClick={() => onToggle(rule.id)}>
          <span />
        </button>
      </article>)}
    </div>}
  </Panel>
}
