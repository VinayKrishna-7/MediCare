import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import api from '../api/axiosClient';
import DashboardLayout from '../components/DashboardLayout';
import { useAuth } from '../context/AuthContext';

export default function DoctorProfilePage() {
  const { id } = useParams();
  const { user } = useAuth();
  const [doctor, setDoctor] = useState(null);
  const [date, setDate] = useState(() => new Date().toISOString().split('T')[0]);
  const [slots, setSlots] = useState({ availableSlots: [], bookedSlots: [] });

  useEffect(() => {
    api.get(`/doctors/${id}`).then((res) => setDoctor(res.data)).catch(() => {});
  }, [id]);

  useEffect(() => {
    if (date) {
      api.get(`/doctors/${id}/slots?date=${date}`).then((res) => setSlots(res.data)).catch(() => {});
    }
  }, [id, date]);

  const body = !doctor ? (
    <div className="text-center py-5 text-muted">Loading doctor profile...</div>
  ) : (
    <div className="row g-4">
      <div className="col-lg-7">
        <div className="mc-card p-4">
          <div className="d-flex justify-content-between align-items-start flex-wrap gap-3 mb-3">
            <div>
              <span className="badge bg-success-subtle text-success mb-2">{doctor.specializationName}</span>
              <h3 className="fw-bold mb-1">{doctor.fullName}</h3>
              <div className="text-muted small">
                {doctor.qualification} • {doctor.experienceYears} years experience • License: {doctor.licenseNumber}
              </div>
            </div>
            <div className="text-end">
              <div className="fs-4 fw-bold text-success">₹{doctor.consultationFee}</div>
              <small className="text-muted">Consultation Fee</small>
            </div>
          </div>

          <p className="text-secondary">{doctor.bio}</p>

          <h6 className="fw-bold mt-4 mb-2">Weekly Consultation Hours</h6>
          <div className="table-responsive">
            <table className="table table-sm small mb-0">
              <thead className="table-light">
                <tr><th>Day</th><th>Hours</th><th>Slot Duration</th></tr>
              </thead>
              <tbody>
                {doctor.availabilities?.map((a) => (
                  <tr key={a.id}>
                    <td className="fw-medium">{a.dayOfWeek}</td>
                    <td>{a.active ? `${a.startTime?.slice(0, 5)} – ${a.endTime?.slice(0, 5)}` : 'Unavailable'}</td>
                    <td>{a.slotDurationMinutes} mins</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>

      <div className="col-lg-5">
        <div className="mc-card p-4">
          <h5 className="fw-bold mb-3">Check Available Slots</h5>
          <label className="form-label small fw-medium">Select Date</label>
          <input
            type="date"
            className="form-control mb-3"
            min={new Date().toISOString().split('T')[0]}
            value={date}
            onChange={(e) => setDate(e.target.value)}
          />

          <div className="d-flex flex-wrap gap-2 mb-4">
            {slots.availableSlots?.length > 0 ? (
              slots.availableSlots.map((slot) => (
                <Link
                  key={slot}
                  to={`/appointments/book?doctorId=${doctor.id}&date=${date}&time=${slot.slice(0, 5)}`}
                  className="btn btn-outline-success btn-sm mc-slot-btn"
                >
                  {slot.slice(0, 5)}
                </Link>
              ))
            ) : (
              <p className="text-muted small mb-0">No open slots on this date.</p>
            )}
          </div>

          <Link to={`/appointments/book?doctorId=${doctor.id}&date=${date}`} className="btn mc-btn-primary w-100">
            Proceed to Book Appointment
          </Link>
        </div>
      </div>
    </div>
  );

  if (user) {
    return (
      <DashboardLayout title="Doctor Profile" subtitle="Consultation schedule and instant booking">
        {body}
      </DashboardLayout>
    );
  }

  return (
    <div className="min-vh-100 bg-light">
      <nav className="navbar bg-white border-bottom py-3 mb-4">
        <div className="container">
          <Link to="/" className="navbar-brand fw-bold">MediCare</Link>
          <Link to="/doctors" className="btn btn-outline-secondary btn-sm">All Doctors</Link>
        </div>
      </nav>
      <div className="container pb-5">{body}</div>
    </div>
  );
}
