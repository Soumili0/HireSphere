import { useState, useEffect } from 'react';
import Navbar from '../../components/layout/Navbar';
import api from '../../services/api';

export default function PracticePage() {
  const [topic, setTopic] = useState('');
  const [difficulty, setDifficulty] = useState('');
  const [questions, setQuestions] = useState([]);
  const [loading, setLoading] = useState(false);
  const [selected, setSelected] = useState({});
  const [submitted, setSubmitted] = useState(false);
  const [score, setScore] = useState(0);
  const [error, setError] = useState('');

  const load = async () => {
    setLoading(true); setError(''); setSubmitted(false); setSelected({});
    try {
      const params = {};
      if (topic) params.topic = topic;
      if (difficulty) params.difficulty = difficulty;
      const r = await api.get('/assessments/practice', { params });
      setQuestions(r.data.data || []);
    } catch { setError('Failed to load questions'); }
    finally { setLoading(false); }
  };

  const handleSubmit = () => {
    let s = 0;
    questions.forEach((q) => { if (selected[q.questionId] === q.answer) s++; });
    setScore(s);
    setSubmitted(true);
  };

  return (
    <div>
      <Navbar />
      <div style={{ padding: '24px', maxWidth: '800px', margin: '0 auto' }}>
        <h2 style={{ marginBottom: '8px' }}>Practice Tests</h2>
        <p style={{ color: 'var(--text-muted)', marginBottom: '24px', fontSize: '14px' }}>
          Aptitude and technical MCQs with explanations (FR-TST-07)
        </p>

        <div style={{ display: 'flex', gap: '12px', marginBottom: '24px', flexWrap: 'wrap' }}>
          <input value={topic} onChange={(e) => setTopic(e.target.value)} placeholder="Topic (e.g. Java)"
            style={{ padding: '8px 12px', border: '1px solid var(--border)', borderRadius: 'var(--radius)', fontSize: '14px' }} />
          <select value={difficulty} onChange={(e) => setDifficulty(e.target.value)}
            style={{ padding: '8px 12px', border: '1px solid var(--border)', borderRadius: 'var(--radius)', fontSize: '14px' }}>
            <option value="">All difficulties</option>
            <option value="EASY">Easy</option>
            <option value="MEDIUM">Medium</option>
            <option value="HARD">Hard</option>
          </select>
          <button className="btn btn-primary" style={{ padding: '8px 16px' }} onClick={load} disabled={loading}>
            {loading ? 'Loading…' : 'Load Questions'}
          </button>
        </div>

        {error && <div className="auth-error">{error}</div>}

        {submitted && (
          <div style={{ background: '#f0fdf4', border: '1px solid #bbf7d0', borderRadius: 'var(--radius)', padding: '16px', marginBottom: '20px', textAlign: 'center' }}>
            <p style={{ fontSize: '20px', fontWeight: 700, color: '#16a34a' }}>Score: {score} / {questions.length}</p>
          </div>
        )}

        {questions.length === 0 && !loading && <p style={{ color: 'var(--text-muted)' }}>Load questions to start practising.</p>}

        {questions.map((q, i) => {
          let opts = [];
          try { opts = JSON.parse(q.options); } catch { opts = q.options ? q.options.split(',') : []; }
          const userAns = selected[q.questionId];
          const isCorrect = submitted && userAns === q.answer;
          const isWrong = submitted && userAns && userAns !== q.answer;
          return (
            <div key={q.questionId} style={{ background: 'var(--card-bg)', border: '1px solid var(--border)', borderRadius: 'var(--radius)', padding: '20px', marginBottom: '16px' }}>
              <p style={{ fontWeight: 600, marginBottom: '12px' }}>{i + 1}. {q.questionText}</p>
              <div style={{ display: 'flex', flexDirection: 'column', gap: '8px' }}>
                {opts.map((opt) => {
                  const optStr = typeof opt === 'string' ? opt : String(opt);
                  const bg = submitted
                    ? optStr === q.answer ? '#dcfce7' : (optStr === userAns && isWrong ? '#fee2e2' : 'var(--bg)')
                    : (userAns === optStr ? '#eff6ff' : 'var(--bg)');
                  return (
                    <label key={optStr} style={{ display: 'flex', gap: '10px', alignItems: 'center', padding: '10px', borderRadius: 'var(--radius)', background: bg, border: '1px solid var(--border)', cursor: submitted ? 'default' : 'pointer' }}>
                      <input type="radio" name={`q${q.questionId}`} value={optStr} disabled={submitted}
                        checked={userAns === optStr}
                        onChange={() => setSelected((p) => ({ ...p, [q.questionId]: optStr }))} />
                      <span style={{ fontSize: '14px' }}>{optStr}</span>
                    </label>
                  );
                })}
              </div>
              {submitted && q.explanation && (
                <div style={{ marginTop: '12px', padding: '10px', background: '#f8fafc', borderRadius: 'var(--radius)', fontSize: '13px' }}>
                  <strong>Explanation:</strong> {q.explanation}
                </div>
              )}
            </div>
          );
        })}

        {questions.length > 0 && !submitted && (
          <button className="btn btn-primary" style={{ width: '100%' }} onClick={handleSubmit}>Submit Answers</button>
        )}
        {submitted && (
          <button className="btn btn-secondary" style={{ width: '100%' }} onClick={() => { setSubmitted(false); setSelected({}); }}>Try Again</button>
        )}
      </div>
    </div>
  );
}
