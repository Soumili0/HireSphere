import { useState, useEffect, useRef } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { notificationApi } from '../../services/jobApi';

/**
 * Top navbar — shown on all authenticated pages.
 * Shows role-specific nav links and an in-app notification bell (FR-NOT-02).
 */
export default function Navbar() {
  const { user, logout, role } = useAuth();
  const navigate = useNavigate();
  const [unread, setUnread] = useState(0);
  const [notifications, setNotifications] = useState([]);
  const [showNoti, setShowNoti] = useState(false);
  const notiRef = useRef(null);

  // Poll unread count every 30 s
  useEffect(() => {
    const fetchCount = async () => {
      try {
        const data = await notificationApi.getUnreadCount();
        setUnread(data?.unreadCount ?? 0);
      } catch {}
    };
    fetchCount();
    const timer = setInterval(fetchCount, 30000);
    return () => clearInterval(timer);
  }, []);

  const toggleNotifications = async () => {
    if (!showNoti) {
      try {
        const data = await notificationApi.getAll();
        setNotifications(data || []);
      } catch {}
    }
    setShowNoti((v) => !v);
  };

  const markRead = async (id) => {
    try {
      await notificationApi.markRead(id);
      setNotifications((prev) => prev.map((n) => n.id === id ? { ...n, read: true } : n));
      setUnread((v) => Math.max(0, v - 1));
    } catch {}
  };

  // Close dropdown on outside click
  useEffect(() => {
    const handler = (e) => { if (notiRef.current && !notiRef.current.contains(e.target)) setShowNoti(false); };
    document.addEventListener('mousedown', handler);
    return () => document.removeEventListener('mousedown', handler);
  }, []);

  const handleLogout = () => { logout(); navigate('/'); };

  const navLinks = {
    STUDENT: [
      { to: '/student', label: 'Dashboard' },
      { to: '/student/jobs', label: 'Jobs' },
      { to: '/student/applications', label: 'My Applications' },
      { to: '/student/cv-analyzer', label: 'CV Analyzer' },
      { to: '/student/practice', label: 'Practice' },
      { to: '/student/mock-interview', label: 'Mock Interview' },
      { to: '/student/chatbot', label: 'Career Chatbot' },
    ],
    COMPANY: [
      { to: '/company', label: 'Dashboard' },
      { to: '/company/jobs', label: 'Manage Jobs' },
    ],
    ADMIN: [
      { to: '/admin', label: 'Dashboard' },
      { to: '/admin/companies', label: 'Verification Queue' },
      { to: '/admin/jobs', label: 'Job Moderation' },
      { to: '/admin/reports', label: 'Reports' },
      { to: '/admin/audit-log', label: 'Audit Log' },
    ],
  };

  const links = navLinks[role] || [];

  return (
    <nav className="navbar" style={{ flexWrap: 'wrap', gap: '10px' }}>
      <Link to="/" className="navbar-brand">HireSphere</Link>

      <div style={{ display: 'flex', gap: '16px', flexWrap: 'wrap', alignItems: 'center' }}>
        {links.map((l) => (
          <Link key={l.to} to={l.to} style={{ textDecoration: 'none', fontSize: '14px', color: 'var(--text-muted)' }}>{l.label}</Link>
        ))}
      </div>

      <div style={{ display: 'flex', gap: '10px', alignItems: 'center' }}>
        {/* Notification bell */}
        <div ref={notiRef} style={{ position: 'relative' }}>
          <button onClick={toggleNotifications}
            style={{ background: 'none', border: 'none', cursor: 'pointer', fontSize: '20px', position: 'relative' }}>
            🔔
            {unread > 0 && (
              <span style={{ position: 'absolute', top: '-4px', right: '-4px', background: 'var(--danger)', color: '#fff', borderRadius: '50%', fontSize: '11px', width: '18px', height: '18px', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                {unread > 9 ? '9+' : unread}
              </span>
            )}
          </button>

          {showNoti && (
            <div style={{ position: 'absolute', right: 0, top: '36px', background: 'var(--card-bg)', border: '1px solid var(--border)', borderRadius: '10px', width: '340px', maxHeight: '400px', overflowY: 'auto', zIndex: 9999, boxShadow: '0 4px 20px rgba(0,0,0,0.12)' }}>
              <div style={{ padding: '12px 16px', borderBottom: '1px solid var(--border)', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <span style={{ fontWeight: 600, fontSize: '14px' }}>Notifications</span>
                {unread > 0 && (
                  <button onClick={async () => { await notificationApi.markAllRead(); setNotifications((p) => p.map((n) => ({ ...n, read: true }))); setUnread(0); }}
                    style={{ background: 'none', border: 'none', fontSize: '12px', color: 'var(--primary)', cursor: 'pointer' }}>Mark all read</button>
                )}
              </div>
              {notifications.length === 0 ? (
                <p style={{ padding: '16px', color: 'var(--text-muted)', fontSize: '13px', textAlign: 'center' }}>No notifications</p>
              ) : (
                notifications.map((n) => (
                  <div key={n.id} onClick={() => markRead(n.id)}
                    style={{ padding: '12px 16px', borderBottom: '1px solid var(--border)', cursor: 'pointer', background: n.read ? 'transparent' : '#eff6ff', display: 'flex', gap: '10px', alignItems: 'flex-start' }}>
                    {n.priority === 'HIGH' && <span style={{ fontSize: '12px', color: 'var(--primary)', fontWeight: 700 }}>⭐</span>}
                    <div style={{ flex: 1 }}>
                      <p style={{ fontSize: '13px', marginBottom: '2px' }}>{n.message}</p>
                      <p style={{ fontSize: '11px', color: 'var(--text-muted)' }}>{new Date(n.createdAt).toLocaleString()}</p>
                    </div>
                    {!n.read && <span style={{ width: '8px', height: '8px', background: 'var(--primary)', borderRadius: '50%', marginTop: '4px', flexShrink: 0 }} />}
                  </div>
                ))
              )}
            </div>
          )}
        </div>

        <span style={{ fontSize: '14px', color: 'var(--text-muted)' }}>{user?.fullName || user?.companyName || user?.email}</span>
        <button className="btn btn-secondary" style={{ padding: '7px 14px', fontSize: '13px' }} onClick={handleLogout}>Logout</button>
      </div>
    </nav>
  );
}
