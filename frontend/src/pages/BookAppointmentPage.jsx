import { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import api from '../api/axiosClient';
import DashboardLayout from '../components/DashboardLayout';
import { useAuth } from '../context/AuthContext';

export default function BookAppointmentPage() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();

  const [doctors, setDoctors] = useState([]);
  const [patients, setPatients] = useState([]);
  const [doctorId, setDoctorId] = useState(searchParams.get('doctorId') || '');
  const [patientId, setPatientId] = useState('');
  const [date, setDate] = useState(searchParams.get('date') || new Date().toISOString().split('T')[0]);
  const [selectedTime, setSelectedTime] = useState(searchParams.get('time') || '');
  const [reason, setReason] = useState('');
  const [slots, setSlots] = useState({ availableSlots: [], bookedSlots: [] });
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const isStaff = user?.role === 'ADMIN' || user?.role === 'RECEPTIONIST';

  useEffect(() => {
    api.get('/doctors?size=50').then((res) => {
      const list = res.data.content || [];
      setDoctors(list);
      if (!doctorId && list.length > 0) {
        setDoctorId(String(list[0].id));
      }
    });

    if (isStaff) {
      api.get('/patients?size=50').then((res) => {
        const list = res.data.content || [];
        setPatients(list);
        if (list.length > 0) setPatientId(String(list[0].id));
      });
    }
  }, [isStaff]);

  useEffect(() => {
    if (doctorId && date) {
      api.get(`/doctors/${doctorId}/slots?date=${date}`)
        .then((res) => setSlots(res.data))
        .catch(() => setSlots({ availableSlots: [], bookedSlots: [] }));
    }
  }, [doctorId, date]);

  const handleBook = async (e) => {
    e.preventDefault();
    if (!selectedTime) {
      setError('Please select an available time slot');
      return;
    }
    setError('');
    setSubmitting(true);
    try {
      await api.post('/appointments', {
        doctorId: Number(doctorId),
        patientId: isStaff ? Number(patientId) : undefined,
        appointmentDate: date,
        appointmentTime: selectedTime.length === 5 ? `${selectedTime}:00` : selectedTime,
        reason
      });
      navigate('/appointments');
    } catch (err) {
      setError(err.response?.data?.message || 'Booking failed. Please pick another slot.');
    } finally {
      setSubmitting(false);
    }
  };

  const selectedDoctor = doctors.find((d) => String(d.id) === String(doctorId));

  return (
    <DashboardLayout
      title="Book Appointment"
      subtitle="Select a doctor, date, and available time slot"
    >
      <div className="row g-4">
        <div className="col-lg-8">
          <div className="mc-card p-4">
            {error && <div className="alert alert-danger py-2 small">{error}</div>}
            <form onSubmit={handleBook}>
              {isStaff && (
                <div className="mb-3">
                  <label className="form-label fw-medium small">Select Patient *</label>
                  <select className="form-select" required value={patientId} onChange={(e) => setPatientId(e.target.value)}>
                    {patients.map((p) => (
                      <option key={p.id} value={p.id}>{p.fullName} ({p.email})</option>
                    ))}
                  </select>
                </div>
              )}

              <div className="row g-3 mb-3">
                <div className="col-md-7">
                  <label className="form-label fw-medium small">Select Doctor *</label>
                  <select
                    className="form-select"
                    required
                    value={doctorId}
                    onChange={(e) => {
                      setDoctorId(e.target.value);
                      setSelectedTime('');
                    }}
                  >
                    {doctors.map((d) => (
                      <option key={d.id} value={d.id}>
                        {d.fullName} — {d.specializationName} (₹{d.consultationFee})
                      </option>
                    ))}
                  </select>
                </div>
                <div className="col-md-5">
                  <label className="form-label fw-medium small">Appointment Date *</label>
                  <input
                    type="date"
                    className="form-control"
                    required
                    min={new Date().toISOString().split('T')[0]}
                    value={date}
                    onChange={(e) => {
                      setDate(e.target.value);
                      setSelectedTime('');
                    }}
                  />
                </div>
              </div>

              <div className="mb-3">
                <label className="form-label fw-medium small d-block">Available Time Slots *</label>
                {slots.availableSlots?.length === 0 ? (
                  <div className="alert alert-warning py-2 small mb-0">
                    No open slots available on this date. Try another weekday.
                  </div>
                ) : (
                  <div className="d-flex flex-wrap gap-2">
                    {slots.availableSlots.map((slot) => {
                      const hhmm = slot.slice(0, 5);
                      const isSelected = selectedTime.slice(0, 5) === hhmm;
                      return (
                        <button
                          key={slot}
                          type="button"
                          onClick={() => setSelectedTime(hhmm)}
                          className={`btn btn-sm mc-slot-btn ${isSelected ? 'mc-btn-primary' : 'btn-outline-secondary'}`}
                        >
                          {hhmm}
                        </button>
                      );
                    })}
                    {slots.bookedSlots?.map((slot) => (
                      <button key={slot} type="button" disabled className="btn btn-sm btn-light text-muted mc-slot-btn text-decoration-line-through">
                        {slot.slice(0, 5)}
                      </button>
                    ))}
                  </div>
                )}
              </div>

              <div className="mb-4">
                <label className="form-label fw-medium small">Reason for Visit / Symptoms</label>
                <textarea
                  rows="3"
                  className="form-control"
                  placeholder="Briefly describe your symptoms or consultation purpose..."
                  value={reason}
                  onChange={(e) => setReason(e.target.value)}
                />
              </div>

              <button type="submit" className="btn mc-btn-primary px-4 py-2 fw-semibold" disabled={submitting}>
                {submitting ? 'Confirming Booking...' : 'Confirm Appointment'}
              </button>
            </form>
          </div>
        </div>

        <div className="col-lg-4">
          {selectedDoctor && (
            <div className="mc-card p-4">
              <h6 className="text-muted text-uppercase small fw-bold mb-3">Booking Summary</h6>
              <div className="fw-bold fs-5">{selectedDoctor.fullName}</div>
              <div className="text-success small fw-medium mb-3">{selectedDoctor.specializationName}</div>
              <div className="d-flex justify-content-between py-2 border-top small">
                <span>Date</span><strong>{date}</strong>
              </div>
              <div className="d-flex justify-content-between py-2 border-top small">
                <span>Time</span><strong>{selectedTime || 'Not selected'}</strong>
              </div>
              <div className="d-flex justify-content-between py-2 border-top small">
                <span>Consultation Fee</span><strong className="text-success">₹{selectedDoctor.consultationFee}</strong>
              </div>
            </div>
          )}
        </div>
      </div>
    </DashboardLayout>
  );
}
