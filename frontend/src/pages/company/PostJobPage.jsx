import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { jobApi } from '../../services/jobApi';

export default function PostJobPage() {
  const navigate = useNavigate();
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [form, setForm] = useState({
    title: '', description: '', requiredSkillsRaw: '', preferredSkillsRaw: '',
    salaryMin: '', salaryMax: '', minCgpa: '', minGraduationYear: '',
    requiredDegree: '', location: '', workMode: '', deadline: '',
  });

  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const payload = {
        title: form.title,
        description: form.description,
        requiredSkills: form.requiredSkillsRaw.split(',').map((s) => s.trim()).filter(Boolean),
        preferredSkills: form.preferredSkillsRaw ? form.preferredSkillsRaw.split(',').map((s) => s.trim()).filter(Boolean) : [],
        salaryMin: form.salaryMin ? Number(form.salaryMin) : null,
        salaryMax: form.salaryMax ? Number(form.salaryMax) : null,
        minCgpa: form.minCgpa ? Number(form.minCgpa) : null,
        minGraduationYear: form.minGraduationYear ? Number(form.minGraduationYear) : null,
        requiredDegree: form.requiredDegree || null,
        location: form.location || null,
        workMode: form.workMode || null,
        deadline: form.deadline,
      };
      await jobApi.createJob(payload);
      navigate('/company/jobs');
    } catch (err) {
      const data = err.response?.data;
      if (data?.data && typeof data.data === 'object') {
        setError(Object.values(data.data).join(' | '));
      } else {
        setError(data?.message || 'Failed to post job');
      }
    } finally {
      setLoading(false);
    }
  };

  const Field = ({ label, name, type = 'text', required, placeholder }) => (
    <div className="form-group">
      <label>{label}{required && ' *'}</label>
      <input type={type} value={form[name]} onChange={set(name)} required={required} placeholder={placeholder || ''} />
    </div>
  );

  return (
    <div style={{ padding: '24px', maxWidth: '700px', margin: '0 auto' }}>
      <button className="btn btn-secondary" style={{ marginBottom: '20px', padding: '7px 14px', fontSize: '14px' }}
        onClick={() => navigate(-1)}>← Back</button>
      <h2 style={{ marginBottom: '24px' }}>Post a New Job</h2>
      {error && <div className="auth-error">{error}</div>}
      <form onSubmit={handleSubmit}>
        <Field label="Job Title" name="title" required />
        <div className="form-group">
          <label>Job Description *</label>
          <textarea value={form.description} onChange={set('description')} required
            rows={5} style={{ width: '100%', padding: '10px 12px', border: '1px solid var(--border)', borderRadius: 'var(--radius)', fontSize: '15px', fontFamily: 'inherit', resize: 'vertical' }} />
        </div>
        <div className="form-group">
          <label>Required Skills * <span style={{ fontSize: '12px', color: 'var(--text-muted)' }}>(comma-separated)</span></label>
          <input type="text" value={form.requiredSkillsRaw} onChange={set('requiredSkillsRaw')} required placeholder="e.g. Java, Spring Boot, MySQL" />
        </div>
        <div className="form-group">
          <label>Preferred Skills <span style={{ fontSize: '12px', color: 'var(--text-muted)' }}>(comma-separated, optional)</span></label>
          <input type="text" value={form.preferredSkillsRaw} onChange={set('preferredSkillsRaw')} placeholder="e.g. Docker, Redis" />
        </div>
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '16px' }}>
          <Field label="Min Salary (LPA)" name="salaryMin" type="number" placeholder="e.g. 5" />
          <Field label="Max Salary (LPA)" name="salaryMax" type="number" placeholder="e.g. 10" />
          <Field label="Min CGPA" name="minCgpa" type="number" placeholder="e.g. 7.0" />
          <Field label="Min Graduation Year" name="minGraduationYear" type="number" placeholder="e.g. 2025" />
        </div>
        <Field label="Required Degree" name="requiredDegree" placeholder="e.g. B.Tech, MCA" />
        <Field label="Location" name="location" placeholder="e.g. Bengaluru / Remote" />
        <div className="form-group">
          <label>Work Mode</label>
          <select value={form.workMode} onChange={set('workMode')}
            style={{ width: '100%', padding: '10px 12px', border: '1px solid var(--border)', borderRadius: 'var(--radius)', fontSize: '15px' }}>
            <option value="">Select…</option>
            <option value="ON_SITE">On-site</option>
            <option value="REMOTE">Remote</option>
            <option value="HYBRID">Hybrid</option>
          </select>
        </div>
        <Field label="Application Deadline *" name="deadline" type="date" required />
        <button type="submit" className="btn btn-primary" style={{ width: '100%', marginTop: '8px' }} disabled={loading}>
          {loading ? 'Posting…' : 'Post Job'}
        </button>
      </form>
    </div>
  );
}
