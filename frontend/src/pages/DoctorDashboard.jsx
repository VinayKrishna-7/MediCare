import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api from '../api/axiosClient';
import DashboardLayout from '../components/DashboardLayout';
import StatusBadge from '../components/StatusBadge';

const DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];

export default function DoctorDashboard() {
  const [doctor, setDoctor] = useState(null);
  const [appointments, setAppointments] = useState([]);
  const [availForm, setAvailForm] = useState({
    dayOfWeek: 'MONDAY',
    startTime: '09:00',
    endTime: '17:00',
    slotDurationMinutes: 30,
    active: true
  });
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const loadData = async () => {
    const [docRes, aptRes] = await Promise.all([
      api.get('/doctors/me'),
      api.get('/appointments?size=10')
    ]);
    setDoctor(docRes.data);
    setAppointments(aptRes.data.content || []);
  };

  useEffect(() => {
    loadData().catch(() => {});
  }, []);

  const handleSaveAvailability = async (e) => {
    e.preventDefault();
    setMessage('');
    setError('');
    try {
      await api.put('/doctors/me/availability', {
        ...availForm,
        slotDurationMinutes: Number(availForm.slotDurationMinutes)
      });
      setMessage(`Availability saved for ${availForm.dayOfWeek}`);
      await loadData();
    } catch (err) {
      setError(err.response?.data?.message || 'Could not update availability');
    }
  };

  const handleStatusChange = async (id, status) => {
    try {
      await api.patch(`/appointments/${id}/status`, { status });
      await loadData();
    } catch (err) {
      setError(err.response?.data?.message || 'Status update failed');
    }
  };

  return (
    <DashboardLayout
      title={doctor ? `Welcome, ${doctor.fullName}` : 'Doctor Dashboard'}
      subtitle={doctor ? `${doctor.specializationName} • Fee: ₹${doctor.consultationFee}` : 'Manage appointments, prescriptions, and schedule'}
      actions={
        <Link to="/prescriptions" className="btn mc-btn-primary">
          <i className="bi bi-file-medical me-2" />
          Write Prescription
        </Link>
      }
    >
      {message && <div className="alert alert-success py-2 small">{message}</div>}
      {error && <div className="alert alert-danger py-2 small">{error}</div>}

      <div className="row g-4">
        <div className="col-lg-7">
          <div className="mc-card p-3 h-100">
            <div className="d-flex justify-content-between align-items-center mb-3">
              <h5 className="fw-bold mb-0">Assigned Appointments</h5>
              <Link to="/appointments" className="btn btn-sm btn-outline-secondary">Full Schedule</Link>
            </div>
            <div className="table-responsive">
              <table className="table table-hover align-middle small mb-0">
                <thead className="table-light">
                  <tr>
                    <th>Code</th>
                    <th>Patient</th>
                    <th>Date & Time</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {appointments.map((apt) => (
                    <tr key={apt.id}>
                      <td className="fw-semibold">{apt.appointmentCode}</td>
                      <td>
                        <div>{apt.patientName}</div>
                        <small className="text-muted">{apt.reason || 'Consultation'}</small>
                      </td>
                      <td>{apt.appointmentDate} • {apt.appointmentTime?.slice(0, 5)}</td>
                      <td><StatusBadge status={apt.status} /></td>
                      <td>
                        {apt.status !== 'COMPLETED' && apt.status !== 'CANCELLED' && (
                          <button
                            className="btn btn-sm btn-outline-success me-1"
                            onClick={() => handleStatusChange(apt.id, 'COMPLETED')}
                          >
                            Complete
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                  {appointments.length === 0 && (
                    <tr><td colSpan="5" className="text-center text-muted py-3">No appointments assigned yet.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </div>

        <div className="col-lg-5">
          <div className="mc-card p-3 mb-4">
            <h5 className="fw-bold mb-3">Configure Weekly Availability</h5>
            <form onSubmit={handleSaveAvailability} className="row g-2">
              <div className="col-12">
                <label className="form-label small fw-medium">Day of Week</label>
                <select
                  className="form-select form-select-sm"
                  value={availForm.dayOfWeek}
                  onChange={(e) => setAvailForm({ ...availForm, dayOfWeek: e.target.value })}
                >
                  {DAYS.map((d) => <option key={d} value={d}>{d}</option>)}
                </select>
              </div>
              <div className="col-6">
                <label className="form-label small fw-medium">Start Time</label>
                <input
                  type="time"
                  className="form-control form-control-sm"
                  value={availForm.startTime}
                  onChange={(e) => setAvailForm({ ...availForm, startTime: e.target.value })}
                  required
                />
              </div>
              <div className="col-6">
                <label className="form-label small fw-medium">End Time</label>
                <input
                  type="time"
                  className="form-control form-control-sm"
                  value={availForm.endTime}
                  onChange={(e) => setAvailForm({ ...availForm, endTime: e.target.value })}
                  required
                />
              </div>
              <div className="col-6">
                <label className="form-label small fw-medium">Slot Minutes</label>
                <input
                  type="number"
                  min="10"
                  step="5"
                  className="form-control form-control-sm"
                  value={availForm.slotDurationMinutes}
                  onChange={(e) => setAvailForm({ ...availForm, slotDurationMinutes: e.target.value })}
                  required
                />
              </div>
              <div className="col-6 d-flex align-items-end">
                <div className="form-check mb-1">
                  <input
                    id="availActive"
                    type="checkbox"
                    className="form-check-input"
                    checked={availForm.active}
                    onChange={(e) => setAvailForm({ ...availForm, active: e.target.checked })}
                  />
                  <label htmlFor="availActive" className="form-check-label small">Active Day</label>
                </div>
              </div>
              <div className="col-12 mt-2">
                <button type="submit" className="btn mc-btn-primary btn-sm w-100">Save Availability</button>
              </div>
            </form>
          </div>

          <div className="mc-card p-3">
            <h6 className="fw-bold mb-2">Current Weekly Schedule</h6>
            {doctor?.availabilities?.map((a) => (
              <div key={a.id} className="d-flex justify-content-between small py-1 border-bottom">
                <span className="fw-medium">{a.dayOfWeek}</span>
                <span className={a.active ? 'text-success' : 'text-muted'}>
                  {a.active ? `${a.startTime?.slice(0, 5)} - ${a.endTime?.slice(0, 5)} (${a.slotDurationMinutes}m)` : 'Off'}
                </span>
              </div>
            ))}
          </div>
        </div>
      </div>
    </DashboardLayout>
  );
}
