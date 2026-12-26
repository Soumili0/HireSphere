import { useState, useEffect } from 'react';
import { adminApi } from '../../services/jobApi';

export default function CompanyVerificationPage() {
  const [companies, setCompanies] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [modal, setModal] = useState(null); // { type: 'reject'|'suspend', company }
  const [reason, setReason] = useState('');
  const [acting, setActing] = useState(false);

  const load = async () => {
    setLoading(true);
    try {
      const data = await adminApi.getPendingCompanies();
      setCompanies(data || []);
    } catch {
      setError('Failed to load pending companies');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, []);

  const handleApprove = async (id) => {
    try {
      await adminApi.approveCompany(id);
      load();
    } catch (err) {
      setError(err.response?.data?.message || 'Approve failed');
    }
  };

  const handleDecision = async () => {
    setActing(true);
    try {
      if (modal.type === 'reject') await adminApi.rejectCompany(modal.company.companyId, reason);
      else await adminApi.suspendCompany(modal.company.companyId, reason);
      setModal(null);
      setReason('');
      load();
    } catch (err) {
      setError(err.response?.data?.message || 'Action failed');
    } finally {
      setActing(false);
    }
  };

  return (
    <div style={{ padding: '24px', maxWidth: '960px', margin: '0 auto' }}>
      <h2 style={{ marginBottom: '24px' }}>Company Verification Queue</h2>
      {error && <div className="auth-error">{error}</div>}
      {loading ? (
        <p style={{ color: 'var(--text-muted)' }}>Loading…</p>
      ) : companies.length === 0 ? (
        <div style={{ background: 'var(--card-bg)', border: '1px solid var(--border)', borderRadius: 'var(--radius)', padding: '32px', textAlign: 'center', color: 'var(--text-muted)' }}>
          No pending companies. ✅
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
          {companies.map((c) => (
            <div key={c.companyId} style={{ background: 'var(--card-bg)', border: '1px solid var(--border)', borderRadius: 'var(--radius)', padding: '20px' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: '10px', marginBottom: '14px' }}>
                <div>
                  <h3 style={{ fontSize: '16px', marginBottom: '4px' }}>{c.companyName}</h3>
                  <p style={{ fontSize: '13px', color: 'var(--text-muted)' }}>{c.email}</p>
                </div>
                <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap' }}>
                  {c.duplicateRegistrationNo && (
                    <span style={{ background: '#fee2e2', color: '#dc2626', borderRadius: '4px', padding: '3px 8px', fontSize: '12px', fontWeight: 600 }}>⚠ Duplicate Reg. No.</span>
                  )}
                  {c.freeMailDomain && (
                    <span style={{ background: '#fef9c3', color: '#a16207', borderRadius: '4px', padding: '3px 8px', fontSize: '12px', fontWeight: 600 }}>⚠ Free-mail domain</span>
                  )}
                </div>
              </div>

              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(200px, 1fr))', gap: '10px', fontSize: '13px', marginBottom: '16px' }}>
                <Info label="Registration No." value={c.registrationNo} />
                <Info label="Website" value={c.website} />
                <Info label="Official Email" value={c.officialEmail} />
                <Info label="Industry" value={c.industry} />
                <Info label="Contact Person" value={c.contactPerson} />
              </div>

              <div style={{ display: 'flex', gap: '10px' }}>
                <button className="btn btn-primary" style={{ padding: '7px 16px', fontSize: '13px' }} onClick={() => handleApprove(c.companyId)}>✓ Approve</button>
                <button className="btn btn-secondary" style={{ padding: '7px 16px', fontSize: '13px', color: 'var(--danger)' }}
                  onClick={() => { setModal({ type: 'reject', company: c }); setReason(''); }}>✗ Reject</button>
              </div>
            </div>
          ))}
        </div>
      )}

      {modal && (
        <div style={{ position: 'fixed', inset: 0, background: 'rgba(0,0,0,0.4)', display: 'flex', alignItems: 'center', justifyContent: 'center', zIndex: 999 }}>
          <div style={{ background: 'var(--card-bg)', borderRadius: '12px', padding: '28px', width: '400px', maxWidth: '90vw' }}>
            <h3 style={{ marginBottom: '16px' }}>{modal.type === 'reject' ? 'Reject' : 'Suspend'} Company</h3>
            <p style={{ fontSize: '14px', color: 'var(--text-muted)', marginBottom: '12px' }}>Company: <strong>{modal.company.companyName}</strong></p>
            <div className="form-group">
              <label>Reason *</label>
              <textarea value={reason} onChange={(e) => setReason(e.target.value)} rows={3}
                style={{ width: '100%', padding: '10px 12px', border: '1px solid var(--border)', borderRadius: 'var(--radius)', fontSize: '14px', fontFamily: 'inherit', resize: 'vertical' }}
                placeholder="Provide a reason…" />
            </div>
            <div style={{ display: 'flex', gap: '10px' }}>
              <button className="btn btn-primary" onClick={handleDecision} disabled={acting || !reason.trim()}
                style={{ background: 'var(--danger)' }}>
                {acting ? 'Processing…' : modal.type === 'reject' ? 'Reject' : 'Suspend'}
              </button>
              <button className="btn btn-secondary" onClick={() => setModal(null)}>Cancel</button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

function Info({ label, value }) {
  return (
    <div>
      <p style={{ fontSize: '11px', color: 'var(--text-muted)', marginBottom: '2px' }}>{label}</p>
      <p style={{ fontSize: '13px', fontWeight: 600 }}>{value || '—'}</p>
    </div>
  );
}
