import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';

/**
 * Registration page with a Student / Company tab toggle (FR-AUTH-01, FR-AUTH-02).
 *
 * Company registrations are created with verification_status = PENDING and
 * the user is informed that their account needs admin verification.
 */
export default function Register() {
  const { registerStudent, registerCompany } = useAuth();
  const navigate = useNavigate();

  const [tab, setTab] = useState('student');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  // Student form state
  const [studentForm, setStudentForm] = useState({
    fullName: '', email: '', password: '',
    college: '', degree: '', graduationYear: '', cgpa: '',
  });

  // Company form state
  const [companyForm, setCompanyForm] = useState({
    companyName: '', contactPerson: '', email: '', password: '',
    contactPhone: '', registrationNo: '', website: '', officialEmail: '', industry: '',
  });

  const handleStudentChange = (e) => {
    setStudentForm({ ...studentForm, [e.target.name]: e.target.value });
  };

  const handleCompanyChange = (e) => {
    setCompanyForm({ ...companyForm, [e.target.name]: e.target.value });
  };

  const handleStudentSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);

    // Convert string fields to proper types
    const payload = {
      ...studentForm,
      graduationYear: studentForm.graduationYear ? Number(studentForm.graduationYear) : null,
      cgpa: studentForm.cgpa ? Number(studentForm.cgpa) : null,
    };

    try {
      const res = await registerStudent(payload);
      navigate('/student');
    } catch (err) {
      setError(err.response?.data?.message || 'Registration failed.');
    } finally {
      setLoading(false);
    }
  };

  const handleCompanySubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);

    try {
      const res = await registerCompany(companyForm);
      navigate('/company');
    } catch (err) {
      setError(err.response?.data?.message || 'Registration failed.');
    } finally {
      setLoading(false);
    }
  };

  const inputStyle = (name, form, handler) => (
    <div className="form-group" key={name}>
      <label htmlFor={name}>{labelFor(name)}</label>
      <input
        type={inputType(name)}
        id={name}
        name={name}
        value={form[name]}
        onChange={handler}
        required={isRequired(name)}
        placeholder={placeholderFor(name)}
      />
    </div>
  );

  return (
    <div className="auth-container">
      <div className="auth-card" style={{ maxWidth: '560px' }}>
        <h1>HireSphere</h1>
        <h2>Create your account</h2>

        {error && <div className="auth-error">{error}</div>}

        <div className="tab-group">
          <button
            className={`tab ${tab === 'student' ? 'active' : ''}`}
            onClick={() => setTab('student')}
            type="button"
          >
            Student
          </button>
          <button
            className={`tab ${tab === 'company' ? 'active' : ''}`}
            onClick={() => setTab('company')}
            type="button"
          >
            Company
          </button>
        </div>

        {tab === 'student' ? (
          <form onSubmit={handleStudentSubmit}>
            {['fullName', 'email', 'password', 'college', 'degree', 'graduationYear', 'cgpa']
              .map((f) => inputStyle(f, studentForm, handleStudentChange))}
            <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={loading}>
              {loading ? 'Creating account…' : 'Register as Student'}
            </button>
          </form>
        ) : (
          <form onSubmit={handleCompanySubmit}>
            {['companyName', 'contactPerson', 'email', 'password', 'contactPhone', 'registrationNo', 'website', 'officialEmail', 'industry']
              .map((f) => inputStyle(f, companyForm, handleCompanyChange))}
            <p style={{ fontSize: '13px', color: 'var(--text-muted)', marginTop: '8px', marginBottom: '16px' }}>
              Your company account will be created with <strong>Pending</strong> status.
              An administrator must verify it before you can post jobs.
            </p>
            <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={loading}>
              {loading ? 'Creating account…' : 'Register as Company'}
            </button>
          </form>
        )}

        <div className="auth-link">
          Already have an account? <Link to="/login">Sign in</Link>
        </div>
      </div>
    </div>
  );
}

// --- helpers for the dynamic field renderer ---

function labelFor(name) {
  const labels = {
    fullName: 'Full Name', email: 'Email', password: 'Password',
    college: 'College', degree: 'Degree', graduationYear: 'Graduation Year', cgpa: 'CGPA',
    companyName: 'Company Name', contactPerson: 'Contact Person', contactPhone: 'Contact Phone',
    registrationNo: 'Registration Number (CIN/GSTIN)', website: 'Website',
    officialEmail: 'Official Work Email', industry: 'Industry',
  };
  return labels[name] || name;
}

function inputType(name) {
  if (name === 'email' || name === 'officialEmail') return 'email';
  if (name === 'password') return 'password';
  if (name === 'graduationYear' || name === 'cgpa') return 'number';
  return 'text';
}

function isRequired(name) {
  // Optional fields: college, degree, graduationYear, cgpa, contactPhone, industry
  return !['college', 'degree', 'graduationYear', 'cgpa', 'contactPhone', 'industry'].includes(name);
}

function placeholderFor(name) {
  const placeholders = {
    graduationYear: '2025', cgpa: '8.5', website: 'https://company.com',
    registrationNo: 'U12345MH2024PTC123456', contactPhone: '+91 98765 43210',
  };
  return placeholders[name] || '';
}
