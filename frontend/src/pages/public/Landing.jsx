import { Link } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';

/**
 * Landing page — shown to unauthenticated visitors.
 * Authenticated users see links to their dashboard.
 */
export default function Landing() {
  const { isAuthenticated, role, logout } = useAuth();

  return (
    <div style={{ minHeight: '100vh', display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', padding: '20px' }}>
      <h1 style={{ fontSize: '48px', color: 'var(--primary)', marginBottom: '12px' }}>HireSphere</h1>
      <p style={{ fontSize: '20px', color: 'var(--text-muted)', marginBottom: '32px', textAlign: 'center', maxWidth: '500px' }}>
        AI-Powered Career Development and Recruitment Management System
      </p>

      {isAuthenticated ? (
        <div style={{ display: 'flex', gap: '12px', flexDirection: 'column', alignItems: 'center' }}>
          <Link to={`/${role.toLowerCase()}`} className="btn btn-primary">Go to Dashboard</Link>
          <button onClick={logout} className="btn btn-secondary">Logout</button>
        </div>
      ) : (
        <div style={{ display: 'flex', gap: '12px' }}>
          <Link to="/login" className="btn btn-primary">Login</Link>
          <Link to="/register" className="btn btn-secondary">Register</Link>
        </div>
      )}
    </div>
  );
}
