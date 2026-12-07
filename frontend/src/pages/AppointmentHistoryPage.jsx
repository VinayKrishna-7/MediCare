import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api from '../api/axiosClient';
import DashboardLayout from '../components/DashboardLayout';
import PaginationBar from '../components/PaginationBar';
import StatusBadge from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';

export default function AppointmentHistoryPage() {
  const { user } = useAuth();
  const [appointments, setAppointments] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [feedback, setFeedback] = useState('');
  const [error, setError] = useState('');

  // Reschedule modal state
  const [rescheduleTarget, setRescheduleTarget] = useState(null);
  const [newDate, setNewDate] = useState('');
  const [newTime, setNewTime] = useState('');
  const [availableSlots, setAvailableSlots] = useState([]);

  const loadAppointments = () => {
    const params = new URLSearchParams({ page, size: 8 });
    if (statusFilter) params.append('status', statusFilter);
    api.get(`/appointments?${params.toString()}`).then((res) => {
      setAppointments(res.data.content || []);
      setTotalPages(res.data.totalPages || 0);
    });
  };

  useEffect(() => {
    loadAppointments();
  }, [statusFilter, page]);

  useEffect(() => {
    if (rescheduleTarget && newDate) {
      api.get(`/doctors/${rescheduleTarget.doctorId}/slots?date=${newDate}`)
        .then((res) => setAvailableSlots(res.data.availableSlots || []))
        .catch(() => setAvailableSlots([]));
    }
  }, [rescheduleTarget, newDate]);

  const handleCancel = async (id) => {
    const reason = window.prompt('Reason for cancellation (optional):', 'Schedule conflict');
    if (reason === null) return;
    setError('');
    try {
      await api.put(`/appointments/${id}/cancel`, { cancellationReason: reason });
      setFeedback('Appointment cancelled.');
      loadAppointments();
    } catch (err) {
      setError(err.response?.data?.message || 'Could not cancel appointment');
    }
  };

  const handleRescheduleSubmit = async (e) => {
    e.preventDefault();
    if (!newTime) {
      setError('Select an available slot');
      return;
    }
    setError('');
    try {
      await api.put(`/appointments/${rescheduleTarget.id}/reschedule`, {
        appointmentDate: newDate,
        appointmentTime: newTime.length === 5 ? `${newTime}:00` : newTime
      });
      setRescheduleTarget(null);
      setFeedback('Appointment rescheduled successfully.');
      loadAppointments();
    } catch (err) {
      setError(err.response?.data?.message || 'Reschedule failed');
    }
  };

  const handleStatusUpdate = async (id, status) => {
    await api.patch(`/appointments/${id}/status`, { status });
    setFeedback(`Status updated to ${status}`);
    loadAppointments();
  };

  return (
    <DashboardLayout
      title="Appointment History"
      subtitle="Track, reschedule, or cancel consultations"
      actions={
        user?.role !== 'DOCTOR' && (
          <Link to="/appointments/book" className="btn mc-btn-primary">
            <i className="bi bi-calendar-plus me-2" />
            New Appointment
          </Link>
        )
      }
    >
      {feedback && <div className="alert alert-success py-2 small">{feedback}</div>}
      {error && <div className="alert alert-danger py-2 small">{error}</div>}

      <div className="mc-card p-3 mb-4 d-flex flex-wrap gap-2 align-items-center justify-content-between">
        <div className="d-flex gap-2 align-items-center">
          <label className="small fw-medium text-muted mb-0">Filter Status:</label>
          <select
            className="form-select form-select-sm"
            style={{ width: 180 }}
            value={statusFilter}
            onChange={(e) => {
              setStatusFilter(e.target.value);
              setPage(0);
            }}
          >
            <option value="">All Statuses</option>
            {['CONFIRMED', 'RESCHEDULED', 'COMPLETED', 'CANCELLED', 'NO_SHOW'].map((st) => (
              <option key={st} value={st}>{st}</option>
            ))}
          </select>
        </div>
      </div>

      <div className="mc-card p-3">
        <div className="table-responsive">
          <table className="table table-hover align-middle small mb-0">
            <thead className="table-light">
              <tr>
                <th>Code</th>
                <th>Patient</th>
                <th>Doctor</th>
                <th>Date & Time</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {appointments.map((apt) => (
                <tr key={apt.id}>
                  <td className="fw-semibold">{apt.appointmentCode}</td>
                  <td>{apt.patientName}</td>
                  <td>
                    <div>{apt.doctorName}</div>
                    <small className="text-muted">{apt.specializationName}</small>
                  </td>
                  <td>{apt.appointmentDate} • {apt.appointmentTime?.slice(0, 5)}</td>
                  <td><StatusBadge status={apt.status} /></td>
                  <td>
                    <div className="d-flex flex-wrap gap-1">
                      {apt.status !== 'CANCELLED' && apt.status !== 'COMPLETED' && (
                        <>
                          <button
                            className="btn btn-sm btn-outline-primary"
                            onClick={() => {
                              setRescheduleTarget(apt);
                              setNewDate(apt.appointmentDate);
                              setNewTime('');
                            }}
                          >
                            Reschedule
                          </button>
                          <button className="btn btn-sm btn-outline-danger" onClick={() => handleCancel(apt.id)}>
                            Cancel
                          </button>
                        </>
                      )}
                      {(user?.role === 'DOCTOR' || user?.role === 'ADMIN') && apt.status !== 'COMPLETED' && apt.status !== 'CANCELLED' && (
                        <button className="btn btn-sm btn-outline-success" onClick={() => handleStatusUpdate(apt.id, 'COMPLETED')}>
                          Complete
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
              {appointments.length === 0 && (
                <tr><td colSpan="6" className="text-center text-muted py-4">No appointments found.</td></tr>
              )}
            </tbody>
          </table>
        </div>
        <PaginationBar page={page} totalPages={totalPages} onPageChange={setPage} />
      </div>

      {rescheduleTarget && (
        <div className="modal show d-block" style={{ backgroundColor: 'rgba(15,23,42,0.5)' }}>
          <div className="modal-dialog modal-dialog-centered">
            <div className="modal-content p-3">
              <div className="modal-header border-0">
                <h5 className="modal-title fw-bold">Reschedule {rescheduleTarget.appointmentCode}</h5>
                <button type="button" className="btn-close" onClick={() => setRescheduleTarget(null)} />
              </div>
              <form onSubmit={handleRescheduleSubmit}>
                <div className="modal-body">
                  <label className="form-label small fw-medium">New Date</label>
                  <input
                    type="date"
                    className="form-control mb-3"
                    min={new Date().toISOString().split('T')[0]}
                    value={newDate}
                    onChange={(e) => {
                      setNewDate(e.target.value);
                      setNewTime('');
                    }}
                    required
                  />
                  <label className="form-label small fw-medium">Available Slots</label>
                  <div className="d-flex flex-wrap gap-2">
                    {availableSlots.length > 0 ? (
                      availableSlots.map((slot) => {
                        const hhmm = slot.slice(0, 5);
                        return (
                          <button
                            key={slot}
                            type="button"
                            onClick={() => setNewTime(hhmm)}
                            className={`btn btn-sm ${newTime === hhmm ? 'mc-btn-primary' : 'btn-outline-secondary'}`}
                          >
                            {hhmm}
                          </button>
                        );
                      })
                    ) : (
                      <small className="text-muted">No open slots on selected date.</small>
                    )}
                  </div>
                </div>
                <div className="modal-footer border-0">
                  <button type="button" className="btn btn-light" onClick={() => setRescheduleTarget(null)}>Close</button>
                  <button type="submit" className="btn mc-btn-primary">Confirm Reschedule</button>
                </div>
              </form>
            </div>
          </div>
        </div>
      )}
    </DashboardLayout>
  );
}
