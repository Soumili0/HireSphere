import { useState, useEffect } from 'react';
import Navbar from '../../components/layout/Navbar';
import { jobApi } from '../../services/jobApi';

export default function JobModerationPage() {
  const [jobs, setJobs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = async () => {
    setLoading(true);
    try {
      const data = await jobApi.getPendingJobs();
      setJobs(data || []);
    } catch { setError('Failed to load'); }
    finally { setLoading(false); }
  };

  useEffect(() => { load(); }, []);

  const approve = async (id) => {
    try { await jobApi.approveJob(id); load(); }
    catch (err) { setError(err.response?.data?.message || 'Failed'); }
  };

  const remove = async (id) => {
    try { await jobApi.removeJob(id); load(); }
    catch (err) { setError(err.response?.data?.message || 'Failed'); }
  };

  return (
    <div>
      <Navbar />
      <div style={{ padding: '24px', maxWidth: '900px', margin: '0 auto' }}>
        <h2 style={{ marginBottom: '20px' }}>Job Moderation — Pending Review</h2>
        {error && <div className="auth-error">{error}</div>}
        {loading ? <p style={{ color: 'var(--text-muted)' }}>Loading…</p> :
          jobs.length === 0 ? <p style={{ color: 'var(--text-muted)' }}>No pending jobs. ✅</p> :
          jobs.map((job) => (
            <div key={job.id} style={{ background: 'var(--card-bg)', border: '1px solid var(--border)', borderRadius: 'var(--radius)', padding: '20px', marginBottom: '14px' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: '10px' }}>
                <div>
                  <h3 style={{ fontSize: '16px', marginBottom: '4px' }}>{job.title}</h3>
                  <p style={{ fontSize: '13px', color: 'var(--text-muted)' }}>{job.companyName} • Deadline: {new Date(job.deadline).toLocaleDateString()}</p>
                </div>
                <div style={{ display: 'flex', gap: '8px' }}>
                  <button className="btn btn-primary" style={{ padding: '6px 14px', fontSize: '13px' }} onClick={() => approve(job.id)}>✓ Approve</button>
                  <button className="btn btn-secondary" style={{ padding: '6px 14px', fontSize: '13px', color: 'var(--danger)' }} onClick={() => remove(job.id)}>✗ Remove</button>
                </div>
              </div>
            </div>
          ))
        }
      </div>
    </div>
  );
}
