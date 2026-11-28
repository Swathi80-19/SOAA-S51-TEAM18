import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, CalendarDays, Clock3, MapPin, Minus, Plus, RefreshCw, ShieldCheck } from 'lucide-react';
import { bookingApi, getApiError } from '../api';
import { useAuth } from '../context/AuthContext';
import { useEvents } from '../context/EventsContext';
import EventPoster from '../components/EventPoster';
import SeatAvailability from '../components/SeatAvailability';
import { formatBookingOpening, formatCurrency, formatEventDate, formatEventTime } from '../data/events';
import useEvent from '../hooks/useEvent';

export default function EventDetailPage() {
  const { eventId } = useParams();
  const navigate = useNavigate();
  const { user } = useAuth();
  const { refresh: refreshEvents } = useEvents();
  const { event, loading: eventLoading, error: eventError } = useEvent(eventId);
  const [availability, setAvailability] = useState(null);
  const [availabilityState, setAvailabilityState] = useState('loading');
  const [seatCount, setSeatCount] = useState(1);
  const [holding, setHolding] = useState(false);
  const [availabilityError, setAvailabilityError] = useState('');
  const [error, setError] = useState('');

  const fetchAvailability = useCallback(async (signal) => {
    setAvailabilityState('loading');
    try {
      const response = await bookingApi.checkAvailability(eventId, { signal });
      if (signal?.aborted) return;
      if (!response.data.eventName) throw new Error('Live availability is temporarily unavailable. Please try again.');
      setAvailability(response.data);
      setAvailabilityState('live');
    } catch (requestError) {
      if (signal?.aborted) return;
      setAvailability(null);
      setAvailabilityError(getApiError(requestError));
      setAvailabilityState('offline');
    }
  }, [eventId]);

  // oxlint-disable-next-line react/set-state-in-effect -- Availability is fetched for the selected route.
  useEffect(() => {
    const controller = new AbortController();
    // oxlint-disable-next-line react/set-state-in-effect -- Fetch state tracks live server inventory.
    fetchAvailability(controller.signal);
    const timer = window.setInterval(() => fetchAvailability(controller.signal), 15000);
    return () => { controller.abort(); window.clearInterval(timer); };
  }, [fetchAvailability]);

  if (eventLoading) return <div className="page-loader"><span className="spinner" /><p>Loading event…</p></div>;

  if (!event) {
    return (
      <div className="empty-state page-empty">
        <h1>Event unavailable</h1><p>{eventError || 'This event could not be found.'}</p>
        <Link to="/events" className="button button--dark">Back to events</Link>
      </div>
    );
  }

  const handleHold = async () => {
    if (!user) {
      navigate('/login', { state: { returnUrl: `/events/${eventId}` } });
      return;
    }
    setHolding(true);
    setError('');
    try {
      const response = await bookingApi.holdSeats({
        eventId: Number(eventId),
        seatCount,
      });
      if (response.data.bookingId <= 0 || response.data.bookingStatus !== 'HELD') throw new Error('The seats could not be held. Please try again.');
      refreshEvents();
      navigate(`/bookings/${response.data.bookingId}`, { state: { justCreated: true } });
    } catch (requestError) {
      setError(getApiError(requestError, 'We could not hold those seats. Please refresh availability and try again.'));
      fetchAvailability();
    } finally {
      setHolding(false);
    }
  };

  const scheduled = availabilityState === 'live' && availability?.bookingOpen === false;
  const canHold = availabilityState === 'live' && !scheduled && availability?.availableSeats >= seatCount;

  return (
    <div className="page-wrap event-detail-page">
      <div className="container-shell">
        <Link to="/events" className="back-link"><ArrowLeft size={17} /> All events</Link>
        <div className="event-detail-grid">
          <div className="event-detail-main animate-fade-up">
            <EventPoster event={event} />
            <div className="event-detail-title">
              <span className="eyebrow">{event.category}{event.city ? ` · ${event.city}` : ''}</span>
              <h1>{event.eventName}</h1>
              <p>{event.description}</p>
            </div>
            <div className="event-facts">
              <div><CalendarDays size={21} /><span><small>Date</small>{formatEventDate(event.eventDate, { weekday: 'long' })}</span></div>
              <div><Clock3 size={21} /><span><small>Starts at</small>{formatEventTime(event.eventDate)}</span></div>
              <div><MapPin size={21} /><span><small>Venue</small>{event.location}{event.city ? `, ${event.city}` : ''}</span></div>
            </div>
          </div>

          <aside className="booking-panel animate-fade-up animate-delay-1">
            <div className="booking-panel-head">
              <div><small>Tickets from</small><strong>{formatCurrency(event.priceFrom)}</strong></div>
              <span>per ticket</span>
            </div>

            {availabilityState === 'loading' && (
              <div className="availability-loading"><span className="spinner" /><p>Checking live inventory…</p></div>
            )}
            {availabilityState === 'live' && availability && (scheduled ? <div className="service-notice" role="status"><span className="service-notice-icon"><Clock3 size={20} /></span><div><strong>Bookings are not open yet</strong><p>Bookings open {formatBookingOpening(availability.bookingAvailableFrom)}.</p></div></div> : <SeatAvailability {...availability} />)}
            {availabilityState === 'offline' && (
              <div className="service-notice">
                <span className="service-notice-icon"><RefreshCw size={20} /></span>
                <div>
                  <strong>Live availability is unavailable</strong>
                  <p>{availabilityError}</p>
                </div>
                <button onClick={() => fetchAvailability()}>Try again</button>
              </div>
            )}

            <div className="ticket-quantity">
              <div><label htmlFor="seat-count">Number of tickets</label><small>Maximum 10 per booking</small></div>
              <div className="quantity-stepper">
                <button onClick={() => setSeatCount((count) => Math.max(1, count - 1))} aria-label="Remove one ticket"><Minus size={17} /></button>
                <output id="seat-count" aria-live="polite">{seatCount}</output>
                <button onClick={() => setSeatCount((count) => Math.min(10, count + 1))} aria-label="Add one ticket"><Plus size={17} /></button>
              </div>
            </div>

            {error && <div className="form-alert" role="alert">{error}</div>}
            <button className="button button--coral button--full" onClick={handleHold} disabled={holding || !canHold}>
              {holding ? <><span className="spinner spinner--small" /> Holding seats…</> : scheduled ? 'Bookings open soon' : user ? 'Hold seats for 5 minutes' : 'Sign in to book'}
            </button>
            <p className="secure-note"><ShieldCheck size={15} /> Seats are reserved for five minutes. No online payment is collected.</p>
          </aside>
        </div>
      </div>
    </div>
  );
}
