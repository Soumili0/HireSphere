import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { jobApi } from '../../services/jobApi';

const STATUS_BADGE = {
  OPEN:           { bg: '#dcfce7', color: '#16a34a' },
  PENDING_REVIEW: { bg: '#fef9c3', color: '#a16207' },
  DRAFT:          { bg: '#f1f5f9', color: '#64748b' },
  CLOSED:         { bg: '#f1f5f9', color: '#64748b' },
  HIDDEN:         { bg: '#fee2e2', color: '#dc2626' },
  REMOVED:        { bg: '#fee2e2', color: '#dc2626' },
};

export default function ManageJobsPage() {
  const [jobs, setJobs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const navigate = useNavigate();

  const load = async () => {
    setLoading(true);
    try {
      const data = await jobApi.getMyJobs();
      setJobs(data || []);
    } catch {
      setError('Failed to load jobs');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, []);

  const handleClose = async (id) => {
    if (!window.confirm('Close this job? This cannot be undone.')) return;
    try {
      await jobApi.closeJob(id);
      load();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to close job');
    }
  };

  return (
    <div style={{ padding: '24px', maxWidth: '900px', margin: '0 auto' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '24px', flexWrap: 'wrap', gap: '12px' }}>
        <h2>Manage Jobs</h2>
        <button className="btn btn-primary" onClick={() => navigate('/company/jobs/create')}>+ Post New Job</button>
      </div>
      {error && <div className="auth-error">{error}</div>}
      {loading ? (
        <p style={{ color: 'var(--text-muted)' }}>Loading…</p>
      ) : jobs.length === 0 ? (
        <p style={{ color: 'var(--text-muted)' }}>No jobs posted yet.</p>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '14px' }}>
          {jobs.map((job) => {
            const badge = STATUS_BADGE[job.status] || { bg: '#f1f5f9', color: '#64748b' };
            return (
              <div key={job.id} style={{ background: 'var(--card-bg)', border: '1px solid var(--border)', borderRadius: 'var(--radius)', padding: '20px' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: '10px' }}>
                  <div>
                    <h3 style={{ fontSize: '16px', marginBottom: '4px' }}>{job.title}</h3>
                    <p style={{ fontSize: '13px', color: 'var(--text-muted)' }}>
                      Deadline: {new Date(job.deadline).toLocaleDateString()}
                    </p>
                  </div>
                  <div style={{ display: 'flex', gap: '8px', alignItems: 'center' }}>
                    <span style={{ background: badge.bg, color: badge.color, borderRadius: '4px', padding: '3px 10px', fontSize: '13px', fontWeight: 600 }}>
                      {job.status.replace('_', ' ')}
                    </span>
                    <button className="btn btn-secondary" style={{ padding: '5px 12px', fontSize: '13px' }}
                      onClick={() => navigate(`/company/applicants/${job.id}`)}>Applicants</button>
                    {(job.status === 'OPEN' || job.status === 'PENDING_REVIEW') && (
                      <button className="btn btn-secondary" style={{ padding: '5px 12px', fontSize: '13px', color: 'var(--danger)' }}
                        onClick={() => handleClose(job.id)}>Close</button>
                    )}
                  </div>
                </div>
                {job.requiredSkills?.length > 0 && (
                  <div style={{ marginTop: '10px', display: 'flex', gap: '6px', flexWrap: 'wrap' }}>
                    {job.requiredSkills.map((s) => (
                      <span key={s} style={{ background: '#eff6ff', color: 'var(--primary)', borderRadius: '4px', padding: '2px 8px', fontSize: '12px' }}>{s}</span>
                    ))}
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
