import { useState, useEffect } from 'react';
import { applicationApi } from '../../services/jobApi';

const STATUS_COLORS = {
  APPLIED:     { bg: '#eff6ff', color: '#2563eb' },
  ASSESSMENT:  { bg: '#fef9c3', color: '#a16207' },
  SHORTLISTED: { bg: '#f0fdf4', color: '#16a34a' },
  INTERVIEW:   { bg: '#fdf4ff', color: '#7c3aed' },
  SELECTED:    { bg: '#dcfce7', color: '#15803d' },
  REJECTED:    { bg: '#fee2e2', color: '#dc2626' },
  WITHDRAWN:   { bg: '#f1f5f9', color: '#64748b' },
};

export default function ApplicationTrackerPage() {
  const [apps, setApps] = useState([]);
  const [loading, setLoading] = useState(true);
  const [expanded, setExpanded] = useState(null);
  const [withdrawing, setWithdrawing] = useState(null);
  const [error, setError] = useState('');

  const load = async () => {
    setLoading(true);
    try {
      const data = await applicationApi.getMyApplications();
      setApps(data || []);
    } catch {
      setError('Failed to load applications');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, []);

  const handleWithdraw = async (id) => {
    if (!window.confirm('Are you sure you want to withdraw? This cannot be undone.')) return;
    setWithdrawing(id);
    try {
      await applicationApi.withdraw(id);
      load();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to withdraw');
    } finally {
      setWithdrawing(null);
    }
  };

  return (
    <div style={{ padding: '24px', maxWidth: '860px', margin: '0 auto' }}>
      <h2 style={{ marginBottom: '24px' }}>Application Tracker</h2>
      {error && <div className="auth-error">{error}</div>}
      {loading ? (
        <p style={{ color: 'var(--text-muted)' }}>Loading…</p>
      ) : apps.length === 0 ? (
        <p style={{ color: 'var(--text-muted)' }}>You haven't applied to any jobs yet.</p>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '14px' }}>
          {apps.map((app) => {
            const sc = STATUS_COLORS[app.status] || STATUS_COLORS.APPLIED;
            const isFinal = ['SELECTED', 'REJECTED', 'WITHDRAWN'].includes(app.status);
            return (
              <div key={app.applicationId} style={{ background: 'var(--card-bg)', border: '1px solid var(--border)', borderRadius: 'var(--radius)', padding: '20px' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: '10px' }}>
                  <div>
                    <h3 style={{ fontSize: '16px', marginBottom: '4px' }}>{app.jobTitle}</h3>
                    <p style={{ fontSize: '14px', color: 'var(--text-muted)' }}>{app.companyName}</p>
                    <p style={{ fontSize: '12px', color: 'var(--text-muted)', marginTop: '4px' }}>
                      Applied: {new Date(app.appliedAt).toLocaleDateString()}
                    </p>
                  </div>
                  <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'flex-end', gap: '8px' }}>
                    <span style={{ background: sc.bg, color: sc.color, borderRadius: '4px', padding: '3px 10px', fontSize: '13px', fontWeight: 600 }}>
                      {app.status}
                    </span>
                    <div style={{ display: 'flex', gap: '8px' }}>
                      <button className="btn btn-secondary" style={{ padding: '5px 12px', fontSize: '13px' }}
                        onClick={() => setExpanded(expanded === app.applicationId ? null : app.applicationId)}>
                        {expanded === app.applicationId ? 'Hide history' : 'View history'}
                      </button>
                      {!isFinal && (
                        <button className="btn btn-secondary" style={{ padding: '5px 12px', fontSize: '13px', color: 'var(--danger)' }}
                          onClick={() => handleWithdraw(app.applicationId)} disabled={withdrawing === app.applicationId}>
                          {withdrawing === app.applicationId ? 'Withdrawing…' : 'Withdraw'}
                        </button>
                      )}
                    </div>
                  </div>
                </div>

                {/* Offer details */}
                {app.status === 'SELECTED' && app.offeredRole && (
                  <div style={{ marginTop: '12px', background: '#f0fdf4', borderRadius: 'var(--radius)', padding: '12px' }}>
                    <p style={{ fontSize: '14px', color: '#16a34a', fontWeight: 600 }}>🎉 Offer received!</p>
                    <p style={{ fontSize: '13px', color: 'var(--text-muted)', marginTop: '4px' }}>
                      Role: {app.offeredRole}  •  Package: ₹{app.offeredPackage} LPA
                    </p>
                  </div>
                )}

                {/* Status history */}
                {expanded === app.applicationId && app.history?.length > 0 && (
                  <div style={{ marginTop: '16px', borderTop: '1px solid var(--border)', paddingTop: '14px' }}>
                    <p style={{ fontSize: '13px', fontWeight: 600, marginBottom: '10px' }}>Status History</p>
                    <div style={{ display: 'flex', flexDirection: 'column', gap: '6px' }}>
                      {app.history.map((h, i) => {
                        const hc = STATUS_COLORS[h.status] || STATUS_COLORS.APPLIED;
                        return (
                          <div key={i} style={{ display: 'flex', gap: '10px', alignItems: 'center', fontSize: '13px' }}>
                            <span style={{ background: hc.bg, color: hc.color, borderRadius: '4px', padding: '1px 8px', fontWeight: 600, minWidth: '90px', textAlign: 'center' }}>{h.status}</span>
                            <span style={{ color: 'var(--text-muted)' }}>{new Date(h.changedAt).toLocaleString()}</span>
                          </div>
                        );
                      })}
                    </div>
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
