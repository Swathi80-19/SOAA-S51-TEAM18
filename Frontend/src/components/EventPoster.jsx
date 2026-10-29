export default function EventPoster({ event, compact = false }) {
  const date = new Date(event.eventDate);
  const validDate = event.eventDate && !Number.isNaN(date.getTime());
  const month = validDate ? date.toLocaleDateString('en-IN', { month: 'short' }).toUpperCase() : 'TBA';
  const day = validDate ? date.getDate().toString().padStart(2, '0') : '—';

  return (
    <div className={`event-poster ${event.palette || 'poster-ink'} ${compact ? 'event-poster--compact' : ''}`} aria-hidden="true">
      <div className="poster-orbit poster-orbit--one" />
      <div className="poster-orbit poster-orbit--two" />
      <div className="poster-grain" />
      <div className="poster-topline">
        <span>{event.category}</span>
        <span>{event.city}</span>
      </div>
      <div className="poster-word">{event.eventName.split(' ')[0]}</div>
      <div className="poster-date">
        <strong>{day}</strong>
        <span>{month}</span>
      </div>
    </div>
  );
}
