import { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import Navbar from '../../components/layout/Navbar';
import { dashboardApi } from '../../services/dashboardApi';

export default function CompanyDashboard() {
  const { user } = useAuth();
  const [stats, setStats] = useState(null);
  const isVerified = user?.verificationStatus === 'VERIFIED';

  useEffect(() => {
    if (isVerified) dashboardApi.getCompanyDashboard().then(setStats).catch(() => {});
  }, [isVerified]);

  return (
    <div>
      <Navbar />
      <div style={{ padding: '32px', maxWidth: '900px', margin: '0 auto' }}>
        <h1 style={{ fontSize: '26px', marginBottom: '8px' }}>Welcome, {user?.companyName || 'Company'}! 👋</h1>

        {!isVerified && (
          <div style={{ background: '#fffbeb', border: '1px solid #fde68a', borderRadius: 'var(--radius)', padding: '14px 18px', marginBottom: '24px' }}>
            <p style={{ fontWeight: 600, color: '#d97706', marginBottom: '4px' }}>Verification Status: {user?.verificationStatus || 'PENDING'}</p>
            <p style={{ fontSize: '13px', color: 'var(--text-muted)' }}>
              Your account is pending admin verification. You can post jobs once verified.
            </p>
          </div>
        )}

        {/* Stats */}
        {stats && isVerified && (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(150px, 1fr))', gap: '12px', marginBottom: '28px' }}>
            <StatCard label="Open Jobs" value={stats.openJobs} color="var(--primary)" />
            <StatCard label="Pending Review" value={stats.pendingReviewJobs} color="#d97706" />
            <StatCard label="Total Applicants" value={stats.totalApplicants} color="#7c3aed" />
            <StatCard label="Total Hires" value={stats.totalHires} color="#16a34a" />
            {stats.showHiringStats && (
              <>
                <StatCard label="Avg Package (LPA)" value={'₹' + stats.avgPackageLpa} color="#16a34a" />
                <StatCard label="Max Package (LPA)" value={'₹' + stats.maxPackageLpa} color="#16a34a" />
              </>
            )}
          </div>
        )}

        {isVerified && (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(240px, 1fr))', gap: '16px' }}>
            {[
              { label: 'Post a Job', desc: 'Create a new vacancy', to: '/company/jobs/create', emoji: '➕' },
              { label: 'Manage Jobs', desc: 'View and close your jobs', to: '/company/jobs', emoji: '💼' },
            ].map((c) => (
              <Link key={c.to} to={c.to} style={{ textDecoration: 'none' }}>
                <div style={{ background: 'var(--card-bg)', border: '1px solid var(--border)', borderRadius: '12px', padding: '24px', cursor: 'pointer' }}
                  onMouseEnter={(e) => { e.currentTarget.style.borderColor = 'var(--primary)'; }}
                  onMouseLeave={(e) => { e.currentTarget.style.borderColor = 'var(--border)'; }}>
                  <div style={{ fontSize: '28px', marginBottom: '12px' }}>{c.emoji}</div>
                  <h3 style={{ fontSize: '16px', marginBottom: '6px' }}>{c.label}</h3>
                  <p style={{ fontSize: '13px', color: 'var(--text-muted)' }}>{c.desc}</p>
                </div>
              </Link>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}

function StatCard({ label, value, color }) {
  return (
    <div style={{ background: 'var(--card-bg)', border: '1px solid var(--border)', borderRadius: 'var(--radius)', padding: '16px', textAlign: 'center' }}>
      <p style={{ fontSize: '22px', fontWeight: 700, color, marginBottom: '4px' }}>{value}</p>
      <p style={{ fontSize: '12px', color: 'var(--text-muted)' }}>{label}</p>
    </div>
  );
}
