import { useState, useEffect, useRef } from 'react';
import { Link } from 'react-router-dom';
import Navbar from '../../components/layout/Navbar';
import { cvApi } from '../../services/cvApi';

const DISCLAIMER =
  'Results are indicative and do not guarantee any ATS result, eligibility or selection. (FR-CV-12)';

export default function CVAnalyzerPage() {
  const [resumes, setResumes] = useState([]);
  const [selectedResumeId, setSelectedResumeId] = useState('');
  const [mode, setMode] = useState('case1'); // 'case1' | 'case2'
  const [pastedJd, setPastedJd] = useState('');
  const [jobId, setJobId] = useState('');
  const [loading, setLoading] = useState(false);
  const [uploading, setUploading] = useState(false);
  const [result, setResult] = useState(null);       // single result (case 1)
  const [results, setResults] = useState([]);       // multiple results (case 2)
  const [error, setError] = useState('');
  const [hasConsent, setHasConsent] = useState(false);
  const [consentAsked, setConsentAsked] = useState(false);
  const [aiStatus, setAiStatus] = useState('');     // 'loading' | 'done' | 'unavailable'
  const [aiText, setAiText] = useState('');
  const fileRef = useRef(null);

  useEffect(() => {
    cvApi.getResumes().then(setResumes).catch(() => {});
    cvApi.checkConsent().then((d) => setHasConsent(d?.hasConsent ?? false)).catch(() => {});
  }, []);

  const handleUpload = async (e) => {
    const file = e.target.files[0];
    if (!file) return;
    setUploading(true);
    setError('');
    try {
      await cvApi.upload(file);
      const updated = await cvApi.getResumes();
      setResumes(updated);
      if (updated.length > 0) setSelectedResumeId(String(updated[updated.length - 1].resumeId));
    } catch (err) {
      setError(err.response?.data?.message || 'Upload failed');
    } finally {
      setUploading(false);
    }
  };

  const grantConsent = async () => {
    await cvApi.grantConsent();
    setHasConsent(true);
    setConsentAsked(false);
  };

  const runAnalysis = async () => {
    if (!selectedResumeId) { setError('Please select a CV'); return; }
    setError('');
    setResult(null);
    setResults([]);
    setAiText('');
    setAiStatus('');
    setLoading(true);

    try {
      if (mode === 'case1') {
        if (!pastedJd && !jobId) { setError('Enter a job description or job ID'); setLoading(false); return; }
        const res = await cvApi.analyzeVsJob({
          resumeId: Number(selectedResumeId),
          jobId: jobId ? Number(jobId) : undefined,
          pastedJd: pastedJd || undefined,
        });
        setResult(res);

        // Trigger async AI suggestions if consent given
        if (hasConsent) {
          setAiStatus('loading');
          try {
            const task = await cvApi.startCvSuggestions(res.matchResultId);
            pollTask(task.taskId);
          } catch { setAiStatus('unavailable'); }
        } else {
          setConsentAsked(true);
        }
      } else {
        const res = await cvApi.analyzeVsAllJobs(Number(selectedResumeId));
        setResults(res);
      }
    } catch (err) {
      setError(err.response?.data?.message || 'Analysis failed');
    } finally {
      setLoading(false);
    }
  };

  const pollTask = async (taskId) => {
    let attempts = 0;
    const timer = setInterval(async () => {
      attempts++;
      try {
        const task = await cvApi.pollTask(taskId);
        if (task.status === 'COMPLETED') {
          clearInterval(timer);
          setAiText(task.result);
          setAiStatus('done');
        } else if (task.status === 'FAILED' || attempts > 20) {
          clearInterval(timer);
          setAiStatus('unavailable');
        }
      } catch { clearInterval(timer); setAiStatus('unavailable'); }
    }, 3000);
  };

  return (
    <div>
      <Navbar />
      <div style={{ padding: '24px', maxWidth: '860px', margin: '0 auto' }}>
        <h2 style={{ marginBottom: '8px' }}>CV Analyzer</h2>
        <p style={{ color: 'var(--text-muted)', marginBottom: '24px', fontSize: '14px' }}>{DISCLAIMER}</p>

        {error && <div className="auth-error">{error}</div>}

        {/* Consent prompt */}
        {consentAsked && !hasConsent && (
          <div style={{ background: '#eff6ff', border: '1px solid #bfdbfe', borderRadius: 'var(--radius)', padding: '16px', marginBottom: '16px' }}>
            <p style={{ fontSize: '14px', marginBottom: '10px' }}>
              To generate AI improvement suggestions, we need your consent to send your CV text to an external AI service. Only the data needed for analysis is sent. (FR-CV-15)
            </p>
            <div style={{ display: 'flex', gap: '10px' }}>
              <button className="btn btn-primary" style={{ padding: '7px 16px', fontSize: '13px' }} onClick={grantConsent}>Grant Consent</button>
              <button className="btn btn-secondary" style={{ padding: '7px 16px', fontSize: '13px' }} onClick={() => setConsentAsked(false)}>Skip (rule-based only)</button>
            </div>
          </div>
        )}

        {/* Upload + select CV */}
        <div style={{ background: 'var(--card-bg)', border: '1px solid var(--border)', borderRadius: 'var(--radius)', padding: '20px', marginBottom: '20px' }}>
          <h3 style={{ marginBottom: '14px', fontSize: '15px' }}>Step 1 — Select your CV</h3>
          <div style={{ display: 'flex', gap: '12px', flexWrap: 'wrap', alignItems: 'center' }}>
            <select value={selectedResumeId} onChange={(e) => setSelectedResumeId(e.target.value)}
              style={{ padding: '8px 12px', border: '1px solid var(--border)', borderRadius: 'var(--radius)', fontSize: '14px', minWidth: '220px' }}>
              <option value="">Choose uploaded CV…</option>
              {resumes.map((r) => (
                <option key={r.resumeId} value={r.resumeId}>{r.originalName || 'CV ' + r.resumeId}</option>
              ))}
            </select>
            <button className="btn btn-secondary" style={{ padding: '8px 14px', fontSize: '13px' }} disabled={uploading}
              onClick={() => fileRef.current.click()}>
              {uploading ? 'Uploading…' : '+ Upload new PDF'}
            </button>
            <input ref={fileRef} type="file" accept=".pdf" style={{ display: 'none' }} onChange={handleUpload} />
          </div>
        </div>

        {/* Mode selector */}
        <div style={{ background: 'var(--card-bg)', border: '1px solid var(--border)', borderRadius: 'var(--radius)', padding: '20px', marginBottom: '20px' }}>
          <h3 style={{ marginBottom: '14px', fontSize: '15px' }}>Step 2 — Choose analysis mode</h3>
          <div className="tab-group" style={{ maxWidth: '400px' }}>
            <button className={`tab ${mode === 'case1' ? 'active' : ''}`} onClick={() => setMode('case1')} type="button">CV + Job Description</button>
            <button className={`tab ${mode === 'case2' ? 'active' : ''}`} onClick={() => setMode('case2')} type="button">CV vs All Jobs</button>
          </div>

          {mode === 'case1' && (
            <div style={{ marginTop: '16px' }}>
              <div className="form-group">
                <label>Job ID (if job is on HireSphere)</label>
                <input type="number" value={jobId} onChange={(e) => setJobId(e.target.value)} placeholder="Leave blank to paste JD" />
              </div>
              <div className="form-group">
                <label>Or paste the Job Description</label>
                <textarea value={pastedJd} onChange={(e) => setPastedJd(e.target.value)} rows={5}
                  style={{ width: '100%', padding: '10px 12px', border: '1px solid var(--border)', borderRadius: 'var(--radius)', fontSize: '14px', fontFamily: 'inherit', resize: 'vertical' }}
                  placeholder="Paste the job description here…" />
              </div>
            </div>
          )}
          {mode === 'case2' && (
            <p style={{ marginTop: '12px', fontSize: '14px', color: 'var(--text-muted)' }}>
              Your CV will be matched against all currently open jobs on HireSphere. Results are ordered by match %.
            </p>
          )}
        </div>

        <button className="btn btn-primary" style={{ marginBottom: '28px' }} onClick={runAnalysis} disabled={loading || !selectedResumeId}>
          {loading ? 'Analysing…' : 'Run Analysis'}
        </button>

        {/* Case 1 result */}
        {result && <AnalysisCard r={result} aiStatus={aiStatus} aiText={aiText} />}

        {/* Case 2 results */}
        {results.length > 0 && (
          <div>
            <h3 style={{ marginBottom: '16px' }}>Results — ordered by match % (FR-CV-10)</h3>
            {results.map((r) => <AnalysisCard key={r.matchResultId} r={r} />)}
          </div>
        )}
      </div>
    </div>
  );
}

