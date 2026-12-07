import { useEffect, useState } from 'react';
import api from '../api/axiosClient';
import DashboardLayout from '../components/DashboardLayout';
import PaginationBar from '../components/PaginationBar';
import { useAuth } from '../context/AuthContext';

const EMPTY_MED = { medicineName: '', dosage: '', frequency: '', durationDays: 5, instructions: '' };

export default function PrescriptionsPage() {
  const { user } = useAuth();
  const [prescriptions, setPrescriptions] = useState([]);
  const [appointments, setAppointments] = useState([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [feedback, setFeedback] = useState('');
  const [error, setError] = useState('');

  const [form, setForm] = useState({
    appointmentId: '',
    diagnosis: '',
    clinicalNotes: '',
    followUpDate: '',
    medicines: [{ ...EMPTY_MED }]
  });

  const canCreate = user?.role === 'DOCTOR' || user?.role === 'ADMIN';

  const loadData = () => {
    api.get(`/prescriptions?page=${page}&size=6`).then((res) => {
      setPrescriptions(res.data.content || []);
      setTotalPages(res.data.totalPages || 0);
    });
    if (canCreate) {
      api.get('/appointments?size=50').then((res) => {
        const eligible = (res.data.content || []).filter((a) => !a.hasPrescription && a.status !== 'CANCELLED');
        setAppointments(eligible);
        if (eligible.length > 0 && !form.appointmentId) {
          setForm((prev) => ({ ...prev, appointmentId: String(eligible[0].id) }));
        }
      });
    }
  };

  useEffect(() => {
    loadData();
  }, [page]);

  const updateMedicine = (idx, field, val) => {
    const next = [...form.medicines];
    next[idx] = { ...next[idx], [field]: val };
    setForm({ ...form, medicines: next });
  };

  const addMedicineRow = () => {
    setForm({ ...form, medicines: [...form.medicines, { ...EMPTY_MED }] });
  };

  const removeMedicineRow = (idx) => {
    if (form.medicines.length === 1) return;
    setForm({ ...form, medicines: form.medicines.filter((_, i) => i !== idx) });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setFeedback('');
    try {
      await api.post('/prescriptions', {
        appointmentId: Number(form.appointmentId),
        diagnosis: form.diagnosis,
        clinicalNotes: form.clinicalNotes,
        followUpDate: form.followUpDate || null,
        medicines: form.medicines.map((m) => ({
          ...m,
          durationDays: Number(m.durationDays)
        }))
      });
      setFeedback('Prescription created and patient notified.');
      setForm({
        appointmentId: '',
        diagnosis: '',
        clinicalNotes: '',
        followUpDate: '',
        medicines: [{ ...EMPTY_MED }]
      });
      loadData();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to create prescription');
    }
  };

  return (
    <DashboardLayout
      title="Prescriptions"
      subtitle="Digital medical prescriptions, dosage schedules, and history"
      actions={
        <button className="btn btn-outline-dark btn-sm no-print" onClick={() => window.print()}>
          <i className="bi bi-printer me-2" />
          Print View
        </button>
      }
    >
      {feedback && <div className="alert alert-success py-2 small">{feedback}</div>}
      {error && <div className="alert alert-danger py-2 small">{error}</div>}

      {canCreate && (
        <div className="mc-card p-4 mb-4 no-print">
          <h5 className="fw-bold mb-3">Issue New Prescription</h5>
          {appointments.length === 0 ? (
            <p className="text-muted small mb-0">No active appointments awaiting prescription.</p>
          ) : (
            <form onSubmit={handleSubmit}>
              <div className="row g-3 mb-3">
                <div className="col-md-5">
                  <label className="form-label small fw-medium">Appointment *</label>
                  <select className="form-select form-select-sm" required value={form.appointmentId} onChange={(e) => setForm({ ...form, appointmentId: e.target.value })}>
                    {appointments.map((a) => (
                      <option key={a.id} value={a.id}>
                        {a.appointmentCode} — {a.patientName} ({a.appointmentDate})
                      </option>
                    ))}
                  </select>
                </div>
                <div className="col-md-5">
                  <label className="form-label small fw-medium">Diagnosis *</label>
                  <input className="form-control form-control-sm" required value={form.diagnosis} onChange={(e) => setForm({ ...form, diagnosis: e.target.value })} placeholder="Primary diagnosis" />
                </div>
                <div className="col-md-2">
                  <label className="form-label small fw-medium">Follow-up</label>
                  <input type="date" className="form-control form-control-sm" value={form.followUpDate} onChange={(e) => setForm({ ...form, followUpDate: e.target.value })} />
                </div>
                <div className="col-12">
                  <label className="form-label small fw-medium">Clinical Notes</label>
                  <input className="form-control form-control-sm" value={form.clinicalNotes} onChange={(e) => setForm({ ...form, clinicalNotes: e.target.value })} placeholder="Dietary advice, observations, lab follow-up..." />
                </div>
              </div>

              <div className="d-flex justify-content-between align-items-center mb-2">
                <span className="small fw-bold">Medicines</span>
                <button type="button" className="btn btn-sm btn-outline-primary" onClick={addMedicineRow}>
                  + Add Medicine
                </button>
              </div>
              {form.medicines.map((med, idx) => (
                <div className="row g-2 mb-2 align-items-center" key={idx}>
                  <div className="col-md-3"><input className="form-control form-control-sm" placeholder="Medicine name" required value={med.medicineName} onChange={(e) => updateMedicine(idx, 'medicineName', e.target.value)} /></div>
                  <div className="col-md-2"><input className="form-control form-control-sm" placeholder="Dosage (e.g. 500mg)" required value={med.dosage} onChange={(e) => updateMedicine(idx, 'dosage', e.target.value)} /></div>
                  <div className="col-md-2"><input className="form-control form-control-sm" placeholder="Frequency (1-0-1)" required value={med.frequency} onChange={(e) => updateMedicine(idx, 'frequency', e.target.value)} /></div>
                  <div className="col-md-2"><input type="number" min="1" className="form-control form-control-sm" placeholder="Days" required value={med.durationDays} onChange={(e) => updateMedicine(idx, 'durationDays', e.target.value)} /></div>
                  <div className="col-md-2"><input className="form-control form-control-sm" placeholder="Instructions" value={med.instructions} onChange={(e) => updateMedicine(idx, 'instructions', e.target.value)} /></div>
                  <div className="col-md-1">
                    <button type="button" className="btn btn-sm btn-outline-danger w-100" onClick={() => removeMedicineRow(idx)}>×</button>
                  </div>
                </div>
              ))}
              <button type="submit" className="btn mc-btn-primary btn-sm mt-3 px-4">Issue Prescription</button>
            </form>
          )}
        </div>
      )}

      <div className="row g-4">
        {prescriptions.map((rx) => (
          <div className="col-lg-6" key={rx.id}>
            <div className="mc-card p-4 h-100">
              <div className="d-flex justify-content-between align-items-start mb-2">
                <div>
                  <span className="badge bg-info-subtle text-info-emphasis mb-1">{rx.appointmentCode}</span>
                  <h5 className="fw-bold mb-0">{rx.diagnosis}</h5>
                  <small className="text-muted">Patient: {rx.patientName} • {rx.doctorName} ({rx.specializationName})</small>
                </div>
                <small className="text-muted">{rx.createdAt?.slice(0, 10)}</small>
              </div>
              {rx.clinicalNotes && <p className="small text-secondary mb-3">{rx.clinicalNotes}</p>}
              <div className="table-responsive">
                <table className="table table-sm small mb-2">
                  <thead className="table-light">
                    <tr><th>Medicine</th><th>Dosage</th><th>Frequency</th><th>Days</th></tr>
                  </thead>
                  <tbody>
                    {rx.medicines?.map((m) => (
                      <tr key={m.id}>
                        <td className="fw-medium">
                          {m.medicineName}
                          {m.instructions && <div className="text-muted" style={{ fontSize: '0.75rem' }}>{m.instructions}</div>}
                        </td>
                        <td>{m.dosage}</td>
                        <td>{m.frequency}</td>
                        <td>{m.durationDays}d</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              {rx.followUpDate && (
                <div className="small text-success fw-medium">Follow-up recommended on: {rx.followUpDate}</div>
              )}
            </div>
          </div>
        ))}
        {prescriptions.length === 0 && (
          <div className="col-12"><div className="mc-card p-4 text-center text-muted">No prescriptions found.</div></div>
        )}
      </div>

      <PaginationBar page={page} totalPages={totalPages} onPageChange={setPage} />
    </DashboardLayout>
  );
}
