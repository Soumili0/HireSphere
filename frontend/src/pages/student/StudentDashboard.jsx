import { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import Navbar from '../../components/layout/Navbar';
import { dashboardApi } from '../../services/dashboardApi';

export default function StudentDashboard() {
  const { user } = useAuth();
  const [stats, setStats] = useState(null);

  useEffect(() => {
    dashboardApi.getStudentDashboard().then(setStats).catch(() => {});
  }, []);

  const cards = [
    { label: 'Browse Jobs', desc: 'Find open positions', to: '/student/jobs', emoji: '🔍' },
    { label: 'CV Analyzer', desc: 'Match your CV to jobs', to: '/student/cv-analyzer', emoji: '📄' },
    { label: 'Applications', desc: 'Track your applications', to: '/student/applications', emoji: '📋' },
    { label: 'Practice Tests', desc: 'Aptitude & technical MCQs', to: '/student/practice', emoji: '✏️' },
    { label: 'Mock Interview', desc: 'AI-powered interview practice', to: '/student/mock-interview', emoji: '🎤' },
    { label: 'Career Chatbot', desc: 'Ask career questions', to: '/student/chatbot', emoji: '💬' },
  ];

  return (
    <div>
      <Navbar />
      <div style={{ padding: '32px', maxWidth: '900px', margin: '0 auto' }}>
        <h1 style={{ marginBottom: '8px', fontSize: '26px' }}>Welcome back, {user?.fullName || 'Student'}! 👋</h1>

        {/* Stats bar */}
        {stats && (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(150px, 1fr))', gap: '12px', marginBottom: '28px', marginTop: '16px' }}>
            <StatCard label="Open Jobs" value={stats.openJobs} color="var(--primary)" />
            <StatCard label="Applications" value={stats.totalApplications} color="#7c3aed" />
            <StatCard label="CV Analyses" value={stats.cvAnalysesRun} color="#d97706" />
            {stats.lastCvMatchPercent != null && (
              <StatCard label="Last Match %" value={stats.lastCvMatchPercent + '%'} color="#16a34a" />
            )}
          </div>
        )}

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(240px, 1fr))', gap: '16px' }}>
          {cards.map((c) => (
            <Link key={c.to} to={c.to} style={{ textDecoration: 'none' }}>
              <div style={{ background: 'var(--card-bg)', border: '1px solid var(--border)', borderRadius: '12px', padding: '24px', cursor: 'pointer', transition: 'border-color 0.2s, box-shadow 0.2s' }}
                onMouseEnter={(e) => { e.currentTarget.style.borderColor = 'var(--primary)'; e.currentTarget.style.boxShadow = '0 2px 12px rgba(37,99,235,0.08)'; }}
                onMouseLeave={(e) => { e.currentTarget.style.borderColor = 'var(--border)'; e.currentTarget.style.boxShadow = 'none'; }}>
                <div style={{ fontSize: '28px', marginBottom: '12px' }}>{c.emoji}</div>
                <h3 style={{ fontSize: '16px', marginBottom: '6px' }}>{c.label}</h3>
                <p style={{ fontSize: '13px', color: 'var(--text-muted)' }}>{c.desc}</p>
              </div>
            </Link>
          ))}
        </div>
      </div>
    </div>
  );
}

function StatCard({ label, value, color }) {
  return (
    <div style={{ background: 'var(--card-bg)', border: '1px solid var(--border)', borderRadius: 'var(--radius)', padding: '16px', textAlign: 'center' }}>
      <p style={{ fontSize: '24px', fontWeight: 700, color, marginBottom: '4px' }}>{value}</p>
      <p style={{ fontSize: '12px', color: 'var(--text-muted)' }}>{label}</p>
    </div>
  );
}
