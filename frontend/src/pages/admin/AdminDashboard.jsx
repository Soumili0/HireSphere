import { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import Navbar from '../../components/layout/Navbar';
import { dashboardApi } from '../../services/dashboardApi';

export default function AdminDashboard() {
  const [stats, setStats] = useState(null);

  useEffect(() => {
    dashboardApi.getAdminDashboard().then(setStats).catch(() => {});
  }, []);

  const links = [
    { label: 'Company Verification', to: '/admin/companies', emoji: '🏢' },
    { label: 'Job Moderation', to: '/admin/jobs', emoji: '📝' },
    { label: 'Reports Queue', to: '/admin/reports', emoji: '🚨' },
    { label: 'Audit Log', to: '/admin/audit-log', emoji: '📋' },
  ];

  return (
    <div>
      <Navbar />
      <div style={{ padding: '32px', maxWidth: '900px', margin: '0 auto' }}>
        <h1 style={{ fontSize: '26px', marginBottom: '20px' }}>Admin Dashboard</h1>

        {stats && (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(150px, 1fr))', gap: '12px', marginBottom: '28px' }}>
            {[
              { label: 'Students', value: stats.totalStudents, color: 'var(--primary)' },
              { label: 'Companies', value: stats.totalCompanies, color: '#7c3aed' },
              { label: 'Pending Verifications', value: stats.pendingVerifications, color: '#d97706' },
              { label: 'Active Jobs', value: stats.activeJobs, color: '#16a34a' },
              { label: 'Pending Review Jobs', value: stats.pendingReviewJobs, color: '#d97706' },
              { label: 'Open Reports', value: stats.openReports, color: 'var(--danger)' },
              { label: 'Total Applications', value: stats.totalApplications, color: '#64748b' },
            ].map((s) => (
              <div key={s.label} style={{ background: 'var(--card-bg)', border: '1px solid var(--border)', borderRadius: 'var(--radius)', padding: '16px', textAlign: 'center' }}>
                <p style={{ fontSize: '22px', fontWeight: 700, color: s.color, marginBottom: '4px' }}>{s.value}</p>
                <p style={{ fontSize: '11px', color: 'var(--text-muted)' }}>{s.label}</p>
              </div>
            ))}
          </div>
        )}

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(200px, 1fr))', gap: '16px' }}>
          {links.map((l) => (
            <Link key={l.to} to={l.to} style={{ textDecoration: 'none' }}>
              <div style={{ background: 'var(--card-bg)', border: '1px solid var(--border)', borderRadius: '12px', padding: '20px', cursor: 'pointer' }}
                onMouseEnter={(e) => { e.currentTarget.style.borderColor = 'var(--primary)'; }}
                onMouseLeave={(e) => { e.currentTarget.style.borderColor = 'var(--border)'; }}>
                <div style={{ fontSize: '24px', marginBottom: '10px' }}>{l.emoji}</div>
                <h3 style={{ fontSize: '15px' }}>{l.label}</h3>
              </div>
            </Link>
          ))}
        </div>
      </div>
    </div>
  );
}
