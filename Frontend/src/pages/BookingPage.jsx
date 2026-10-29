import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, CalendarDays, Check, Clock3, Hash, RotateCcw, Ticket, TriangleAlert, Users, X } from 'lucide-react';
import { bookingApi, getApiError } from '../api';
import StatusBadge from '../components/StatusBadge';
import useEvent from '../hooks/useEvent';
import { useEvents } from '../context/EventsContext';

const HOLD_SECONDS = 5 * 60;

export default function BookingPage() {
  const { bookingId } = useParams();
  const navigate = useNavigate();
  const { refresh: refreshEvents } = useEvents();
  const [booking, setBooking] = useState(null);
  const [loading, setLoading] = useState(true);
  const [action, setAction] = useState('');
  const [error, setError] = useState('');
  const [timeLeft, setTimeLeft] = useState(0);
  const [showCancelConfirmation, setShowCancelConfirmation] = useState(false);
  const { event } = useEvent(booking?.eventId);

  const fetchBooking = useCallback(async () => {
    try {
      const response = await bookingApi.getBooking(bookingId);
      setBooking(response.data);
      if (response.data.bookingStatus === 'HELD') {
        const createdAt = new Date(response.data.createdAt).getTime();
        setTimeLeft(Math.max(0, Math.ceil((createdAt + HOLD_SECONDS * 1000 - Date.now()) / 1000)));
      }
      setError('');
    } catch (requestError) {
      setError(getApiError(requestError, 'We could not find this booking. Check the reference and try again.'));
    } finally {
      setLoading(false);
    }
  }, [bookingId]);

  // oxlint-disable-next-line react/set-state-in-effect -- Booking is fetched for the selected route.
  useEffect(() => { fetchBooking(); }, [fetchBooking]);
  useEffect(() => {
    if (!booking || booking.bookingStatus !== 'HELD' || timeLeft <= 0) return undefined;
    const timer = window.setInterval(() => {
      setTimeLeft((seconds) => {
        if (seconds <= 1) {
          window.clearInterval(timer);
          window.setTimeout(fetchBooking, 800);
          return 0;
        }
        return seconds - 1;
      });
    }, 1000);
    return () => window.clearInterval(timer);
  }, [booking, timeLeft, fetchBooking]);

  const runAction = async (name) => {
    setAction(name);
    setError('');
    try {
      const response = name === 'confirm'
        ? await bookingApi.confirmBooking(bookingId)
        : await bookingApi.cancelBooking(bookingId);
      setBooking(response.data);
      setShowCancelConfirmation(false);
      refreshEvents();
    } catch (requestError) {
      await fetchBooking();
      setError(getApiError(requestError, `The booking could not be ${name === 'confirm' ? 'confirmed' : 'cancelled'}.`));
    } finally {
      setAction('');
    }
  };

  if (loading) return <div className="page-loader"><span className="spinner" /><p>Retrieving your booking…</p></div>;
  if (!booking) {
    return <div className="empty-state page-empty"><h1>Booking not found</h1><p>{error}</p><Link to="/my-bookings" className="button button--dark">Search bookings</Link></div>;
  }

  const minutes = Math.floor(timeLeft / 60);
  const seconds = String(timeLeft % 60).padStart(2, '0');
  const isHeld = booking.bookingStatus === 'HELD';
  const isConfirmed = booking.bookingStatus === 'CONFIRMED';

  return (
    <div className="page-wrap booking-page">
      <div className="container-narrow">
        <button className="back-link" onClick={() => navigate(-1)}><ArrowLeft size={17} /> Go back</button>
        <div className="booking-receipt animate-fade-up">
          <div className="receipt-top">
            <div><span className="eyebrow">Booking reference</span><h1>SF-{String(booking.bookingId).padStart(6, '0')}</h1></div>
            <StatusBadge status={booking.bookingStatus} />
          </div>

          {isHeld && (
            <div className={`hold-timer ${timeLeft < 60 ? 'hold-timer--urgent' : ''}`}>
              <div><Clock3 size={22} /><span><strong>Your seats are on hold</strong><small>Confirm before the timer runs out</small></span></div>
              <output>{minutes}:{seconds}</output>
            </div>
          )}

          {booking.bookingStatus === 'CONFIRMED' && (
            <div className="booking-result booking-result--success"><span><Check size={26} /></span><div><strong>You’re going!</strong><p>Your booking is confirmed. Save the reference above for your records.</p></div></div>
          )}
          {booking.bookingStatus === 'CANCELLED' && (
            <div className="booking-result"><span><X size={25} /></span><div><strong>Booking cancelled</strong><p>The seats were returned to live inventory.</p></div></div>
          )}
          {booking.bookingStatus === 'EXPIRED' && (
            <div className="booking-result"><span><Clock3 size={25} /></span><div><strong>Hold expired</strong><p>The five-minute reservation window ended before confirmation.</p></div></div>
          )}

          <div className="receipt-event">
            <span className="receipt-event-icon"><Ticket size={25} /></span>
            <div><small>Event</small><strong>{event?.eventName || `Event ${booking.eventId}`}</strong><span>{event ? `${event.location}${event.city ? `, ${event.city}` : ''}` : 'Event details are currently unavailable.'}</span></div>
          </div>
          <div className="receipt-details">
            <div><Hash size={18} /><span><small>Booking ID</small>{booking.bookingId}</span></div>
            <div><Users size={18} /><span><small>Tickets</small>{booking.seatsBooked}</span></div>
            <div><CalendarDays size={18} /><span><small>Created</small>{new Date(booking.createdAt).toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short' })}</span></div>
          </div>

          {error && <div className="form-alert" role="alert">{error}</div>}
          {isHeld && (
            <div className="receipt-actions">
              <button className="button button--coral" onClick={() => runAction('confirm')} disabled={Boolean(action) || timeLeft === 0}>
                {action === 'confirm' ? <><span className="spinner spinner--small" /> Confirming…</> : 'Confirm booking'}
              </button>
              <button className="button button--outline" onClick={() => runAction('cancel')} disabled={Boolean(action)}>
                {action === 'cancel' ? 'Cancelling…' : 'Cancel hold'}
              </button>
            </div>
          )}

          {isConfirmed && showCancelConfirmation && (
            <div className="cancel-confirmation" role="alertdialog" aria-labelledby="cancel-booking-title">
              <span className="cancel-confirmation-icon"><TriangleAlert size={21} /></span>
              <div>
                <strong id="cancel-booking-title">Cancel this confirmed booking?</strong>
                <p>{booking.seatsBooked} {booking.seatsBooked === 1 ? 'seat' : 'seats'} will be returned to live inventory. This action cannot be undone.</p>
                <div className="cancel-confirmation-actions">
                  <button className="button button--danger" onClick={() => runAction('cancel')} disabled={Boolean(action)}>
                    {action === 'cancel' ? <><span className="spinner spinner--small" /> Cancelling…</> : 'Yes, cancel booking'}
                  </button>
                  <button className="button button--text" onClick={() => setShowCancelConfirmation(false)} disabled={Boolean(action)}>Keep booking</button>
                </div>
              </div>
            </div>
          )}

          {isConfirmed && !showCancelConfirmation && (
            <div className="receipt-actions">
              <Link to="/events" className="button button--dark">Explore more events</Link>
              <button className="button button--danger-outline" onClick={() => setShowCancelConfirmation(true)}>Cancel booking</button>
            </div>
          )}

          {!isHeld && !isConfirmed && (
            <div className="receipt-actions">
              <Link to="/events" className="button button--dark">Explore more events</Link>
              <button className="button button--text" onClick={fetchBooking}><RotateCcw size={16} /> Refresh status</button>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
