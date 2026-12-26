import { Link } from 'react-router-dom';

/** Shown when a user tries to access a route outside their role (FR-UI-02). */
export default function Unauthorized() {
  return (
    <div style={{ minHeight: '100vh', display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', padding: '20px' }}>
      <h1 style={{ fontSize: '40px', marginBottom: '12px' }}>403 — Unauthorized</h1>
      <p style={{ color: 'var(--text-muted)', marginBottom: '24px' }}>
        You do not have permission to access this page.
      </p>
      <Link to="/" className="btn btn-primary">Back to Home</Link>
    </div>
  );
}
