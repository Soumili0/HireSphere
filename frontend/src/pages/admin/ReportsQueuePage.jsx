import { useState, useEffect } from 'react';
import Navbar from '../../components/layout/Navbar';
import { adminApi } from '../../services/jobApi';

export default function ReportsQueuePage() {
  const [reports, setReports] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = async () => {
    setLoading(true);
    try { const data = await adminApi.getOpenReports(); setReports(data || []); }
    catch { setError('Failed to load reports'); }
    finally { setLoading(false); }
  };

  useEffect(() => { load(); }, []);

  const uphold = async (id) => {
    try { await adminApi.upholdReport(id); load(); }
    catch (err) { setError(err.response?.data?.message || 'Failed'); }
  };

  const dismiss = async (id) => {
    try { await adminApi.dismissReport(id); load(); }
    catch (err) { setError(err.response?.data?.message || 'Failed'); }
  };

  return (
    <div>
      <Navbar />
      <div style={{ padding: '24px', maxWidth: '900px', margin: '0 auto' }}>
        <h2 style={{ marginBottom: '20px' }}>Reports Queue</h2>
        {error && <div className="auth-error">{error}</div>}
        {loading ? <p style={{ color: 'var(--text-muted)' }}>Loading…</p> :
          reports.length === 0 ? <p style={{ color: 'var(--text-muted)' }}>No open reports. ✅</p> :
          reports.map((r) => (
            <div key={r.reportId} style={{ background: 'var(--card-bg)', border: '1px solid var(--border)', borderRadius: 'var(--radius)', padding: '20px', marginBottom: '14px' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: '10px' }}>
                <div>
                  <h3 style={{ fontSize: '15px', marginBottom: '4px' }}>Job: {r.jobTitle}</h3>
                  <p style={{ fontSize: '13px', color: 'var(--text-muted)' }}>Reported by: {r.studentName} • Reason: {r.reason}</p>
                  {r.comment && <p style={{ fontSize: '13px', marginTop: '4px' }}>"{r.comment}"</p>}
                </div>
                <div style={{ display: 'flex', gap: '8px' }}>
                  <button className="btn btn-primary" style={{ padding: '6px 14px', fontSize: '13px', background: 'var(--danger)' }} onClick={() => uphold(r.reportId)}>Uphold (Remove Job)</button>
                  <button className="btn btn-secondary" style={{ padding: '6px 14px', fontSize: '13px' }} onClick={() => dismiss(r.reportId)}>Dismiss</button>
                </div>
              </div>
            </div>
          ))
        }
      </div>
    </div>
  );
}
