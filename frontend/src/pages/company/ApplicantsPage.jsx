import { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { applicationApi } from '../../services/jobApi';

const NEXT_STATUS = {
  APPLIED:     ['ASSESSMENT', 'SHORTLISTED', 'REJECTED'],
  ASSESSMENT:  ['SHORTLISTED', 'REJECTED'],
  SHORTLISTED: ['INTERVIEW', 'REJECTED'],
  INTERVIEW:   ['SELECTED', 'REJECTED'],
};

const STATUS_BADGE = {
  APPLIED:     { bg: '#eff6ff', color: '#2563eb' },
  ASSESSMENT:  { bg: '#fef9c3', color: '#a16207' },
  SHORTLISTED: { bg: '#f0fdf4', color: '#16a34a' },
  INTERVIEW:   { bg: '#fdf4ff', color: '#7c3aed' },
  SELECTED:    { bg: '#dcfce7', color: '#15803d' },
  REJECTED:    { bg: '#fee2e2', color: '#dc2626' },
  WITHDRAWN:   { bg: '#f1f5f9', color: '#64748b' },
};

export default function ApplicantsPage() {
  const { jobId } = useParams();
  const navigate = useNavigate();
  const [applicants, setApplicants] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [updateModal, setUpdateModal] = useState(null); // { appId, currentStatus }
  const [newStatus, setNewStatus] = useState('');
  const [offeredRole, setOfferedRole] = useState('');
  const [offeredPackage, setOfferedPackage] = useState('');
  const [updating, setUpdating] = useState(false);

  const load = async () => {
    setLoading(true);
    try {
      const data = await applicationApi.getApplicants(jobId);
      setApplicants(data || []);
    } catch {
      setError('Failed to load applicants');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, [jobId]);

  const openModal = (app) => {
    setUpdateModal(app);
    setNewStatus('');
    setOfferedRole('');
    setOfferedPackage('');
  };

  const handleUpdate = async () => {
    if (!newStatus) return;
    setUpdating(true);
    try {
      await applicationApi.updateStatus(updateModal.applicationId, {
        status: newStatus,
        offeredRole: newStatus === 'SELECTED' ? offeredRole : undefined,
        offeredPackage: newStatus === 'SELECTED' ? Number(offeredPackage) : undefined,
      });
      setUpdateModal(null);
      load();
    } catch (err) {
      setError(err.response?.data?.message || 'Update failed');
    } finally {
      setUpdating(false);
    }
  };

  return (
    <div style={{ padding: '24px', maxWidth: '960px', margin: '0 auto' }}>
      <button className="btn btn-secondary" style={{ marginBottom: '20px', padding: '7px 14px', fontSize: '14px' }}
        onClick={() => navigate(-1)}>← Back</button>
      <h2 style={{ marginBottom: '24px' }}>Applicants</h2>
      {error && <div className="auth-error">{error}</div>}
      {loading ? (
        <p style={{ color: 'var(--text-muted)' }}>Loading…</p>
      ) : applicants.length === 0 ? (
        <p style={{ color: 'var(--text-muted)' }}>No applications yet.</p>
      ) : (
        <div style={{ overflowX: 'auto' }}>
          <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: '14px' }}>
            <thead>
              <tr style={{ background: 'var(--bg)', textAlign: 'left' }}>
                {['Name', 'Email', 'CGPA', 'Grad Year', 'Status', 'Applied', 'Action'].map((h) => (
                  <th key={h} style={{ padding: '10px 14px', borderBottom: '1px solid var(--border)', fontWeight: 600 }}>{h}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {applicants.map((app) => {
                const badge = STATUS_BADGE[app.status] || { bg: '#f1f5f9', color: '#64748b' };
                const canUpdate = NEXT_STATUS[app.status]?.length > 0;
                return (
                  <tr key={app.applicationId} style={{ borderBottom: '1px solid var(--border)' }}>
                    <td style={{ padding: '10px 14px' }}>{app.studentName}</td>
                    <td style={{ padding: '10px 14px', color: 'var(--text-muted)' }}>{app.studentEmail}</td>
                    <td style={{ padding: '10px 14px' }}>{app.cgpa ?? '—'}</td>
                    <td style={{ padding: '10px 14px' }}>{app.graduationYear ?? '—'}</td>
                    <td style={{ padding: '10px 14px' }}>
                      <span style={{ background: badge.bg, color: badge.color, borderRadius: '4px', padding: '2px 8px', fontWeight: 600 }}>{app.status}</span>
                    </td>
                    <td style={{ padding: '10px 14px', color: 'var(--text-muted)' }}>{new Date(app.appliedAt).toLocaleDateString()}</td>
                    <td style={{ padding: '10px 14px' }}>
                      {canUpdate && (
                        <button className="btn btn-secondary" style={{ padding: '4px 10px', fontSize: '13px' }}
                          onClick={() => openModal(app)}>Update</button>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}

      {/* Update Status Modal */}
      {updateModal && (
        <div style={{ position: 'fixed', inset: 0, background: 'rgba(0,0,0,0.4)', display: 'flex', alignItems: 'center', justifyContent: 'center', zIndex: 999 }}>
          <div style={{ background: 'var(--card-bg)', borderRadius: '12px', padding: '28px', width: '400px', maxWidth: '90vw' }}>
            <h3 style={{ marginBottom: '16px' }}>Update Status — {updateModal.studentName}</h3>
            <div className="form-group">
              <label>New Status</label>
              <select value={newStatus} onChange={(e) => setNewStatus(e.target.value)}
                style={{ width: '100%', padding: '10px 12px', border: '1px solid var(--border)', borderRadius: 'var(--radius)', fontSize: '14px' }}>
                <option value="">Select…</option>
                {(NEXT_STATUS[updateModal.status] || []).map((s) => (
                  <option key={s} value={s}>{s}</option>
                ))}
              </select>
            </div>
            {newStatus === 'SELECTED' && (
              <>
                <div className="form-group">
                  <label>Offered Role *</label>
                  <input type="text" value={offeredRole} onChange={(e) => setOfferedRole(e.target.value)} placeholder="e.g. Software Engineer" />
                </div>
                <div className="form-group">
                  <label>Package (CTC in LPA) *</label>
                  <input type="number" value={offeredPackage} onChange={(e) => setOfferedPackage(e.target.value)} placeholder="e.g. 8.5" />
                </div>
              </>
            )}
            <div style={{ display: 'flex', gap: '10px', marginTop: '8px' }}>
              <button className="btn btn-primary" onClick={handleUpdate} disabled={updating || !newStatus ||
                (newStatus === 'SELECTED' && (!offeredRole || !offeredPackage))}>
                {updating ? 'Updating…' : 'Confirm'}
              </button>
              <button className="btn btn-secondary" onClick={() => setUpdateModal(null)}>Cancel</button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
