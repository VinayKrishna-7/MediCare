import { useEffect, useState } from 'react';
import api from '../api/axiosClient';
import DashboardLayout from '../components/DashboardLayout';
import { useAuth } from '../context/AuthContext';

export default function ProfilePage() {
  const { user } = useAuth();
  const [patientForm, setPatientForm] = useState(null);
  const [doctorProfile, setDoctorProfile] = useState(null);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    if (user?.role === 'PATIENT') {
      api.get('/patients/me').then((res) => setPatientForm(res.data)).catch(() => {});
    } else if (user?.role === 'DOCTOR') {
      api.get('/doctors/me').then((res) => setDoctorProfile(res.data)).catch(() => {});
    }
  }, [user]);

  const handlePatientSave = async (e) => {
    e.preventDefault();
    setMessage('');
    setError('');
    try {
      await api.put('/patients/me', patientForm);
      setMessage('Medical profile updated successfully.');
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to update profile');
    }
  };

  return (
    <DashboardLayout title="My Profile" subtitle="Account details and medical information">
      {message && <div className="alert alert-success py-2 small">{message}</div>}
      {error && <div className="alert alert-danger py-2 small">{error}</div>}

      {user?.role === 'PATIENT' && patientForm ? (
        <div className="mc-card p-4" style={{ maxWidth: 720 }}>
          <h5 className="fw-bold mb-3">Patient Medical Profile</h5>
          <form onSubmit={handlePatientSave} className="row g-3">
            <div className="col-md-6">
              <label className="form-label small fw-medium">Full Name</label>
              <input className="form-control" required value={patientForm.fullName || ''} onChange={(e) => setPatientForm({ ...patientForm, fullName: e.target.value })} />
            </div>
            <div className="col-md-6">
              <label className="form-label small fw-medium">Phone</label>
              <input className="form-control" value={patientForm.phone || ''} onChange={(e) => setPatientForm({ ...patientForm, phone: e.target.value })} />
            </div>
            <div className="col-md-4">
              <label className="form-label small fw-medium">Date of Birth</label>
              <input type="date" className="form-control" value={patientForm.dateOfBirth || ''} onChange={(e) => setPatientForm({ ...patientForm, dateOfBirth: e.target.value })} />
            </div>
            <div className="col-md-4">
              <label className="form-label small fw-medium">Gender</label>
              <input className="form-control" value={patientForm.gender || ''} onChange={(e) => setPatientForm({ ...patientForm, gender: e.target.value })} />
            </div>
            <div className="col-md-4">
              <label className="form-label small fw-medium">Blood Group</label>
              <input className="form-control" value={patientForm.bloodGroup || ''} onChange={(e) => setPatientForm({ ...patientForm, bloodGroup: e.target.value })} />
            </div>
            <div className="col-12">
              <label className="form-label small fw-medium">Address</label>
              <input className="form-control" value={patientForm.address || ''} onChange={(e) => setPatientForm({ ...patientForm, address: e.target.value })} />
            </div>
            <div className="col-md-6">
              <label className="form-label small fw-medium">Allergies</label>
              <input className="form-control" value={patientForm.allergies || ''} onChange={(e) => setPatientForm({ ...patientForm, allergies: e.target.value })} />
            </div>
            <div className="col-md-6">
              <label className="form-label small fw-medium">Emergency Contact Phone</label>
              <input className="form-control" value={patientForm.emergencyContactPhone || ''} onChange={(e) => setPatientForm({ ...patientForm, emergencyContactPhone: e.target.value })} />
            </div>
            <div className="col-12">
              <label className="form-label small fw-medium">Medical History</label>
              <textarea rows="3" className="form-control" value={patientForm.medicalHistory || ''} onChange={(e) => setPatientForm({ ...patientForm, medicalHistory: e.target.value })} />
            </div>
            <div className="col-12">
              <button type="submit" className="btn mc-btn-primary">Save Changes</button>
            </div>
          </form>
        </div>
      ) : user?.role === 'DOCTOR' && doctorProfile ? (
        <div className="mc-card p-4" style={{ maxWidth: 640 }}>
          <h5 className="fw-bold mb-3">{doctorProfile.fullName}</h5>
          <p className="mb-1"><strong>Specialization:</strong> {doctorProfile.specializationName}</p>
          <p className="mb-1"><strong>Qualification:</strong> {doctorProfile.qualification}</p>
          <p className="mb-1"><strong>License:</strong> {doctorProfile.licenseNumber}</p>
          <p className="mb-1"><strong>Experience:</strong> {doctorProfile.experienceYears} years</p>
          <p className="mb-1"><strong>Consultation Fee:</strong> ₹{doctorProfile.consultationFee}</p>
          <p className="text-muted mt-2 mb-0">{doctorProfile.bio}</p>
        </div>
      ) : (
        <div className="mc-card p-4" style={{ maxWidth: 520 }}>
          <h5 className="fw-bold mb-3">Account Summary</h5>
          <p className="mb-1"><strong>Name:</strong> {user?.fullName}</p>
          <p className="mb-1"><strong>Email:</strong> {user?.email}</p>
          <p className="mb-0"><strong>Role:</strong> {user?.role}</p>
        </div>
      )}
    </DashboardLayout>
  );
}
