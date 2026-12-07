import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api from '../api/axiosClient';
import DashboardLayout from '../components/DashboardLayout';
import StatusBadge from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';

export default function PatientDashboard() {
  const { user } = useAuth();
  const [appointments, setAppointments] = useState([]);
  const [prescriptions, setPrescriptions] = useState([]);
  const [bills, setBills] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([
      api.get('/appointments?size=5'),
      api.get('/prescriptions?size=5'),
      api.get('/bills?size=5')
    ])
      .then(([aptRes, rxRes, billRes]) => {
        setAppointments(aptRes.data.content || []);
        setPrescriptions(rxRes.data.content || []);
        setBills(billRes.data.content || []);
      })
      .finally(() => setLoading(false));
  }, []);

  const unpaidTotal = bills
    .filter((b) => b.status !== 'PAID')
    .reduce((sum, b) => sum + Number(b.balanceAmount || 0), 0);

  const upcomingCount = appointments.filter((a) => a.status === 'CONFIRMED' || a.status === 'RESCHEDULED').length;

  return (
    <DashboardLayout
      title={`Welcome back, ${user?.fullName}`}
      subtitle="Your upcoming appointments, digital prescriptions, and hospital bills"
      actions={
        <Link to="/appointments/book" className="btn mc-btn-primary">
          <i className="bi bi-calendar-plus me-2" />
          Book Appointment
        </Link>
      }
    >
      <div className="row g-3 mb-4">
        <div className="col-md-4">
          <div className="mc-card mc-stat-card p-3">
            <div className="text-muted small">Active Appointments</div>
            <div className="fs-3 fw-bold">{upcomingCount}</div>
          </div>
        </div>
        <div className="col-md-4">
          <div className="mc-card mc-stat-card p-3">
            <div className="text-muted small">Prescriptions Issued</div>
            <div className="fs-3 fw-bold">{prescriptions.length}</div>
          </div>
        </div>
        <div className="col-md-4">
          <div className="mc-card mc-stat-card p-3">
            <div className="text-muted small">Outstanding Balance</div>
            <div className="fs-3 fw-bold text-danger">₹{unpaidTotal.toFixed(2)}</div>
          </div>
        </div>
      </div>

      {loading ? (
        <div className="text-center py-5 text-muted">Loading your health overview...</div>
      ) : (
        <div className="row g-4">
          <div className="col-lg-7">
            <div className="mc-card p-3 h-100">
              <div className="d-flex justify-content-between align-items-center mb-3">
                <h5 className="fw-bold mb-0">Recent Appointments</h5>
                <Link to="/appointments" className="btn btn-sm btn-outline-secondary">View All</Link>
              </div>
              {appointments.length === 0 ? (
                <p className="text-muted small">No appointments yet. Book your first consultation.</p>
              ) : (
                <div className="table-responsive">
                  <table className="table table-hover align-middle small mb-0">
                    <thead className="table-light">
                      <tr>
                        <th>Code</th>
                        <th>Doctor</th>
                        <th>Date & Time</th>
                        <th>Status</th>
                      </tr>
                    </thead>
                    <tbody>
                      {appointments.map((apt) => (
                        <tr key={apt.id}>
                          <td className="fw-semibold">{apt.appointmentCode}</td>
                          <td>
                            <div>{apt.doctorName}</div>
                            <small className="text-muted">{apt.specializationName}</small>
                          </td>
                          <td>{apt.appointmentDate} • {apt.appointmentTime?.slice(0, 5)}</td>
                          <td><StatusBadge status={apt.status} /></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          </div>

          <div className="col-lg-5">
            <div className="mc-card p-3 mb-4">
              <div className="d-flex justify-content-between align-items-center mb-2">
                <h5 className="fw-bold mb-0">Recent Bills</h5>
                <Link to="/billing" className="btn btn-sm btn-outline-secondary">Pay / View</Link>
              </div>
              {bills.length === 0 ? (
                <p className="text-muted small mb-0">No bills recorded yet.</p>
              ) : (
                bills.slice(0, 3).map((b) => (
                  <div key={b.id} className="d-flex justify-content-between align-items-center py-2 border-bottom">
                    <div>
                      <div className="fw-semibold small">{b.billNumber}</div>
                      <small className="text-muted">{b.doctorName}</small>
                    </div>
                    <div className="text-end">
                      <div className="fw-bold small">₹{b.totalAmount}</div>
                      <StatusBadge status={b.status} />
                    </div>
                  </div>
                ))
              )}
            </div>

            <div className="mc-card p-3">
              <div className="d-flex justify-content-between align-items-center mb-2">
                <h5 className="fw-bold mb-0">Latest Prescriptions</h5>
                <Link to="/prescriptions" className="btn btn-sm btn-outline-secondary">View All</Link>
              </div>
              {prescriptions.length === 0 ? (
                <p className="text-muted small mb-0">No prescriptions issued yet.</p>
              ) : (
                prescriptions.slice(0, 3).map((rx) => (
                  <div key={rx.id} className="py-2 border-bottom">
                    <div className="fw-semibold small">{rx.diagnosis}</div>
                    <small className="text-muted">{rx.doctorName} • {rx.medicines?.length || 0} medicines</small>
                  </div>
                ))
              )}
            </div>
          </div>
        </div>
      )}
    </DashboardLayout>
  );
}
