const STATUS_MAP = {
  CONFIRMED: 'bg-primary-subtle text-primary border border-primary-subtle',
  RESCHEDULED: 'bg-info-subtle text-info-emphasis border border-info-subtle',
  PENDING: 'bg-warning-subtle text-warning-emphasis border border-warning-subtle',
  COMPLETED: 'bg-success-subtle text-success border border-success-subtle',
  CANCELLED: 'bg-danger-subtle text-danger border border-danger-subtle',
  NO_SHOW: 'bg-secondary-subtle text-secondary border border-secondary-subtle',
  PAID: 'bg-success-subtle text-success border border-success-subtle',
  PARTIAL: 'bg-warning-subtle text-warning-emphasis border border-warning-subtle',
  UNPAID: 'bg-danger-subtle text-danger border border-danger-subtle'
};

export default function StatusBadge({ status }) {
  const cls = STATUS_MAP[status] || 'bg-secondary-subtle text-secondary';
  return <span className={`badge rounded-pill px-2 py-1 ${cls}`}>{status}</span>;
}
