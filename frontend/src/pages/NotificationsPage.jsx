import { useEffect, useState } from 'react';
import api from '../api/axiosClient';
import DashboardLayout from '../components/DashboardLayout';

export default function NotificationsPage() {
  const [items, setItems] = useState([]);

  const load = () => {
    api.get('/notifications?size=30').then((res) => setItems(res.data.content || []));
  };

  useEffect(() => {
    load();
  }, []);

  const markRead = async (id) => {
    await api.patch(`/notifications/${id}/read`);
    load();
  };

  const markAllRead = async () => {
    await api.patch('/notifications/read-all');
    load();
  };

  return (
    <DashboardLayout
      title="Notifications"
      subtitle="Appointment confirmations, reminders, prescription & billing alerts"
      actions={
        <button className="btn btn-outline-secondary btn-sm" onClick={markAllRead}>
          Mark All as Read
        </button>
      }
    >
      <div className="mc-card p-3">
        {items.length === 0 ? (
          <p className="text-muted text-center py-4 mb-0">You have no notifications.</p>
        ) : (
          items.map((n) => (
            <div key={n.id} className={`p-3 border-bottom d-flex justify-content-between align-items-start gap-3 ${!n.read ? 'bg-light' : ''}`}>
              <div>
                <div className="d-flex align-items-center gap-2">
                  <span className="fw-bold">{n.title}</span>
                  {!n.read && <span className="badge bg-primary">New</span>}
                </div>
                <div className="small text-secondary mt-1">{n.message}</div>
                <small className="text-muted">{n.createdAt?.replace('T', ' ').slice(0, 16)}</small>
              </div>
              {!n.read && (
                <button className="btn btn-sm btn-outline-primary" onClick={() => markRead(n.id)}>
                  Mark Read
                </button>
              )}
            </div>
          ))
        )}
      </div>
    </DashboardLayout>
  );
}