function AnalysisCard({ r, aiStatus, aiText }) {
  const matchColor = r.matchPercent >= 70 ? '#16a34a' : r.matchPercent >= 40 ? '#d97706' : '#dc2626';
  return (
    <div style={{ background: 'var(--card-bg)', border: '1px solid var(--border)', borderRadius: 'var(--radius)', padding: '24px', marginBottom: '16px' }}>
      {r.jobTitle && <h3 style={{ fontSize: '17px', marginBottom: '4px' }}>{r.jobTitle}</h3>}
      {r.companyName && <p style={{ fontSize: '13px', color: 'var(--text-muted)', marginBottom: '16px' }}>{r.companyName}</p>}

      {/* Three separate result boxes — BR-06 */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: '14px', marginBottom: '20px' }}>
        <MetricBox label="Job Match %" value={r.matchPercent + '%'} color={matchColor} />
        <MetricBox label="ATS Score" value={r.atsScore + '/100'} color="#2563eb" />
        <MetricBox label="Eligibility" value={r.eligible ? '✓ Meets criteria' : '✗ Check criteria'}
          color={r.eligible ? '#16a34a' : '#dc2626'} />
      </div>

      {r.eligibilityNote && (
        <p style={{ fontSize: '13px', color: 'var(--text-muted)', marginBottom: '14px' }}>
          <strong>Eligibility details:</strong> {r.eligibilityNote}
        </p>
      )}

      <SkillSection label="✓ Matched Required Skills" skills={r.matchedRequiredSkills} bg="#f0fdf4" color="#16a34a" />
      <SkillSection label="✗ Missing Required Skills" skills={r.missingRequiredSkills} bg="#fee2e2" color="#dc2626" />
      <SkillSection label="✓ Matched Preferred Skills" skills={r.matchedPreferredSkills} bg="#eff6ff" color="#2563eb" />

      {/* AI suggestions panel */}
      {aiStatus === 'loading' && (
        <div style={{ marginTop: '16px', padding: '14px', background: '#f8fafc', borderRadius: 'var(--radius)', fontSize: '13px', color: 'var(--text-muted)' }}>
          ⏳ AI suggestions loading asynchronously… (rule-based results shown first per FR-CV-09)
        </div>
      )}
      {aiStatus === 'unavailable' && (
        <div style={{ marginTop: '16px', padding: '14px', background: '#fef9c3', borderRadius: 'var(--radius)', fontSize: '13px' }}>
          ℹ️ AI suggestions temporarily unavailable. Rule-based results above are still valid. (FR-CV-14)
        </div>
      )}
      {aiStatus === 'done' && aiText && (
        <div style={{ marginTop: '16px', padding: '16px', background: '#f8fafc', borderRadius: 'var(--radius)' }}>
          <p style={{ fontSize: '13px', fontWeight: 600, marginBottom: '8px' }}>💡 AI Improvement Suggestions</p>
          <p style={{ fontSize: '13px', lineHeight: '1.7', whiteSpace: 'pre-wrap' }}>{aiText}</p>
          <p style={{ fontSize: '11px', color: 'var(--text-muted)', marginTop: '8px' }}>AI output is a recommendation, not a guarantee. (NFR-PRV-03)</p>
        </div>
      )}

      {r.jobId && <Link to={`/student/jobs/${r.jobId}`} className="btn btn-primary" style={{ marginTop: '14px', padding: '7px 16px', fontSize: '13px' }}>View Job & Apply</Link>}
      <p style={{ fontSize: '11px', color: 'var(--text-muted)', marginTop: '12px' }}>{r.disclaimer}</p>
    </div>
  );
}

function MetricBox({ label, value, color }) {
  return (
    <div style={{ background: 'var(--bg)', border: '1px solid var(--border)', borderRadius: 'var(--radius)', padding: '14px', textAlign: 'center' }}>
      <p style={{ fontSize: '12px', color: 'var(--text-muted)', marginBottom: '6px' }}>{label}</p>
      <p style={{ fontSize: '22px', fontWeight: 700, color }}>{value}</p>
    </div>
  );
}

function SkillSection({ label, skills, bg, color }) {
  if (!skills || skills.length === 0) return null;
  return (
    <div style={{ marginBottom: '12px' }}>
      <p style={{ fontSize: '13px', fontWeight: 600, marginBottom: '6px' }}>{label}</p>
      <div style={{ display: 'flex', gap: '6px', flexWrap: 'wrap' }}>
        {skills.map((s) => (
          <span key={s} style={{ background: bg, color, borderRadius: '4px', padding: '2px 8px', fontSize: '13px' }}>{s}</span>
        ))}
      </div>
    </div>
  );
}
