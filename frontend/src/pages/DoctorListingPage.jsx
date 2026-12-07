import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import api from '../api/axiosClient';
import DashboardLayout from '../components/DashboardLayout';
import PaginationBar from '../components/PaginationBar';
import { useAuth } from '../context/AuthContext';

export default function DoctorListingPage() {
  const { user } = useAuth();
  const [searchParams] = useSearchParams();
  const [doctors, setDoctors] = useState([]);
  const [specializations, setSpecializations] = useState([]);
  const [keyword, setKeyword] = useState('');
  const [specializationId, setSpecializationId] = useState(searchParams.get('specializationId') || '');
  const [sortBy, setSortBy] = useState('id');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api.get('/specializations').then((res) => setSpecializations(res.data)).catch(() => {});
  }, []);

  useEffect(() => {
    setLoading(true);
    const params = new URLSearchParams({ page, size: 6, sortBy, sortDir: 'asc' });
    if (keyword.trim()) params.append('keyword', keyword.trim());
    if (specializationId) params.append('specializationId', specializationId);

    api.get(`/doctors?${params.toString()}`)
      .then((res) => {
        setDoctors(res.data.content || []);
        setTotalPages(res.data.totalPages || 0);
      })
      .finally(() => setLoading(false));
  }, [keyword, specializationId, sortBy, page]);

  const content = (
    <>
      <div className="mc-card p-3 mb-4">
        <div className="row g-2 align-items-center">
          <div className="col-md-5">
            <input
              className="form-control"
              placeholder="Search by doctor name, specialization, or qualification..."
              value={keyword}
              onChange={(e) => {
                setKeyword(e.target.value);
                setPage(0);
              }}
            />
          </div>
          <div className="col-md-4">
            <select
              className="form-select"
              value={specializationId}
              onChange={(e) => {
                setSpecializationId(e.target.value);
                setPage(0);
              }}
            >
              <option value="">All Specializations</option>
              {specializations.map((s) => (
                <option key={s.id} value={s.id}>{s.name}</option>
              ))}
            </select>
          </div>
          <div className="col-md-3">
            <select className="form-select" value={sortBy} onChange={(e) => setSortBy(e.target.value)}>
              <option value="id">Sort: Default</option>
              <option value="consultationFee">Sort: Consultation Fee</option>
              <option value="experienceYears">Sort: Experience</option>
            </select>
          </div>
        </div>
      </div>

      {loading ? (
        <div className="text-center py-5 text-muted">Loading doctors...</div>
      ) : doctors.length === 0 ? (
        <div className="mc-card p-5 text-center text-muted">No doctors match your search criteria.</div>
      ) : (
        <div className="row g-4">
          {doctors.map((doc) => (
            <div className="col-md-6 col-xl-4" key={doc.id}>
              <div className="mc-card p-4 h-100 d-flex flex-column">
                <div className="d-flex justify-content-between align-items-start mb-3">
                  <div>
                    <h5 className="fw-bold mb-1">{doc.fullName}</h5>
                    <span className="badge bg-success-subtle text-success">{doc.specializationName}</span>
                  </div>
                  <div className="text-end">
                    <div className="fw-bold fs-5">₹{doc.consultationFee}</div>
                    <small className="text-muted">Consultation</small>
                  </div>
                </div>
                <div className="small text-muted mb-2">
                  <i className="bi bi-award me-1" /> {doc.qualification} • {doc.experienceYears} years exp
                </div>
                <p className="small text-secondary flex-grow-1">{doc.bio || 'Experienced hospital specialist.'}</p>
                <div className="d-flex gap-2 mt-2">
                  <Link to={`/doctors/${doc.id}`} className="btn btn-outline-secondary btn-sm flex-grow-1">
                    View Profile
                  </Link>
                  <Link to={`/appointments/book?doctorId=${doc.id}`} className="btn mc-btn-primary btn-sm flex-grow-1">
                    Book Slot
                  </Link>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      <PaginationBar page={page} totalPages={totalPages} onPageChange={setPage} />
    </>
  );

  if (user) {
    return (
      <DashboardLayout title="Hospital Doctors" subtitle="Browse specialists and view real-time availability">
        {content}
      </DashboardLayout>
    );
  }

  return (
    <div className="min-vh-100 bg-light">
      <nav className="navbar bg-white border-bottom py-3 mb-4">
        <div className="container d-flex justify-content-between">
          <Link to="/" className="navbar-brand fw-bold">MediCare</Link>
          <div className="d-flex gap-2">
            <Link to="/login" className="btn btn-outline-secondary btn-sm">Sign In</Link>
            <Link to="/register" className="btn mc-btn-primary btn-sm">Sign Up</Link>
          </div>
        </div>
      </nav>
      <div className="container pb-5">
        <h3 className="fw-bold mb-3">Find a Specialist</h3>
        {content}
      </div>
    </div>
  );
}
