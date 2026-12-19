import React from 'react'
import { Badge, Empty, Panel, formatTime } from './UI'

export default function FleetPanel({ devices }) {
  return <Panel title="Fleet devices" subtitle="Registered devices and their current status" icon="devices"
    action={<span className="count-pill">{devices.length} devices</span>}>
    {devices.length === 0 ? <Empty title="No devices registered">Devices appear when events are ingested.</Empty> :
      <div className="table-wrap"><table className="data-table">
        <thead><tr><th>Device</th><th>Location</th><th>Status</th><th>Last seen</th></tr></thead>
        <tbody>{devices.map(device => <tr key={device.deviceId}>
          <td><div className="font-semibold text-slate-800">{device.name || device.deviceId}</div>
            <div className="mt-0.5 font-mono text-xs text-slate-500">{device.deviceId}</div></td>
          <td>{device.location || '—'}</td><td><Badge value={device.status} /></td>
          <td className="whitespace-nowrap text-xs">{formatTime(device.lastSeenAt)}</td>
        </tr>)}</tbody>
      </table></div>}
  </Panel>
}
