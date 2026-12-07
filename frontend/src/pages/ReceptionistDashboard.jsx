import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api from '../api/axiosClient';
import DashboardLayout from '../components/DashboardLayout';
import StatusBadge from '../components/StatusBadge';

export default function ReceptionistDashboard() {
  const [stats, setStats] = useState(null);
  const [appointments, setAppointments] = useState([]);
  const [patients, setPatients] = useState([]);
  const [notice, setNotice] = useState('');

  const loadData = async () => {
    const [statsRes, aptRes, patRes] = await Promise.all([
      api.get('/admin/stats'),
      api.get('/appointments?size=8'),
      api.get('/patients?size=8')
    ]);
    setStats(statsRes.data);
    setAppointments(aptRes.data.content || []);
    setPatients(patRes.data.content || []);
  };

  useEffect(() => {
    loadData().catch(() => {});
  }, []);

  const sendReminder = async (id) => {
    await api.post(`/appointments/${id}/reminder`);
    setNotice('Appointment reminder notification sent to patient.');
  };

  return (
    <DashboardLayout
      title="Front Desk & Reception"
      subtitle="Manage walk-in bookings, appointment reminders, and patient billing"
      actions={
        <div className="d-flex gap-2">
          <Link to="/appointments/book" className="btn mc-btn-primary">
            <i className="bi bi-calendar-plus me-2" />
            Book for Patient
          </Link>
          <Link to="/billing" className="btn btn-outline-dark">
            <i className="bi bi-receipt me-2" />
            Billing Desk
          </Link>
        </div>
      }
    >
      {notice && <div className="alert alert-success py-2 small">{notice}</div>}

      {stats && (
        <div className="row g-3 mb-4">
          <div className="col-md-3">
            <div className="mc-card mc-stat-card p-3">
              <div className="text-muted small">Today's Appointments</div>
              <div className="fs-3 fw-bold">{stats.todaysAppointments}</div>
            </div>
          </div>
          <div className="col-md-3">
            <div className="mc-card mc-stat-card p-3">
              <div className="text-muted small">Confirmed Queue</div>
              <div className="fs-3 fw-bold">{stats.confirmedAppointments}</div>
            </div>
          </div>
          <div className="col-md-3">
            <div className="mc-card mc-stat-card p-3">
              <div className="text-muted small">Registered Patients</div>
              <div className="fs-3 fw-bold">{stats.totalPatients}</div>
            </div>
          </div>
          <div className="col-md-3">
            <div className="mc-card mc-stat-card p-3">
              <div className="text-muted small">Pending Dues</div>
              <div className="fs-3 fw-bold text-danger">₹{stats.pendingRevenue}</div>
            </div>
          </div>
        </div>
      )}

      <div className="row g-4">
        <div className="col-lg-8">
          <div className="mc-card p-3">
            <h5 className="fw-bold mb-3">Recent Hospital Appointments</h5>
            <div className="table-responsive">
              <table className="table table-hover align-middle small mb-0">
                <thead className="table-light">
                  <tr>
                    <th>Code</th>
                    <th>Patient</th>
                    <th>Doctor</th>
                    <th>Schedule</th>
                    <th>Status</th>
                    <th>Action</th>
                  </tr>
                </thead>
                <tbody>
                  {appointments.map((apt) => (
                    <tr key={apt.id}>
                      <td className="fw-semibold">{apt.appointmentCode}</td>
                      <td>{apt.patientName}</td>
                      <td>{apt.doctorName}</td>
                      <td>{apt.appointmentDate} {apt.appointmentTime?.slice(0, 5)}</td>
                      <td><StatusBadge status={apt.status} /></td>
                      <td>
                        {apt.status !== 'CANCELLED' && (
                          <button className="btn btn-sm btn-outline-primary" onClick={() => sendReminder(apt.id)}>
                            Remind
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>

        <div className="col-lg-4">
          <div className="mc-card p-3">
            <h5 className="fw-bold mb-3">Patient Directory</h5>
            {patients.map((p) => (
              <div key={p.id} className="py-2 border-bottom small">
                <div className="fw-semibold">{p.fullName}</div>
                <div className="text-muted">{p.email} • {p.bloodGroup || 'N/A'}</div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </DashboardLayout>
  );
}
