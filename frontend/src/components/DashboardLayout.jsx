import { useEffect, useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import api from '../api/axiosClient';
import { useAuth } from '../context/AuthContext';

export default function DashboardLayout({ title, subtitle, actions, children }) {
  const { user, logout, getDashboardPath } = useAuth();
  const navigate = useNavigate();
  const [unreadCount, setUnreadCount] = useState(0);

  useEffect(() => {
    let active = true;
    if (user) {
      api.get('/notifications/unread-count')
        .then((res) => {
          if (active) setUnreadCount(res.data.unreadCount || 0);
        })
        .catch(() => {});
    }
    return () => {
      active = false;
    };
  }, [user]);

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  const navItems = [
    { to: getDashboardPath(), icon: 'bi-speedometer2', label: 'Dashboard' },
    { to: '/doctors', icon: 'bi-person-badge', label: 'Doctors' },
    ...(user?.role !== 'DOCTOR' ? [{ to: '/appointments/book', icon: 'bi-calendar-plus', label: 'Book Appointment' }] : []),
    { to: '/appointments', icon: 'bi-calendar-check', label: 'Appointments' },
    { to: '/prescriptions', icon: 'bi-file-medical', label: 'Prescriptions' },
    { to: '/billing', icon: 'bi-receipt', label: 'Billing & Payments' },
    { to: '/notifications', icon: 'bi-bell', label: 'Notifications', badge: unreadCount },
    { to: '/profile', icon: 'bi-person-circle', label: 'My Profile' }
  ];

  return (
    <div className="d-flex flex-column flex-lg-row min-vh-100">
      <aside className="mc-sidebar p-3 d-flex flex-column no-print">
        <Link to="/" className="text-decoration-none text-white d-flex align-items-center gap-2 mb-4 px-2">
          <span className="rounded-2 d-inline-flex align-items-center justify-content-center" style={{ width: 32, height: 32, backgroundColor: '#0f766e' }}>
            <i className="bi bi-plus-lg text-white" />
          </span>
          <div>
            <div className="fw-semibold fs-5 lh-1">MediCare</div>
            <small className="text-secondary" style={{ fontSize: '0.72rem' }}>Clinical Portal</small>
          </div>
        </Link>

        <nav className="nav flex-column gap-1 flex-grow-1">
          {navItems.map((item) => (
            <NavLink key={item.to} to={item.to} className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
              <i className={`bi ${item.icon}`} />
              <span className="flex-grow-1">{item.label}</span>
              {item.badge > 0 && (
                <span className="badge rounded-pill bg-danger">{item.badge}</span>
              )}
            </NavLink>
          ))}
        </nav>

        <div className="border-top border-secondary-subtle pt-3 mt-3">
          <div className="px-2 mb-2">
            <div className="fw-semibold text-white small text-truncate">{user?.fullName}</div>
            <span className="badge bg-info-subtle text-info-emphasis mt-1">{user?.role}</span>
          </div>
          <button onClick={handleLogout} className="btn btn-outline-light btn-sm w-100">
            <i className="bi bi-box-arrow-right me-2" />
            Sign Out
          </button>
        </div>
      </aside>

      <main className="flex-grow-1 p-3 p-lg-4">
        <div className="d-flex flex-wrap justify-content-between align-items-center gap-3 mb-4 no-print">
          <div>
            <h3 className="fw-bold mb-0">{title}</h3>
            {subtitle && <p className="text-muted mb-0 small">{subtitle}</p>}
          </div>
          {actions && <div className="d-flex gap-2 flex-wrap">{actions}</div>}
        </div>
        {children}
      </main>
    </div>
  );
}
