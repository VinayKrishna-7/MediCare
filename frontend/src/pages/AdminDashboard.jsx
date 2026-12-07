import { useEffect, useState } from 'react';
import api from '../api/axiosClient';
import DashboardLayout from '../components/DashboardLayout';

export default function AdminDashboard() {
  const [stats, setStats] = useState(null);
  const [specializations, setSpecializations] = useState([]);
  const [doctors, setDoctors] = useState([]);
  const [patients, setPatients] = useState([]);
  const [users, setUsers] = useState([]);
  const [tab, setTab] = useState('overview');
  const [feedback, setFeedback] = useState('');
  const [error, setError] = useState('');

  const [specForm, setSpecForm] = useState({ name: '', description: '' });
  const [docForm, setDocForm] = useState({
    fullName: '',
    email: '',
    password: '',
    phone: '',
    specializationId: '',
    licenseNumber: '',
    qualification: '',
    experienceYears: 5,
    consultationFee: 600,
    bio: ''
  });
  const [staffForm, setStaffForm] = useState({
    fullName: '',
    email: '',
    password: '',
    phone: '',
    role: 'RECEPTIONIST'
  });

  const loadAll = async () => {
    const [statsRes, specRes, docRes, patRes, userRes] = await Promise.all([
      api.get('/admin/stats'),
      api.get('/specializations/all'),
      api.get('/doctors?availableOnly=false&size=50'),
      api.get('/patients?size=50'),
      api.get('/admin/users?size=50')
    ]);
    setStats(statsRes.data);
    setSpecializations(specRes.data);
    setDoctors(docRes.data.content || []);
    setPatients(patRes.data.content || []);
    setUsers(userRes.data.content || []);
    if (specRes.data.length > 0 && !docForm.specializationId) {
      setDocForm((prev) => ({ ...prev, specializationId: String(specRes.data[0].id) }));
    }
  };

  useEffect(() => {
    loadAll().catch(() => {});
  }, []);

  const handleAddSpec = async (e) => {
    e.preventDefault();
    setError('');
    setFeedback('');
    try {
      await api.post('/specializations', { ...specForm, active: true });
      setSpecForm({ name: '', description: '' });
      setFeedback('Specialization added.');
      await loadAll();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to add specialization');
    }
  };

  const handleAddDoctor = async (e) => {
    e.preventDefault();
    setError('');
    setFeedback('');
    try {
      await api.post('/doctors', {
        ...docForm,
        specializationId: Number(docForm.specializationId),
        experienceYears: Number(docForm.experienceYears),
        consultationFee: Number(docForm.consultationFee)
      });
      setDocForm({
        fullName: '',
        email: '',
        password: '',
        phone: '',
        specializationId: specializations[0]?.id ? String(specializations[0].id) : '',
        licenseNumber: '',
        qualification: '',
        experienceYears: 5,
        consultationFee: 600,
        bio: ''
      });
      setFeedback('Doctor registered successfully.');
      await loadAll();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to register doctor');
    }
  };

  const handleCreateStaff = async (e) => {
    e.preventDefault();
    setError('');
    setFeedback('');
    try {
      await api.post('/admin/users', staffForm);
      setStaffForm({ fullName: '', email: '', password: '', phone: '', role: 'RECEPTIONIST' });
      setFeedback('Staff user created successfully.');
      await loadAll();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to create user');
    }
  };

  const toggleUserActive = async (id) => {
    await api.patch(`/admin/users/${id}/toggle-active`);
    await loadAll();
  };

  return (
    <DashboardLayout
      title="Hospital Administration"
      subtitle="Monitor hospital metrics, register doctors, manage specializations and user accounts"
    >
      {feedback && <div className="alert alert-success py-2 small">{feedback}</div>}
      {error && <div className="alert alert-danger py-2 small">{error}</div>}

      {stats && (
        <div className="row g-3 mb-4">
          {[
            { label: 'Total Patients', value: stats.totalPatients },
            { label: 'Total Doctors', value: stats.totalDoctors },
            { label: "Today's Appointments", value: stats.todaysAppointments },
            { label: 'Collected Revenue', value: `₹${stats.totalRevenue}` }
          ].map((item) => (
            <div className="col-6 col-lg-3" key={item.label}>
              <div className="mc-card mc-stat-card p-3">
                <div className="text-muted small">{item.label}</div>
                <div className="fs-3 fw-bold">{item.value}</div>
              </div>
            </div>
          ))}
        </div>
      )}

      <ul className="nav nav-pills mb-4 gap-2">
        {[
          { key: 'overview', label: 'Hospital Overview' },
          { key: 'doctors', label: `Doctors (${doctors.length})` },
          { key: 'patients', label: `Patients (${patients.length})` },
          { key: 'specializations', label: `Specializations (${specializations.length})` },
          { key: 'users', label: `User Accounts (${users.length})` }
        ].map((t) => (
          <li className="nav-item" key={t.key}>
            <button
              className={`nav-link ${tab === t.key ? 'active bg-dark text-white' : 'bg-white border text-dark'}`}
              onClick={() => setTab(t.key)}
            >
              {t.label}
            </button>
          </li>
        ))}
      </ul>

      {tab === 'overview' && stats && (
        <div className="row g-4">
          <div className="col-md-6">
            <div className="mc-card p-4">
              <h5 className="fw-bold mb-3">Appointment Status Breakdown</h5>
              <div className="d-flex justify-content-between py-2 border-bottom"><span>Total Appointments</span><strong>{stats.totalAppointments}</strong></div>
              <div className="d-flex justify-content-between py-2 border-bottom"><span>Confirmed</span><strong className="text-primary">{stats.confirmedAppointments}</strong></div>
              <div className="d-flex justify-content-between py-2 border-bottom"><span>Completed</span><strong className="text-success">{stats.completedAppointments}</strong></div>
              <div className="d-flex justify-content-between py-2 border-bottom"><span>Cancelled</span><strong className="text-danger">{stats.cancelledAppointments}</strong></div>
              <div className="d-flex justify-content-between py-2"><span>Prescriptions Issued</span><strong>{stats.totalPrescriptions}</strong></div>
            </div>
          </div>
          <div className="col-md-6">
            <div className="mc-card p-4">
              <h5 className="fw-bold mb-3">Quick Add Staff / Receptionist</h5>
              <form onSubmit={handleCreateStaff} className="row g-2">
                <div className="col-md-6">
                  <input className="form-control form-control-sm" placeholder="Full Name" required value={staffForm.fullName} onChange={(e) => setStaffForm({ ...staffForm, fullName: e.target.value })} />
                </div>
                <div className="col-md-6">
                  <input type="email" className="form-control form-control-sm" placeholder="Email" required value={staffForm.email} onChange={(e) => setStaffForm({ ...staffForm, email: e.target.value })} />
                </div>
                <div className="col-md-4">
                  <input type="password" className="form-control form-control-sm" placeholder="Password" minLength={6} required value={staffForm.password} onChange={(e) => setStaffForm({ ...staffForm, password: e.target.value })} />
                </div>
                <div className="col-md-4">
                  <input className="form-control form-control-sm" placeholder="Phone" value={staffForm.phone} onChange={(e) => setStaffForm({ ...staffForm, phone: e.target.value })} />
                </div>
                <div className="col-md-4">
                  <select className="form-select form-select-sm" value={staffForm.role} onChange={(e) => setStaffForm({ ...staffForm, role: e.target.value })}>
                    <option value="RECEPTIONIST">RECEPTIONIST</option>
                    <option value="ADMIN">ADMIN</option>
                  </select>
                </div>
                <div className="col-12 mt-2">
                  <button type="submit" className="btn mc-btn-primary btn-sm">Create Account</button>
                </div>
              </form>
            </div>
          </div>
        </div>
      )}

      {tab === 'doctors' && (
        <div className="row g-4">
          <div className="col-lg-5">
            <div className="mc-card p-3">
              <h5 className="fw-bold mb-3">Register New Doctor</h5>
              <form onSubmit={handleAddDoctor} className="row g-2">
                <div className="col-12"><input className="form-control form-control-sm" placeholder="Doctor Full Name" required value={docForm.fullName} onChange={(e) => setDocForm({ ...docForm, fullName: e.target.value })} /></div>
                <div className="col-6"><input type="email" className="form-control form-control-sm" placeholder="Email" required value={docForm.email} onChange={(e) => setDocForm({ ...docForm, email: e.target.value })} /></div>
                <div className="col-6"><input type="password" className="form-control form-control-sm" placeholder="Password" minLength={6} required value={docForm.password} onChange={(e) => setDocForm({ ...docForm, password: e.target.value })} /></div>
                <div className="col-6"><input className="form-control form-control-sm" placeholder="Phone" value={docForm.phone} onChange={(e) => setDocForm({ ...docForm, phone: e.target.value })} /></div>
                <div className="col-6">
                  <select className="form-select form-select-sm" required value={docForm.specializationId} onChange={(e) => setDocForm({ ...docForm, specializationId: e.target.value })}>
                    {specializations.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}
                  </select>
                </div>
                <div className="col-6"><input className="form-control form-control-sm" placeholder="License No." required value={docForm.licenseNumber} onChange={(e) => setDocForm({ ...docForm, licenseNumber: e.target.value })} /></div>
                <div className="col-6"><input className="form-control form-control-sm" placeholder="Qualification" required value={docForm.qualification} onChange={(e) => setDocForm({ ...docForm, qualification: e.target.value })} /></div>
                <div className="col-6"><input type="number" className="form-control form-control-sm" placeholder="Experience (yrs)" min="0" value={docForm.experienceYears} onChange={(e) => setDocForm({ ...docForm, experienceYears: e.target.value })} /></div>
                <div className="col-6"><input type="number" className="form-control form-control-sm" placeholder="Consultation Fee" min="1" value={docForm.consultationFee} onChange={(e) => setDocForm({ ...docForm, consultationFee: e.target.value })} /></div>
                <div className="col-12"><textarea rows="2" className="form-control form-control-sm" placeholder="Short Bio" value={docForm.bio} onChange={(e) => setDocForm({ ...docForm, bio: e.target.value })} /></div>
                <div className="col-12 mt-2"><button type="submit" className="btn mc-btn-primary btn-sm w-100">Register Doctor</button></div>
              </form>
            </div>
          </div>
          <div className="col-lg-7">
            <div className="mc-card p-3">
              <h5 className="fw-bold mb-3">Registered Doctors</h5>
              <div className="table-responsive">
                <table className="table table-sm align-middle small mb-0">
                  <thead className="table-light">
                    <tr><th>Name</th><th>Specialization</th><th>License</th><th>Fee</th></tr>
                  </thead>
                  <tbody>
                    {doctors.map((d) => (
                      <tr key={d.id}>
                        <td className="fw-semibold">{d.fullName}</td>
                        <td>{d.specializationName}</td>
                        <td>{d.licenseNumber}</td>
                        <td>₹{d.consultationFee}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        </div>
      )}

      {tab === 'patients' && (
        <div className="mc-card p-3">
          <h5 className="fw-bold mb-3">Registered Patients</h5>
          <div className="table-responsive">
            <table className="table table-sm align-middle small mb-0">
              <thead className="table-light">
                <tr><th>Name</th><th>Email</th><th>Phone</th><th>Blood Group</th><th>Allergies</th></tr>
              </thead>
              <tbody>
                {patients.map((p) => (
                  <tr key={p.id}>
                    <td className="fw-semibold">{p.fullName}</td>
                    <td>{p.email}</td>
                    <td>{p.phone || '-'}</td>
                    <td>{p.bloodGroup || '-'}</td>
                    <td>{p.allergies || 'None'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {tab === 'specializations' && (
        <div className="row g-4">
          <div className="col-md-4">
            <div className="mc-card p-3">
              <h5 className="fw-bold mb-3">Add Specialization</h5>
              <form onSubmit={handleAddSpec}>
                <input className="form-control form-control-sm mb-2" placeholder="Name (e.g. Oncology)" required value={specForm.name} onChange={(e) => setSpecForm({ ...specForm, name: e.target.value })} />
                <textarea rows="2" className="form-control form-control-sm mb-2" placeholder="Description" value={specForm.description} onChange={(e) => setSpecForm({ ...specForm, description: e.target.value })} />
                <button type="submit" className="btn mc-btn-primary btn-sm w-100">Add Department</button>
              </form>
            </div>
          </div>
          <div className="col-md-8">
            <div className="mc-card p-3">
              <h5 className="fw-bold mb-3">Departments</h5>
              {specializations.map((s) => (
                <div key={s.id} className="py-2 border-bottom d-flex justify-content-between">
                  <div>
                    <div className="fw-semibold">{s.name}</div>
                    <small className="text-muted">{s.description}</small>
                  </div>
                  <span className={`badge ${s.active ? 'bg-success-subtle text-success' : 'bg-secondary'}`}>
                    {s.active ? 'Active' : 'Inactive'}
                  </span>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {tab === 'users' && (
        <div className="mc-card p-3">
          <h5 className="fw-bold mb-3">System Users</h5>
          <div className="table-responsive">
            <table className="table table-sm align-middle small mb-0">
              <thead className="table-light">
                <tr><th>Name</th><th>Email</th><th>Role</th><th>Status</th><th>Action</th></tr>
              </thead>
              <tbody>
                {users.map((u) => (
                  <tr key={u.id}>
                    <td className="fw-semibold">{u.fullName}</td>
                    <td>{u.email}</td>
                    <td><span className="badge bg-light text-dark border">{u.role}</span></td>
                    <td>
                      <span className={`badge ${u.active ? 'bg-success-subtle text-success' : 'bg-danger-subtle text-danger'}`}>
                        {u.active ? 'Active' : 'Disabled'}
                      </span>
                    </td>
                    <td>
                      <button className="btn btn-sm btn-outline-secondary" onClick={() => toggleUserActive(u.id)}>
                        {u.active ? 'Disable' : 'Enable'}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </DashboardLayout>
  );
}
