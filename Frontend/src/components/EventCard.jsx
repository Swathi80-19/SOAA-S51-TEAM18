import { Link } from 'react-router-dom';
import { ArrowUpRight, MapPin } from 'lucide-react';
import EventPoster from './EventPoster';
import { formatBookingOpening, formatCurrency, formatEventDate } from '../data/events';

export default function EventCard({ event, index = 0 }) {
  const availability = event.totalSeats > 0
    ? Math.round((event.availableSeats / event.totalSeats) * 100)
    : 0;
  const urgency = availability > 0 && availability < 15;
  const scheduled = event.bookingOpen === false;

  return (
    <Link
      to={`/events/${event.eventId}`}
      className="event-card animate-fade-up"
      style={{ animationDelay: `${index * 70}ms` }}
    >
      <div className="event-card-poster">
        <EventPoster event={event} compact />
        {urgency && <span className="event-status event-status--urgent">Selling fast</span>}
        {scheduled ? <span className="event-status">Booking opens soon</span> : event.availableSeats === 0 && <span className="event-status">Sold out</span>}
      </div>
      <div className="event-card-body">
        <div className="event-card-meta">
          <span>{formatEventDate(event.eventDate)}</span>
          <span>From {formatCurrency(event.priceFrom)}</span>
        </div>
        <h3>{event.eventName}</h3>
        <p className="event-card-location"><MapPin size={15} /> {event.location}</p>
        <div className="event-card-footer">
          <div className="availability-line">
            <span><i style={{ width: `${availability}%` }} /></span>
            <small>{scheduled ? `Opens ${formatBookingOpening(event.bookingAvailableFrom)}` : event.availableSeats === 0 ? 'Sold out' : `${event.availableSeats.toLocaleString('en-IN')} available`}</small>
          </div>
          <span className="event-card-arrow"><ArrowUpRight size={20} /></span>
        </div>
      </div>
    </Link>
  );
}
