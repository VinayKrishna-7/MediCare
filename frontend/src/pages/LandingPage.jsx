import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function LandingPage() {
  const { user, getDashboardPath } = useAuth();

  return (
    <div className="min-vh-100 d-flex flex-column bg-white">
      <nav className="navbar navbar-light bg-white border-bottom py-3">
        <div className="container">
          <Link className="navbar-brand fw-semibold d-flex align-items-center gap-2 text-dark" to="/">
            <span
              className="rounded-2 d-inline-flex align-items-center justify-content-center text-white"
              style={{ width: 32, height: 32, backgroundColor: '#0f766e' }}
            >
              <i className="bi bi-plus-lg" />
            </span>
            <span>MediCare</span>
          </Link>

          <div className="d-flex align-items-center gap-2">
            <Link to="/doctors" className="btn btn-link text-decoration-none text-secondary fw-medium">
              Doctors
            </Link>
            {user ? (
              <Link to={getDashboardPath()} className="btn mc-btn-primary btn-sm px-3 py-2">
                Dashboard
              </Link>
            ) : (
              <>
                <Link to="/login" className="btn btn-outline-secondary btn-sm px-3 py-2">
                  Sign In
                </Link>
                <Link to="/register" className="btn mc-btn-primary btn-sm px-3 py-2">
                  Register
                </Link>
              </>
            )}
          </div>
        </div>
      </nav>

      <main className="flex-grow-1 d-flex align-items-center">
        <div className="container py-5">
          <div className="mx-auto text-center" style={{ maxWidth: 680 }}>
            <h1 className="display-5 fw-bold text-dark mb-3">
              Hospital appointments and patient care, simplified.
            </h1>
            <p className="text-secondary fs-5 mb-4">
              Book consultations with verified doctors, view prescriptions, and manage medical bills from a single portal.
            </p>
            <div className="d-flex justify-content-center flex-wrap gap-2">
              <Link to="/appointments/book" className="btn mc-btn-primary px-4 py-2 fw-medium">
                Book Appointment
              </Link>
              <Link to="/doctors" className="btn btn-outline-secondary px-4 py-2 fw-medium">
                Find a Doctor
              </Link>
            </div>
          </div>

          <div className="row g-4 mt-5 pt-4 border-top">
            <div className="col-md-4">
              <div className="p-3">
                <div className="fw-semibold text-dark mb-1">Online Scheduling</div>
                <p className="text-muted small mb-0">
                  Check doctor availability by day and reserve open consultation slots without conflicts.
                </p>
              </div>
            </div>
            <div className="col-md-4">
              <div className="p-3">
                <div className="fw-semibold text-dark mb-1">Digital Prescriptions</div>
                <p className="text-muted small mb-0">
                  Review diagnoses, prescribed medications, dosages, and follow-up dates anytime.
                </p>
              </div>
            </div>
            <div className="col-md-4">
              <div className="p-3">
                <div className="fw-semibold text-dark mb-1">Billing & Payments</div>
                <p className="text-muted small mb-0">
                  View itemized consultation invoices, track balances, and record payments securely.
                </p>
              </div>
            </div>
          </div>
        </div>
      </main>

      <footer className="py-4 border-top bg-light text-center text-muted small">
        <div className="container">
          &copy; {new Date().getFullYear()} MediCare Clinic &amp; Hospital. All rights reserved.
        </div>
      </footer>
    </div>
  );
}
