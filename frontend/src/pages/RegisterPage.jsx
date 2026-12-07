import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function RegisterPage() {
  const [form, setForm] = useState({
    fullName: '',
    email: '',
    password: '',
    phone: '',
    dateOfBirth: '',
    gender: 'Male',
    bloodGroup: 'O+',
    address: '',
    emergencyContactName: '',
    emergencyContactPhone: '',
    allergies: '',
    medicalHistory: ''
  });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const { registerPatient } = useAuth();
  const navigate = useNavigate();

  const update = (field) => (e) => setForm({ ...form, [field]: e.target.value });

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await registerPatient({
        ...form,
        dateOfBirth: form.dateOfBirth || null
      });
      navigate('/patient/dashboard');
    } catch (err) {
      setError(err.response?.data?.message || 'Registration failed. Please verify your details.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-vh-100 d-flex align-items-center justify-content-center p-3 bg-light">
      <div className="mc-card p-4 p-md-5 w-100" style={{ maxWidth: 680 }}>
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
          <h4 className="fw-bold mb-1">Patient Registration</h4>
          <p className="text-muted small mb-0">Register as a patient to book appointments and view records.</p>
        </div>

        {error && <div className="alert alert-danger py-2 small">{error}</div>}

        <form onSubmit={handleSubmit}>
          <div className="row g-3">
            <div className="col-md-6">
              <label className="form-label small fw-medium">Full Name *</label>
              <input className="form-control" required value={form.fullName} onChange={update('fullName')} />
            </div>
            <div className="col-md-6">
              <label className="form-label small fw-medium">Email Address *</label>
              <input type="email" className="form-control" required value={form.email} onChange={update('email')} />
            </div>
            <div className="col-md-6">
              <label className="form-label small fw-medium">Password (min 6 chars) *</label>
              <input type="password" className="form-control" minLength={6} required value={form.password} onChange={update('password')} />
            </div>
            <div className="col-md-6">
              <label className="form-label small fw-medium">Phone Number</label>
              <input className="form-control" value={form.phone} onChange={update('phone')} />
            </div>
            <div className="col-md-4">
              <label className="form-label small fw-medium">Date of Birth</label>
              <input type="date" className="form-control" value={form.dateOfBirth} onChange={update('dateOfBirth')} />
            </div>
            <div className="col-md-4">
              <label className="form-label small fw-medium">Gender</label>
              <select className="form-select" value={form.gender} onChange={update('gender')}>
                <option>Male</option>
                <option>Female</option>
                <option>Other</option>
              </select>
            </div>
            <div className="col-md-4">
              <label className="form-label small fw-medium">Blood Group</label>
              <select className="form-select" value={form.bloodGroup} onChange={update('bloodGroup')}>
                {['A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-'].map((bg) => (
                  <option key={bg}>{bg}</option>
                ))}
              </select>
            </div>
            <div className="col-12">
              <label className="form-label small fw-medium">Address</label>
              <input className="form-control" value={form.address} onChange={update('address')} />
            </div>
            <div className="col-md-6">
              <label className="form-label small fw-medium">Emergency Contact Name</label>
              <input className="form-control" value={form.emergencyContactName} onChange={update('emergencyContactName')} />
            </div>
            <div className="col-md-6">
              <label className="form-label small fw-medium">Emergency Contact Phone</label>
              <input className="form-control" value={form.emergencyContactPhone} onChange={update('emergencyContactPhone')} />
            </div>
            <div className="col-md-6">
              <label className="form-label small fw-medium">Known Allergies</label>
              <input className="form-control" placeholder="e.g. Penicillin, Peanuts" value={form.allergies} onChange={update('allergies')} />
            </div>
            <div className="col-md-6">
              <label className="form-label small fw-medium">Medical History</label>
              <input className="form-control" placeholder="e.g. Asthma, Diabetes" value={form.medicalHistory} onChange={update('medicalHistory')} />
            </div>
          </div>

          <button type="submit" className="btn mc-btn-primary w-100 py-2 fw-semibold mt-4" disabled={loading}>
            {loading ? 'Creating Account...' : 'Create Patient Account'}
          </button>
        </form>

        <div className="text-center mt-3 small">
          Already registered? <Link to="/login" className="fw-semibold text-decoration-none">Sign In</Link>
        </div>
      </div>
    </div>
  );
}
