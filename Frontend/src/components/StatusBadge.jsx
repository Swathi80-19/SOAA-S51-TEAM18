export default function StatusBadge({ status }) {
  const states = {
    CONFIRMED: ['status-badge--confirmed', 'Confirmed'],
    HELD: ['status-badge--held', 'On hold'],
    CANCELLED: ['status-badge--cancelled', 'Cancelled'],
    EXPIRED: ['status-badge--neutral', 'Expired'],
  };
  const [className, label] = states[status?.toUpperCase()] || ['status-badge--neutral', status || 'Unknown'];

  return <span className={`status-badge ${className}`}>{label}</span>;
}
