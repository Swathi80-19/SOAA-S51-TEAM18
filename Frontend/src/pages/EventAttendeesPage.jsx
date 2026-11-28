import { useEffect, useState } from 'react';
import { Link, useLocation, useParams, useSearchParams } from 'react-router-dom';
import { ArrowLeft, Users } from 'lucide-react';
import { eventApi, getApiError } from '../api';
import { formatEventDate } from '../data/events';

export default function EventAttendeesPage() {
  const { eventId } = useParams();
  const location = useLocation();
  const [params, setParams] = useSearchParams();
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');
  const [retry, setRetry] = useState(0);
  const [loading, setLoading] = useState(true);
  const returnTo = location.state?.returnTo?.startsWith('/organizer?') ? location.state.returnTo : '/organizer';
  useEffect(() => {
    const controller = new AbortController();
    Promise.all([eventApi.getEvent(eventId, { signal: controller.signal }), eventApi.attendees(eventId, { signal: controller.signal })])
      .then(([event, attendees]) => { if (!controller.signal.aborted) { if (!Array.isArray(attendees.data)) throw new Error('The attendee list could not be read. Try again.'); setResult({ event: event.data, attendees: attendees.data }); setError(''); } })
      .catch((requestError) => { if (!controller.signal.aborted) setError(getApiError(requestError)); })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [eventId, retry]);
  const attendees = result?.attendees || [];
  const pages = Math.max(1, Math.ceil(attendees.length / 10));
  const page = Math.min(pages, Math.max(1, Number(params.get('page')) || 1));
  return <div className="page-wrap organizer-page"><div className="container-narrow">
    <Link to={returnTo} className="back-link"><ArrowLeft size={17} /> Event catalog</Link>
    <header className="organizer-form-heading"><h1>Who’s coming.</h1><p>{result ? `${result.event.eventName} · ${formatEventDate(result.event.eventDate)}` : 'Confirmed bookings for this event.'}</p></header>
    <section className="organizer-catalog"><div className="catalog-heading"><div><h2>Confirmed attendees</h2><p>Customer IDs identify booking accounts. Names and contact details are not included.</p></div><button className="button button--text" disabled={loading} onClick={() => { setLoading(true); setRetry((value) => value + 1); }}>Refresh</button></div>
      {loading ? <div className="inline-loader" role="status"><span className="spinner" /> Loading attendees…</div> : error ? <div className="empty-state"><h3>Attendees are unavailable</h3><p role="alert">{error}</p><button className="button button--outline" onClick={() => { setLoading(true); setRetry((value) => value + 1); }}>Try again</button></div> : attendees.length === 0 ? <div className="empty-state"><span className="empty-icon"><Users size={26} /></span><h3>No confirmed attendees yet</h3><p>Customer accounts appear here after a booking is confirmed.</p></div> : <>
        <table className="organizer-table attendee-table"><thead><tr><th scope="col">Customer ID</th><th scope="col">Booking status</th></tr></thead><tbody>{attendees.slice((page - 1) * 10, page * 10).map((attendee, index) => <tr key={`${attendee.userId}-${index}`}><td>Customer #{attendee.userId}</td><td><span className="attendee-status">{attendee.bookingStatus || 'CONFIRMED'}</span></td></tr>)}</tbody></table>
        <nav className="organizer-pagination" aria-label="Attendee pages"><span>{attendees.length} confirmed {attendees.length === 1 ? 'booking' : 'bookings'}</span><div><button className="button button--text" disabled={page <= 1} onClick={() => setParams({ page: String(page - 1) })}>Previous</button><span>Page {page} of {pages}</span><button className="button button--text" disabled={page >= pages} onClick={() => setParams({ page: String(page + 1) })}>Next</button></div></nav>
      </>}
    </section>
  </div></div>;
}
