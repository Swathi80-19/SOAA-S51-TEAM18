import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowRight, Search, Ticket } from 'lucide-react';
import { bookingApi, getApiError } from '../api';
import StatusBadge from '../components/StatusBadge';
import { useEvents } from '../context/EventsContext';

export default function MyBookingsPage() {
  const navigate = useNavigate();
  const [bookingId, setBookingId] = useState('');
  const [bookings, setBookings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const { events } = useEvents();

  const loadBookings = useCallback(async (signal) => {
    setLoading(true);
    setError('');
    try {
      const { data } = await bookingApi.getMyBookings({ signal });
      if (!signal?.aborted) setBookings(data);
    } catch (requestError) {
      if (!signal?.aborted) setError(getApiError(requestError));
    } finally {
      if (!signal?.aborted) setLoading(false);
    }
  }, []);

  // oxlint-disable-next-line react/set-state-in-effect -- Saved bookings load on mount.
  useEffect(() => {
    const controller = new AbortController();
    // oxlint-disable-next-line react/set-state-in-effect -- Synchronize account bookings with the server.
    loadBookings(controller.signal);
    return () => controller.abort();
  }, [loadBookings]);

  const handleLookup = (event) => {
    event.preventDefault();
    const id = Number(bookingId);
    if (Number.isInteger(id) && id > 0) navigate(`/bookings/${id}`);
  };

  return (
    <div className="page-wrap bookings-page">
      <div className="container-shell">
        <div className="bookings-hero animate-fade-up">
          <span className="eyebrow">Your booking</span>
          <h1>Find your<br /><em>way back in.</em></h1>
          <p>All bookings for your account appear below, on any device. Open a booking to confirm it or cancel your tickets.</p>
          <form className="booking-search" noValidate onSubmit={handleLookup}>
            <Search size={20} />
            <input type="number" min="1" value={bookingId} onChange={(event) => setBookingId(event.target.value)} placeholder="Enter booking ID, e.g. 42" aria-label="Booking ID" />
            <button className="button button--dark" type="submit">Find booking <ArrowRight size={17} /></button>
          </form>
        </div>

        <section className="saved-bookings">
          <div className="saved-bookings-head"><div><span className="eyebrow">Your account</span><h2>Your bookings</h2></div><button className="button button--text" onClick={() => loadBookings()} disabled={loading}>Refresh</button></div>
          {error && <div className="form-alert" role="alert">{error}</div>}
          {loading ? (
            <div className="inline-loader"><span className="spinner" /> Checking saved bookings…</div>
          ) : bookings.length === 0 ? (
            <div className="empty-state">
              <span className="empty-icon"><Ticket size={26} /></span><h3>{error ? 'Bookings are unavailable' : 'No bookings yet'}</h3>
              <p>Once you hold seats, the booking will be saved here automatically.</p>
              <Link to="/events" className="button button--outline">Browse events</Link>
            </div>
          ) : (
            <div className="booking-list">
              {bookings.map((booking) => {
                const event = events.find((item) => item.eventId === booking.eventId);
                return (
                  <Link to={`/bookings/${booking.bookingId}`} className="booking-list-item" key={booking.bookingId}>
                    <div className="booking-list-date"><strong>{new Date(booking.createdAt).getDate()}</strong><span>{new Date(booking.createdAt).toLocaleDateString('en-IN', { month: 'short' })}</span></div>
                    <div className="booking-list-main"><small>SF-{String(booking.bookingId).padStart(6, '0')}</small><h3>{event?.eventName || `Event ${booking.eventId}`}</h3><p>{booking.seatsBooked} {booking.seatsBooked === 1 ? 'ticket' : 'tickets'}</p></div>
                    <StatusBadge status={booking.bookingStatus} />
                    <ArrowRight className="booking-list-arrow" size={19} />
                  </Link>
                );
              })}
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
