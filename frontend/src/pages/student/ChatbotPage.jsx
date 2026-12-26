import { useState, useEffect, useRef } from 'react';
import Navbar from '../../components/layout/Navbar';
import { cvApi } from '../../services/cvApi';

const BASE = import.meta.env.VITE_API_BASE || '';

export default function ChatbotPage() {
  const [messages, setMessages] = useState([]);
  const [input, setInput] = useState('');
  const [loading, setLoading] = useState(false);
  const [hasConsent, setHasConsent] = useState(false);
  const [consentChecked, setConsentChecked] = useState(false);
  const [error, setError] = useState('');
  const bottomRef = useRef(null);

  useEffect(() => {
    cvApi.checkConsent().then((d) => {
      setHasConsent(d?.hasConsent ?? false);
      setConsentChecked(true);
    }).catch(() => setConsentChecked(true));
  }, []);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  const grantConsent = async () => {
    await cvApi.grantConsent();
    setHasConsent(true);
  };

  const sendMessage = async () => {
    if (!input.trim() || loading) return;
    if (!hasConsent) return;

    const question = input.trim();
    setInput('');
    setError('');
    setMessages((prev) => [...prev, { role: 'user', text: question }]);
    setMessages((prev) => [...prev, { role: 'assistant', text: '', streaming: true }]);
    setLoading(true);

    const token = localStorage.getItem('hiresphere_token');
    // Build recent history (last 4 exchanges)
    const recentHistory = messages.slice(-8).map((m) => `${m.role === 'user' ? 'Student' : 'AI'}: ${m.text}`).join('\n');

    try {
      const response = await fetch(
        `${BASE}/api/ai/chat/stream?question=${encodeURIComponent(question)}&history=${encodeURIComponent(recentHistory)}`,
        { headers: { Authorization: `Bearer ${token}` } }
      );

      const reader = response.body.getReader();
      const decoder = new TextDecoder();
      let reply = '';

      while (true) {
        const { done, value } = await reader.read();
        if (done) break;
        const lines = decoder.decode(value).split('\n');
        for (const line of lines) {
          if (line.startsWith('data: ') && !line.includes('[DONE]')) {
            if (line.includes('[ERROR]')) {
              setError('AI unavailable. Please try again. (FR-BOT-04)');
              break;
            }
            if (line.includes('[NO_CONSENT]')) {
              setError('AI consent required.');
              break;
            }
            reply += line.slice(6);
            setMessages((prev) => [
              ...prev.slice(0, -1),
              { role: 'assistant', text: reply, streaming: false },
            ]);
          }
        }
      }
    } catch {
      setError('AI unavailable. Please try again. (FR-BOT-04)');
      setMessages((prev) => prev.slice(0, -1));
    } finally {
      setLoading(false);
    }
  };

  const handleKeyDown = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); sendMessage(); }
  };

  return (
    <div>
      <Navbar />
      <div style={{ display: 'flex', flexDirection: 'column', height: 'calc(100vh - 65px)' }}>
        <div style={{ padding: '16px 24px', borderBottom: '1px solid var(--border)', background: 'var(--card-bg)' }}>
          <h2 style={{ fontSize: '18px', marginBottom: '2px' }}>AI Career Chatbot</h2>
          <p style={{ fontSize: '12px', color: 'var(--text-muted)' }}>AI-generated guidance — not a guarantee. (FR-BOT-03)</p>
        </div>

        {/* Consent gate */}
        {consentChecked && !hasConsent && (
          <div style={{ padding: '20px 24px' }}>
            <div style={{ background: '#eff6ff', border: '1px solid #bfdbfe', borderRadius: 'var(--radius)', padding: '16px' }}>
              <p style={{ fontSize: '14px', marginBottom: '10px' }}>
                The chatbot sends your questions to an external AI service. Grant consent to continue. (FR-CV-15)
              </p>
              <button className="btn btn-primary" style={{ padding: '7px 16px', fontSize: '13px' }} onClick={grantConsent}>
                Grant Consent
              </button>
            </div>
          </div>
        )}

        {error && <div style={{ padding: '0 24px 8px' }}><div className="auth-error">{error}</div></div>}

        {/* Messages */}
        <div style={{ flex: 1, overflowY: 'auto', padding: '20px 24px', display: 'flex', flexDirection: 'column', gap: '14px' }}>
          {messages.length === 0 && hasConsent && (
            <div style={{ textAlign: 'center', color: 'var(--text-muted)', marginTop: '40px' }}>
              <p style={{ fontSize: '36px', marginBottom: '12px' }}>💬</p>
              <p>Ask anything about careers, CVs, interviews, or job searching.</p>
            </div>
          )}
          {messages.map((msg, i) => (
            <div key={i} style={{ display: 'flex', justifyContent: msg.role === 'user' ? 'flex-end' : 'flex-start' }}>
              <div style={{
                maxWidth: '72%', padding: '12px 16px', borderRadius: '14px',
                background: msg.role === 'user' ? 'var(--primary)' : 'var(--card-bg)',
                color: msg.role === 'user' ? '#fff' : 'var(--text)',
                border: msg.role === 'assistant' ? '1px solid var(--border)' : 'none',
                fontSize: '14px', lineHeight: '1.6', whiteSpace: 'pre-wrap',
              }}>
                {msg.text || (msg.streaming ? '⏳' : '')}
              </div>
            </div>
          ))}
          <div ref={bottomRef} />
        </div>

        {/* Input */}
        {hasConsent && (
          <div style={{ padding: '16px 24px', borderTop: '1px solid var(--border)', background: 'var(--card-bg)', display: 'flex', gap: '10px' }}>
            <textarea value={input} onChange={(e) => setInput(e.target.value)} onKeyDown={handleKeyDown}
              rows={2} placeholder="Ask a career question… (Enter to send)"
              disabled={loading}
              style={{ flex: 1, padding: '10px 12px', border: '1px solid var(--border)', borderRadius: 'var(--radius)', fontSize: '14px', fontFamily: 'inherit', resize: 'none' }} />
            <button className="btn btn-primary" style={{ padding: '10px 20px', alignSelf: 'flex-end' }}
              onClick={sendMessage} disabled={loading || !input.trim()}>
              {loading ? '…' : 'Send'}
            </button>
          </div>
        )}
      </div>
    </div>
  );
}
