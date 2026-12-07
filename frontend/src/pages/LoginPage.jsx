import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

const PORTAL_ACCOUNTS = [
  { label: 'Admin', email: 'admin@medicare.com', pass: 'Admin@123' },
  { label: 'Doctor', email: 'doctor@medicare.com', pass: 'Doctor@123' },
  { label: 'Patient', email: 'patient@medicare.com', pass: 'Patient@123' },
  { label: 'Receptionist', email: 'receptionist@medicare.com', pass: 'Recep@123' }
];

export default function LoginPage() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const [showSampleAccounts, setShowSampleAccounts] = useState(false);
  const { login, getDashboardPath } = useAuth();
  const navigate = useNavigate();

  const submitLogin = async (loginEmail, loginPass) => {
    setError('');
    setLoading(true);
    try {
      const sessionUser = await login(loginEmail, loginPass);
      navigate(getDashboardPath(sessionUser.role));
    } catch (err) {
      setError(err.response?.data?.message || 'Invalid email or password');
    } finally {
      setLoading(false);
    }
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    submitLogin(email, password);
  };

  return (
    <div className="min-vh-100 d-flex align-items-center justify-content-center p-3 bg-light">
      <div className="mc-card p-4 p-md-5 w-100" style={{ maxWidth: 420 }}>
        <div className="mb-4">
          <Link to="/" className="text-decoration-none d-inline-flex align-items-center gap-2 mb-3">
            <span
              className="rounded-2 d-inline-flex align-items-center justify-content-center text-white"
              style={{ width: 30, height: 30, backgroundColor: '#0f766e' }}
            >
              <i className="bi bi-plus-lg" />
            </span>
            <span className="fw-semibold fs-5 text-dark">MediCare</span>
          </Link>
          <h4 className="fw-bold mb-1">Sign in</h4>
          <p className="text-muted small mb-0">Enter your credentials to access your account.</p>
        </div>

        {error && <div className="alert alert-danger py-2 small">{error}</div>}

        <form onSubmit={handleSubmit}>
          <div className="mb-3">
            <label className="form-label fw-medium small">Email</label>
            <input
              type="email"
              className="form-control"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="name@medicare.com"
            />
          </div>
          <div className="mb-3">
            <label className="form-label fw-medium small">Password</label>
            <input
              type="password"
              className="form-control"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Password"
            />
          </div>
          <button type="submit" className="btn mc-btn-primary w-100 py-2 fw-medium" disabled={loading}>
            {loading ? 'Signing in...' : 'Sign In'}
          </button>
        </form>

        <div className="mt-3 text-center">
          <button
            type="button"
            className="btn btn-link btn-sm text-muted text-decoration-none p-0"
            onClick={() => setShowSampleAccounts((prev) => !prev)}
          >
            {showSampleAccounts ? 'Hide test accounts' : 'Sign in with a test account'}
          </button>
        </div>

        {showSampleAccounts && (
          <div className="mt-2 pt-2 border-top d-flex flex-wrap gap-2">
            {PORTAL_ACCOUNTS.map((acc) => (
              <button
                key={acc.label}
                type="button"
                className="btn btn-outline-secondary btn-sm flex-grow-1"
                disabled={loading}
                onClick={() => {
                  setEmail(acc.email);
                  setPassword(acc.pass);
                  submitLogin(acc.email, acc.pass);
                }}
              >
                {acc.label}
              </button>
            ))}
          </div>
        )}

        <div className="text-center mt-4 pt-3 border-top small text-muted">
          New patient? <Link to="/register" className="fw-medium text-decoration-none">Create an account</Link>
        </div>
      </div>
    </div>
  );
}
