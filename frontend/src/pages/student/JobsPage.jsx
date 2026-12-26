import { useState, useEffect } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { jobApi } from '../../services/jobApi';

export default function JobsPage() {
  const [jobs, setJobs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [filters, setFilters] = useState({ location: '', workMode: '' });
  const navigate = useNavigate();

  const load = async (f = {}) => {
    setLoading(true);
    try {
      const params = {};
      if (f.location) params.location = f.location;
      if (f.workMode) params.workMode = f.workMode;
      const data = await jobApi.browseJobs(params);
      setJobs(data || []);
    } catch {
      setError('Failed to load jobs');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, []);

  const handleFilter = (e) => {
    e.preventDefault();
    load(filters);
  };

  return (
    <div style={{ padding: '24px', maxWidth: '900px', margin: '0 auto' }}>
      <h2 style={{ marginBottom: '20px' }}>Browse Jobs</h2>

      {/* Filters */}
      <form onSubmit={handleFilter} style={{ display: 'flex', gap: '12px', marginBottom: '24px', flexWrap: 'wrap' }}>
        <input
          type="text"
          placeholder="Location"
          value={filters.location}
          onChange={(e) => setFilters({ ...filters, location: e.target.value })}
          style={{ padding: '8px 12px', border: '1px solid var(--border)', borderRadius: 'var(--radius)', fontSize: '14px' }}
        />
        <select
          value={filters.workMode}
          onChange={(e) => setFilters({ ...filters, workMode: e.target.value })}
          style={{ padding: '8px 12px', border: '1px solid var(--border)', borderRadius: 'var(--radius)', fontSize: '14px' }}
        >
          <option value="">All work modes</option>
          <option value="ON_SITE">On-site</option>
          <option value="REMOTE">Remote</option>
          <option value="HYBRID">Hybrid</option>
        </select>
        <button type="submit" className="btn btn-primary" style={{ padding: '8px 16px' }}>Filter</button>
        <button type="button" className="btn btn-secondary" style={{ padding: '8px 16px' }}
          onClick={() => { setFilters({ location: '', workMode: '' }); load({}); }}>Clear</button>
      </form>

      {/* Warning banner */}
      <div style={{ background: '#fffbeb', border: '1px solid #fde68a', borderRadius: 'var(--radius)', padding: '10px 14px', marginBottom: '20px', fontSize: '13px' }}>
        ⚠️ Never pay money to apply for a job. Report suspicious jobs using the Report button.
      </div>

      {error && <div className="auth-error">{error}</div>}

      {loading ? (
        <p style={{ color: 'var(--text-muted)' }}>Loading jobs…</p>
      ) : jobs.length === 0 ? (
        <p style={{ color: 'var(--text-muted)' }}>No jobs found.</p>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
          {jobs.map((job) => (
            <JobCard key={job.id} job={job} onView={() => navigate(`/student/jobs/${job.id}`)} />
          ))}
        </div>
      )}
    </div>
  );
}

function JobCard({ job, onView }) {
  return (
    <div style={{ background: 'var(--card-bg)', border: '1px solid var(--border)', borderRadius: 'var(--radius)', padding: '20px' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: '8px' }}>
        <div>
          <h3 style={{ fontSize: '17px', marginBottom: '4px' }}>{job.title}</h3>
          <p style={{ color: 'var(--text-muted)', fontSize: '14px' }}>
            {job.companyName}
            {job.companyVerified && <span style={{ marginLeft: '8px', background: '#dcfce7', color: '#16a34a', borderRadius: '4px', padding: '1px 6px', fontSize: '12px' }}>✓ Verified</span>}
          </p>
        </div>
        <div style={{ display: 'flex', gap: '8px' }}>
          <button className="btn btn-primary" style={{ padding: '7px 16px', fontSize: '14px' }} onClick={onView}>View & Apply</button>
        </div>
      </div>
      <div style={{ marginTop: '12px', display: 'flex', gap: '16px', flexWrap: 'wrap', fontSize: '13px', color: 'var(--text-muted)' }}>
        {job.location && <span>📍 {job.location}</span>}
        {job.workMode && <span>💼 {job.workMode.replace('_', ' ')}</span>}
        {(job.salaryMin || job.salaryMax) && (
          <span>₹ {job.salaryMin ? job.salaryMin + ' – ' : ''}{job.salaryMax ? job.salaryMax + ' LPA' : ''}</span>
        )}
        <span>⏰ Deadline: {new Date(job.deadline).toLocaleDateString()}</span>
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
}
