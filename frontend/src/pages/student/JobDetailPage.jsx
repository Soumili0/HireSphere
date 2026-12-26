import { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { jobApi, applicationApi } from '../../services/jobApi';

export default function JobDetailPage() {
  const { jobId } = useParams();
  const navigate = useNavigate();
  const [job, setJob] = useState(null);
  const [loading, setLoading] = useState(true);
  const [applying, setApplying] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [showReport, setShowReport] = useState(false);
  const [reportReason, setReportReason] = useState('');

  useEffect(() => {
    jobApi.getJob(jobId)
      .then(setJob)
      .catch(() => setError('Job not found or no longer available'))
      .finally(() => setLoading(false));
  }, [jobId]);

  const handleApply = async () => {
    setApplying(true);
    setError('');
    setMessage('');
    try {
      await applicationApi.apply(jobId);
      setMessage('Application submitted successfully!');
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to apply');
    } finally {
      setApplying(false);
    }
  };

  const handleReport = async () => {
    if (!reportReason) return;
    try {
      await jobApi.reportJob(jobId, { reason: reportReason });
      setShowReport(false);
      setMessage('Report submitted. Thank you.');
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to submit report');
    }
  };

  if (loading) return <div style={{ padding: '24px' }}>Loading…</div>;
  if (error && !job) return <div style={{ padding: '24px' }} className="auth-error">{error}</div>;

  return (
    <div style={{ padding: '24px', maxWidth: '800px', margin: '0 auto' }}>
      <button className="btn btn-secondary" style={{ marginBottom: '20px', padding: '7px 14px', fontSize: '14px' }}
        onClick={() => navigate(-1)}>← Back</button>

      {/* Warning */}
      <div style={{ background: '#fffbeb', border: '1px solid #fde68a', borderRadius: 'var(--radius)', padding: '10px 14px', marginBottom: '20px', fontSize: '13px' }}>
        ⚠️ Never pay money to apply for a job. <button onClick={() => setShowReport(true)}
          style={{ background: 'none', border: 'none', color: 'var(--primary)', cursor: 'pointer', textDecoration: 'underline', fontSize: '13px' }}>Report suspicious job</button>
      </div>

      {message && <div style={{ background: '#f0fdf4', border: '1px solid #bbf7d0', borderRadius: 'var(--radius)', padding: '12px', marginBottom: '16px', color: 'var(--success)' }}>{message}</div>}
      {error && <div className="auth-error">{error}</div>}

      {job && (
        <div style={{ background: 'var(--card-bg)', border: '1px solid var(--border)', borderRadius: 'var(--radius)', padding: '28px' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: '12px' }}>
            <div>
              <h1 style={{ fontSize: '24px', marginBottom: '6px' }}>{job.title}</h1>
              <p style={{ fontSize: '16px', color: 'var(--text-muted)' }}>
                {job.companyName}
                {job.companyVerified && <span style={{ marginLeft: '10px', background: '#dcfce7', color: '#16a34a', borderRadius: '4px', padding: '2px 8px', fontSize: '13px' }}>✓ Verified</span>}
              </p>
            </div>
            <button className="btn btn-primary" onClick={handleApply} disabled={applying || !!message}>
              {applying ? 'Submitting…' : 'Apply Now'}
            </button>
          </div>

          <div style={{ marginTop: '20px', display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(180px, 1fr))', gap: '12px' }}>
            {job.location && <InfoCard label="Location" value={job.location} />}
            {job.workMode && <InfoCard label="Work Mode" value={job.workMode.replace('_', ' ')} />}
            {job.salaryMin && <InfoCard label="Salary" value={`₹${job.salaryMin}–${job.salaryMax || '?'} LPA`} />}
            <InfoCard label="Deadline" value={new Date(job.deadline).toLocaleDateString()} />
            {job.minCgpa && <InfoCard label="Min CGPA" value={job.minCgpa} />}
            {job.minGraduationYear && <InfoCard label="Grad Year ≥" value={job.minGraduationYear} />}
            {job.requiredDegree && <InfoCard label="Degree" value={job.requiredDegree} />}
          </div>

          <div style={{ marginTop: '24px' }}>
            <h3 style={{ marginBottom: '8px' }}>Job Description</h3>
            <p style={{ lineHeight: '1.7', color: 'var(--text-muted)', whiteSpace: 'pre-wrap' }}>{job.description}</p>
          </div>

          {job.requiredSkills?.length > 0 && (
            <div style={{ marginTop: '20px' }}>
              <h3 style={{ marginBottom: '10px' }}>Required Skills</h3>
              <SkillTags skills={job.requiredSkills} color="#eff6ff" textColor="var(--primary)" />
            </div>
          )}

          {job.preferredSkills?.length > 0 && (
            <div style={{ marginTop: '16px' }}>
              <h3 style={{ marginBottom: '10px' }}>Preferred Skills</h3>
              <SkillTags skills={job.preferredSkills} color="#f0fdf4" textColor="var(--success)" />
            </div>
          )}
        </div>
      )}

      {/* Report Modal */}
      {showReport && (
        <div style={{ position: 'fixed', inset: 0, background: 'rgba(0,0,0,0.4)', display: 'flex', alignItems: 'center', justifyContent: 'center', zIndex: 999 }}>
          <div style={{ background: 'var(--card-bg)', borderRadius: '12px', padding: '28px', width: '400px', maxWidth: '90vw' }}>
            <h3 style={{ marginBottom: '16px' }}>Report this Job</h3>
            <select value={reportReason} onChange={(e) => setReportReason(e.target.value)}
              style={{ width: '100%', padding: '10px', border: '1px solid var(--border)', borderRadius: 'var(--radius)', marginBottom: '16px', fontSize: '14px' }}>
              <option value="">Select a reason…</option>
              <option value="Asks for payment">Asks for payment</option>
              <option value="Fake company">Fake company</option>
              <option value="Misleading details">Misleading details</option>
              <option value="Unofficial contact only">Unofficial contact only</option>
              <option value="Other">Other</option>
            </select>
            <div style={{ display: 'flex', gap: '10px' }}>
              <button className="btn btn-primary" onClick={handleReport} disabled={!reportReason}>Submit Report</button>
              <button className="btn btn-secondary" onClick={() => setShowReport(false)}>Cancel</button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

function InfoCard({ label, value }) {
  return (
    <div style={{ background: 'var(--bg)', border: '1px solid var(--border)', borderRadius: 'var(--radius)', padding: '12px' }}>
      <p style={{ fontSize: '12px', color: 'var(--text-muted)', marginBottom: '4px' }}>{label}</p>
      <p style={{ fontSize: '14px', fontWeight: 600 }}>{value}</p>
    </div>
  );
}

function SkillTags({ skills, color, textColor }) {
  return (
    <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap' }}>
      {skills.map((s) => (
        <span key={s} style={{ background: color, color: textColor, borderRadius: '4px', padding: '3px 10px', fontSize: '13px' }}>{s}</span>
      ))}
    </div>
  );
}
