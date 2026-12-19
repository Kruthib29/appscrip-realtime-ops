import { useEffect, useRef, useState } from 'react'
import { api, API_BASE } from './api'

const emptySnapshot = {
  devices: [], events: [], incidents: [], rules: [], evaluations: [],
  outbox: [], ingestionErrors: [],
  summary: { totalDevices: 0, onlineDevices: 0, offlineDevices: 0, openIncidents: 0, totalEvents: 0 }
}

function upsert(items, item, key = 'id') {
  return [item, ...items.filter(existing => existing[key] !== item[key])]
}

function applyUpdate(snapshot, update) {
  const { type, data } = update
  if (!data) return snapshot
  switch (type) {
    case 'NEW_EVENT': return { ...snapshot, events: upsert(snapshot.events, data).slice(0, 50) }
    case 'INCIDENT_UPDATED': return { ...snapshot, incidents: upsert(snapshot.incidents, data) }
    case 'DEVICE_STATUS': return { ...snapshot, devices: upsert(snapshot.devices, data, 'deviceId') }
    case 'OUTBOX_UPDATED': return { ...snapshot, outbox: upsert(snapshot.outbox, data) }
    default: return snapshot
  }
}

export function useDashboard() {
  const [snapshot, setSnapshot] = useState(emptySnapshot)
  const [connected, setConnected] = useState(false)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const refreshRef = useRef(() => {})

  useEffect(() => {
    let active = true
    let fetching = false
    let fetchAgain = false
    let buffered = []
    let refreshTimer

    async function refresh() {
      if (!active) return
      if (fetching) { fetchAgain = true; return }
      fetching = true
      try {
        const data = await api('/api/v1/dashboard/snapshot')
        if (!active) return
        // Replay stream messages received while the snapshot was in flight.
        const updates = buffered
        buffered = []
        setSnapshot(updates.reduce(applyUpdate, { ...emptySnapshot, ...data }))
        setError('')
      } catch (err) {
        if (active) setError(err.message)
        buffered = []
      } finally {
        fetching = false
        if (active) {
          setLoading(false)
          if (fetchAgain) { fetchAgain = false; refresh() }
        }
      }
    }

    function scheduleRefresh() {
      clearTimeout(refreshTimer)
      refreshTimer = setTimeout(refresh, 700)
    }

    refreshRef.current = refresh
    refresh()
    const stream = new EventSource(API_BASE + '/api/v1/stream')
    stream.onopen = () => { if (active) { setConnected(true); refresh() } }
    stream.onerror = () => { if (active) setConnected(false) }
    for (const type of ['NEW_EVENT', 'INCIDENT_UPDATED', 'DEVICE_STATUS', 'OUTBOX_UPDATED']) {
      stream.addEventListener(type, event => {
        if (!active) return
        try {
          const update = JSON.parse(event.data)
          if (fetching) buffered.push(update)
          setSnapshot(current => applyUpdate(current, update))
          // Evaluation results and counters are included in the next snapshot.
          scheduleRefresh()
        } catch { scheduleRefresh() }
      })
    }
    const poll = setInterval(refresh, 15000)
    return () => {
      active = false
      stream.close()
      clearInterval(poll)
      clearTimeout(refreshTimer)
      refreshRef.current = () => {}
    }
  }, [])

  return { snapshot, connected, loading, error, refresh: () => refreshRef.current() }
}
