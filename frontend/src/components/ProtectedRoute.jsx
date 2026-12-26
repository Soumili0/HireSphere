import { Navigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

/**
 * Route guard that checks authentication and role-based access (FR-AUTH-05).
 *
 * If the user is not logged in, they are redirected to /login.
 * If the user is logged in but does not have the required role, they are
 * redirected to /unauthorized.
 *
 * Note: the frontend route guard is a convenience — the backend enforces
 * RBAC on every endpoint regardless (NFR-SEC-03).
 */
export default function ProtectedRoute({ children, roles }) {
  const { isAuthenticated, role, loading } = useAuth();

  if (loading) {
    return <div style={{ display: 'flex', justifyContent: 'center', alignItems: 'center', height: '100vh' }}>Loading…</div>;
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  if (roles && !roles.includes(role)) {
    return <Navigate to="/unauthorized" replace />;
  }

  return children;
}
