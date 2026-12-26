import { useState, useEffect } from 'react';
import Navbar from '../../components/layout/Navbar';
import { adminApi } from '../../services/jobApi';

export default function AuditLogPage() {
  const [logs, setLogs] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    adminApi.getAuditLog().then(setLogs).catch(() => {}).finally(() => setLoading(false));
  }, []);

  return (
    <div>
      <Navbar />
      <div style={{ padding: '24px', maxWidth: '960px', margin: '0 auto' }}>
        <h2 style={{ marginBottom: '20px' }}>Audit Log</h2>
        {loading ? <p style={{ color: 'var(--text-muted)' }}>Loading…</p> :
          <div style={{ overflowX: 'auto' }}>
            <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: '13px' }}>
              <thead>
                <tr style={{ background: 'var(--bg)', textAlign: 'left' }}>
                  {['Action', 'Target', 'Target ID', 'Reason', 'Time'].map((h) => (
                    <th key={h} style={{ padding: '10px 14px', borderBottom: '1px solid var(--border)', fontWeight: 600 }}>{h}</th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {logs.map((log) => (
                  <tr key={log.id} style={{ borderBottom: '1px solid var(--border)' }}>
                    <td style={{ padding: '10px 14px', fontWeight: 600, color: 'var(--primary)' }}>{log.action}</td>
                    <td style={{ padding: '10px 14px' }}>{log.targetType}</td>
                    <td style={{ padding: '10px 14px' }}>{log.targetId}</td>
                    <td style={{ padding: '10px 14px', color: 'var(--text-muted)', maxWidth: '240px' }}>{log.reason || '—'}</td>
                    <td style={{ padding: '10px 14px', color: 'var(--text-muted)' }}>{new Date(log.createdAt).toLocaleString()}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        }
      </div>
    </div>
  );
}
