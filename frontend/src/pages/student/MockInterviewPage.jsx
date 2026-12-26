import { useState } from 'react';
import Navbar from '../../components/layout/Navbar';
import { cvApi } from '../../services/cvApi';
import api from '../../services/api';

const BASE = import.meta.env.VITE_API_BASE || '';

export default function MockInterviewPage() {
  const [role, setRole] = useState('');
  const [type, setType] = useState('HR');
  const [started, setStarted] = useState(false);
  const [question, setQuestion] = useState('');
  const [answer, setAnswer] = useState('');
  const [feedback, setFeedback] = useState('');
  const [loading, setLoading] = useState(false);
  const [feedbackLoading, setFeedbackLoading] = useState(false);
  const [hasConsent, setHasConsent] = useState(false);
  const [consentChecked, setConsentChecked] = useState(false);
  const [error, setError] = useState('');
  const [rounds, setRounds] = useState([]);

  const checkAndStart = async () => {
    if (!role.trim()) { setError('Enter a target role'); return; }
    setError('');
    if (!consentChecked) {
      try {
        const d = await cvApi.checkConsent();
        setHasConsent(d?.hasConsent ?? false);
        setConsentChecked(true);
        if (!d?.hasConsent) return;
      } catch { setError('Failed to check consent'); return; }
    }
    if (!hasConsent) return;
    fetchQuestion();
    setStarted(true);
  };

  const grantConsent = async () => {
    await cvApi.grantConsent();
    setHasConsent(true);
    fetchQuestion();
    setStarted(true);
  };

  const fetchQuestion = async () => {
    setLoading(true); setQuestion(''); setAnswer(''); setFeedback('');
    const token = localStorage.getItem('hiresphere_token');
    try {
      const response = await fetch(`${BASE}/api/ai/interview/question/stream?role=${encodeURIComponent(role)}&type=${type}`, {
        headers: { Authorization: `Bearer ${token}` },
      });
      const reader = response.body.getReader();
      const decoder = new TextDecoder();
      let q = '';
      while (true) {
        const { done, value } = await reader.read();
        if (done) break;
        const lines = decoder.decode(value).split('\n');
        for (const line of lines) {
          if (line.startsWith('data: ') && !line.includes('[DONE]') && !line.includes('[ERROR]')) {
            q += line.slice(6);
          }
        }
      }
      setQuestion(q.trim());
    } catch { setError('Failed to get question. AI may be unavailable.'); }
    finally { setLoading(false); }
  };

  const submitAnswer = async () => {
    if (!answer.trim()) { setError('Type your answer first'); return; }
    setFeedbackLoading(true); setFeedback('');
    const token = localStorage.getItem('hiresphere_token');
    try {
      const response = await fetch(
        `${BASE}/api/ai/interview/feedback/stream?question=${encodeURIComponent(question)}&answer=${encodeURIComponent(answer)}`,
        { headers: { Authorization: `Bearer ${token}` } }
      );
      const reader = response.body.getReader();
      const decoder = new TextDecoder();
      let fb = '';
      while (true) {
        const { done, value } = await reader.read();
        if (done) break;
        const lines = decoder.decode(value).split('\n');
        for (const line of lines) {
          if (line.startsWith('data: ') && !line.includes('[DONE]') && !line.includes('[ERROR]')) {
            fb += line.slice(6);
            setFeedback(fb); // stream in real-time
          }
        }
      }
      setRounds((p) => [...p, { question, answer, feedback: fb }]);
    } catch { setError('Failed to get feedback. (FR-INT-06)'); }
    finally { setFeedbackLoading(false); }
  };

  return (
    <div>
      <Navbar />
      <div style={{ padding: '24px', maxWidth: '760px', margin: '0 auto' }}>
        <h2 style={{ marginBottom: '8px' }}>AI Mock Interview</h2>
        <p style={{ color: 'var(--text-muted)', marginBottom: '24px', fontSize: '14px' }}>
          AI output is a recommendation, not a guarantee. (NFR-PRV-03)
        </p>

        {error && <div className="auth-error">{error}</div>}

        {/* Consent gate */}
        {consentChecked && !hasConsent && (
          <div style={{ background: '#eff6ff', border: '1px solid #bfdbfe', borderRadius: 'var(--radius)', padding: '16px', marginBottom: '16px' }}>
            <p style={{ fontSize: '14px', marginBottom: '10px' }}>
              The mock interview uses an external AI service. Grant consent to send your answers for feedback. (FR-CV-15)
            </p>
            <div style={{ display: 'flex', gap: '10px' }}>
              <button className="btn btn-primary" style={{ padding: '7px 16px', fontSize: '13px' }} onClick={grantConsent}>Grant Consent & Start</button>
            </div>
          </div>
        )}

        {!started && !(consentChecked && !hasConsent) && (
          <div style={{ background: 'var(--card-bg)', border: '1px solid var(--border)', borderRadius: 'var(--radius)', padding: '24px' }}>
            <div className="form-group">
              <label>Target Role *</label>
              <input value={role} onChange={(e) => setRole(e.target.value)} placeholder="e.g. Software Engineer" />
            </div>
            <div className="form-group">
              <label>Interview Type</label>
              <select value={type} onChange={(e) => setType(e.target.value)}
                style={{ width: '100%', padding: '10px 12px', border: '1px solid var(--border)', borderRadius: 'var(--radius)', fontSize: '15px' }}>
                <option value="HR">HR</option>
                <option value="TECHNICAL">Technical</option>
              </select>
            </div>
            <button className="btn btn-primary" onClick={checkAndStart}>Start Interview</button>
          </div>
        )}

        {started && (
          <div>
            {/* Current question */}
            <div style={{ background: 'var(--card-bg)', border: '1px solid var(--border)', borderRadius: 'var(--radius)', padding: '24px', marginBottom: '20px' }}>
              <p style={{ fontSize: '12px', color: 'var(--text-muted)', marginBottom: '8px', textTransform: 'uppercase' }}>Question</p>
              {loading ? <p style={{ color: 'var(--text-muted)' }}>⏳ Generating question…</p> :
                <p style={{ fontSize: '16px', fontWeight: 600, lineHeight: '1.6' }}>{question}</p>}

              <textarea value={answer} onChange={(e) => setAnswer(e.target.value)}
                rows={5} placeholder="Type your answer here…"
                style={{ width: '100%', marginTop: '16px', padding: '12px', border: '1px solid var(--border)', borderRadius: 'var(--radius)', fontSize: '14px', fontFamily: 'inherit', resize: 'vertical' }} />

              <div style={{ display: 'flex', gap: '10px', marginTop: '12px' }}>
                <button className="btn btn-primary" onClick={submitAnswer} disabled={feedbackLoading || !answer.trim() || loading}>
                  {feedbackLoading ? 'Getting feedback…' : 'Submit Answer'}
                </button>
                <button className="btn btn-secondary" onClick={fetchQuestion} disabled={loading || feedbackLoading}>Next Question</button>
              </div>
            </div>

            {/* Feedback */}
            {(feedback || feedbackLoading) && (
              <div style={{ background: '#f0fdf4', border: '1px solid #bbf7d0', borderRadius: 'var(--radius)', padding: '20px', marginBottom: '20px' }}>
                <p style={{ fontSize: '13px', fontWeight: 600, marginBottom: '8px' }}>💬 AI Feedback</p>
                <p style={{ fontSize: '14px', lineHeight: '1.7', whiteSpace: 'pre-wrap' }}>
                  {feedbackLoading && !feedback ? '⏳ Streaming feedback…' : feedback}
                </p>
              </div>
            )}

            {/* Previous rounds */}
            {rounds.length > 0 && (
              <div>
                <h3 style={{ marginBottom: '12px', fontSize: '15px' }}>Session History ({rounds.length} rounds)</h3>
                {rounds.map((r, i) => (
                  <div key={i} style={{ background: 'var(--card-bg)', border: '1px solid var(--border)', borderRadius: 'var(--radius)', padding: '16px', marginBottom: '10px' }}>
                    <p style={{ fontSize: '13px', fontWeight: 600, marginBottom: '6px' }}>Q{i + 1}: {r.question}</p>
                    <p style={{ fontSize: '13px', color: 'var(--text-muted)', marginBottom: '8px' }}>Your answer: {r.answer}</p>
                    <p style={{ fontSize: '13px', color: '#16a34a', whiteSpace: 'pre-wrap' }}>{r.feedback}</p>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
