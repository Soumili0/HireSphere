import { Routes, Route, Navigate } from 'react-router-dom';
import { useAuth } from './context/AuthContext';
import ProtectedRoute from './components/ProtectedRoute';

// Public pages
import Landing from './pages/public/Landing';
import Login from './pages/public/Login';
import Register from './pages/public/Register';
import Unauthorized from './pages/public/Unauthorized';
import NotFound from './pages/public/NotFound';

// Student pages
import StudentDashboard from './pages/student/StudentDashboard';
import JobsPage from './pages/student/JobsPage';
import JobDetailPage from './pages/student/JobDetailPage';
import ApplicationTrackerPage from './pages/student/ApplicationTrackerPage';

// Company pages
import CompanyDashboard from './pages/company/CompanyDashboard';
import ManageJobsPage from './pages/company/ManageJobsPage';
import PostJobPage from './pages/company/PostJobPage';
import ApplicantsPage from './pages/company/ApplicantsPage';

// Admin pages
import AdminDashboard from './pages/admin/AdminDashboard';
import CompanyVerificationPage from './pages/admin/CompanyVerificationPage';

// CV Analyzer, Practice, Mock Interview, Chatbot (Phase 3 & 4)
import CVAnalyzerPage from './pages/student/CVAnalyzerPage';
import PracticePage from './pages/student/PracticePage';
import MockInterviewPage from './pages/student/MockInterviewPage';
import ChatbotPage from './pages/student/ChatbotPage';

// Admin extras
import JobModerationPage from './pages/admin/JobModerationPage';
import ReportsQueuePage from './pages/admin/ReportsQueuePage';
import AuditLogPage from './pages/admin/AuditLogPage';

function Guard({ roles, children }) {
  const { isAuthenticated, role, loading } = useAuth();
  if (loading) return <div style={{ display: 'flex', justifyContent: 'center', alignItems: 'center', height: '100vh' }}>Loading…</div>;
  if (!isAuthenticated) return <Navigate to="/login" replace />;
  if (roles && !roles.includes(role)) return <Navigate to="/unauthorized" replace />;
  return children;
}

export default function App() {
  return (
    <Routes>
      {/* Public */}
      <Route path="/" element={<Landing />} />
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route path="/unauthorized" element={<Unauthorized />} />

      {/* Student */}
      <Route path="/student" element={<Guard roles={['STUDENT']}><StudentDashboard /></Guard>} />
      <Route path="/student/jobs" element={<Guard roles={['STUDENT']}><JobsPage /></Guard>} />
      <Route path="/student/jobs/:jobId" element={<Guard roles={['STUDENT']}><JobDetailPage /></Guard>} />
      <Route path="/student/applications" element={<Guard roles={['STUDENT']}><ApplicationTrackerPage /></Guard>} />
      <Route path="/student/cv-analyzer" element={<Guard roles={['STUDENT']}><CVAnalyzerPage /></Guard>} />
      <Route path="/student/practice" element={<Guard roles={['STUDENT']}><PracticePage /></Guard>} />
      <Route path="/student/mock-interview" element={<Guard roles={['STUDENT']}><MockInterviewPage /></Guard>} />
      <Route path="/student/chatbot" element={<Guard roles={['STUDENT']}><ChatbotPage /></Guard>} />

      {/* Company */}
      <Route path="/company" element={<Guard roles={['COMPANY']}><CompanyDashboard /></Guard>} />
      <Route path="/company/jobs" element={<Guard roles={['COMPANY']}><ManageJobsPage /></Guard>} />
      <Route path="/company/jobs/create" element={<Guard roles={['COMPANY']}><PostJobPage /></Guard>} />
      <Route path="/company/applicants/:jobId" element={<Guard roles={['COMPANY']}><ApplicantsPage /></Guard>} />

      {/* Admin */}
      <Route path="/admin" element={<Guard roles={['ADMIN']}><AdminDashboard /></Guard>} />
      <Route path="/admin/companies" element={<Guard roles={['ADMIN']}><CompanyVerificationPage /></Guard>} />
      <Route path="/admin/jobs" element={<Guard roles={['ADMIN']}><JobModerationPage /></Guard>} />
      <Route path="/admin/reports" element={<Guard roles={['ADMIN']}><ReportsQueuePage /></Guard>} />
      <Route path="/admin/audit-log" element={<Guard roles={['ADMIN']}><AuditLogPage /></Guard>} />

      <Route path="*" element={<NotFound />} />
    </Routes>
  );
}
