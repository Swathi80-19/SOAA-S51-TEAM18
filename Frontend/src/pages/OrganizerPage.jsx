import { useEffect, useRef, useState } from 'react';
import { Link, useLocation, useSearchParams } from 'react-router-dom';
import { ArrowRight, CalendarDays, ChevronLeft, ChevronRight, Pencil, Plus, RefreshCw, Search, Ticket, Trash2, Users, X } from 'lucide-react';
import { useEvents } from '../context/EventsContext';
import { eventApi, getApiError } from '../api';
import { formatBookingOpening, formatCurrency, formatEventDate, formatEventTime } from '../data/events';
import ConfirmationDialog from '../components/ConfirmationDialog';

const PAGE_SIZE = 10;

export default function OrganizerPage() {
  const { events, status, error, refresh } = useEvents();
  const location = useLocation();
  const [params, setParams] = useSearchParams();
  const query = params.get('q') || '';
  const [draftQuery, setDraftQuery] = useState(query);
  const [deleting, setDeleting] = useState(null);
  const [busy, setBusy] = useState(false);
  const deletingRequest = useRef(false);
  const [deleteError, setDeleteError] = useState('');
  const [notice, setNotice] = useState(location.state?.message || '');
  const filtered = events.filter((event) => [event.eventName, event.location, event.category, event.subcategory].some((value) => value?.toLowerCase().includes(query.toLowerCase())));
  const pages = Math.max(1, Math.ceil(filtered.length / PAGE_SIZE));
  const page = Math.min(pages, Math.max(1, Math.floor(Number(params.get('page'))) || 1));
  const visible = filtered.slice((page - 1) * PAGE_SIZE, page * PAGE_SIZE);
  const totals = events.reduce((sum, event) => ({ available: sum.available + event.availableSeats, booked: sum.booked + (event.bookedSeats || 0), held: sum.held + (event.heldSeats || 0) }), { available: 0, booked: 0, held: 0 });
  const returnTo = `/organizer${location.search}`;
  const search = (value) => { setDraftQuery(value); setParams(value ? { q: value } : {}); };
  useEffect(() => {
    const controller = new AbortController();
    // oxlint-disable-next-line react/set-state-in-effect -- Revalidate live inventory when returning to the organizer catalog.
    refresh(controller.signal);
    return () => controller.abort();
  }, [refresh]);
  useEffect(() => {
    // oxlint-disable-next-line react/set-state-in-effect -- Restore the search field when URL history changes.
    setDraftQuery(query);
  }, [query]);
  const remove = async () => {
    if (deletingRequest.current) return;
    deletingRequest.current = true;
    setBusy(true); setDeleteError('');
    try {
      await eventApi.remove(deleting.eventId);
      setNotice(`“${deleting.eventName}” deleted.`);
      setDeleting(null);
      await refresh();
    } catch (requestError) { setDeleteError(getApiError(requestError, 'The event could not be deleted. Try again.')); }
    finally { deletingRequest.current = false; setBusy(false); }
  };

  return <div className="page-wrap organizer-page"><div className="container-shell">
    <header className="organizer-heading">
      <div><span className="workspace-label"><CalendarDays size={15} /> Organizer workspace</span><h1>Set the <em>stage.</em></h1>
        <p>Shape the lineup. Keep an eye on seats. Make the next night happen.</p></div>
      <Link className="button button--dark" to="/organizer/events/new" state={{ returnTo }}><Plus size={18} /> Create event</Link>
    </header>
    <div className="inventory-overview" aria-label="Catalog inventory">
      <div><span>Events in the catalog</span><strong>{status === 'ready' ? events.length : '—'}</strong></div>
      <div><span>Confirmed tickets</span><strong>{status === 'ready' ? totals.booked : '—'}</strong></div>
      <div><span>Seats on hold</span><strong>{status === 'ready' ? totals.held : '—'}</strong></div>
      <div><span>Seats available</span><strong>{status === 'ready' ? totals.available : '—'}</strong></div>
    </div>
    {notice && <div className="workspace-notice" role="status"><span>{notice}</span><button className="icon-button" onClick={() => setNotice('')} aria-label="Dismiss notification"><X size={17} /></button></div>}
    <section className="organizer-catalog" aria-labelledby="catalog-title">
      <div className="catalog-heading"><div><h2 id="catalog-title">Event catalog</h2><p>Shared with all organizers. Updates appear in the customer catalog.</p></div>
        <button className="button button--text" onClick={() => refresh()} disabled={status === 'loading'}><RefreshCw size={16} /> Refresh</button></div>
      <form className="organizer-search" role="search" noValidate onSubmit={(event) => { event.preventDefault(); search(draftQuery.trim()); }}>
        <Search size={18} /><input aria-label="Search event catalog" value={draftQuery} onChange={(event) => setDraftQuery(event.target.value)} placeholder="Search by name, location or category" />
        {(draftQuery || query) && <button className="icon-button" type="button" onClick={(event) => { search(''); event.currentTarget.form.querySelector('input').focus(); }} aria-label="Clear event search"><X size={17} /></button>}
        <button className="button button--outline button--small" type="submit">Search</button>
      </form>
      {status === 'loading' ? <div className="inline-loader" role="status"><span className="spinner" /> Loading event catalog…</div>
        : status === 'error' ? <div className="empty-state"><h3>The catalog is unavailable</h3><p role="alert">{error}</p><button className="button button--outline" onClick={() => refresh()}>Try again</button></div>
        : filtered.length === 0 ? <div className="empty-state"><span className="empty-icon"><Ticket size={26} /></span><h3>{query ? 'No matching events' : 'The next event starts with you'}</h3><p>{query ? 'Try another name, location or category.' : 'Create an event to add it to the shared catalog.'}</p>{query ? <button className="button button--outline" onClick={() => search('')}>Clear search</button> : <Link className="button button--dark" to="/organizer/events/new">Create event <ArrowRight size={16} /></Link>}</div>
        : <>
          <div className="organizer-table-scroll" tabIndex={0} role="region" aria-label="Events, scroll horizontally on small screens">
            <table className="organizer-table"><thead><tr><th scope="col">Event</th><th scope="col">When</th><th scope="col">Tickets</th><th scope="col">Manage</th></tr></thead>
              <tbody>{visible.map((event) => {
                const committed = (event.heldSeats || 0) + (event.bookedSeats || 0);
                return <tr key={event.eventId}>
                  <td><Link className="organizer-event-name" to={`/organizer/events/${event.eventId}/edit`} state={{ returnTo }}>{event.eventName}</Link><span className="organizer-event-meta">{event.location}</span><span className="event-category-tag">{event.category}{event.subcategory ? ` / ${event.subcategory}` : ''}</span></td>
                  <td><strong>{formatEventDate(event.eventDate)}</strong><span className="organizer-event-meta">{formatEventTime(event.eventDate)} · {formatCurrency(event.priceFrom)}</span></td>
                  <td><strong>{event.availableSeats} <small>/ {event.totalSeats} available</small></strong><div className="inventory-track"><span style={{ width: `${event.totalSeats ? Math.min(100, 100 * committed / event.totalSeats) : 0}%` }} /></div><span className="organizer-event-meta">{event.bookedSeats || 0} confirmed · {event.heldSeats || 0} held</span>{event.bookingOpen === false && <span className="organizer-event-meta">Opens {formatBookingOpening(event.bookingAvailableFrom)}</span>}</td>
                  <td><div className="organizer-row-actions"><Link to={`/organizer/events/${event.eventId}/edit`} state={{ returnTo }} className="button button--outline button--small"><Pencil size={14} /> Edit</Link>
                    <Link to={`/organizer/events/${event.eventId}/attendees`} state={{ returnTo }} className="button button--text button--small"><Users size={15} /> Attendees</Link>
                    <button className="icon-button delete-event" aria-label={`Delete ${event.eventName}`} title={committed ? 'Events with held or confirmed tickets cannot be deleted' : `Delete ${event.eventName}`} disabled={committed > 0} onClick={() => { setDeleting(event); setDeleteError(''); }}><Trash2 size={17} /></button></div>
                    {committed > 0 && <small className="delete-explanation">Release all tickets before deleting.</small>}
                  </td>
                </tr>;
              })}</tbody>
            </table>
          </div>
          <nav className="organizer-pagination" aria-label="Event pages"><span>{(page - 1) * PAGE_SIZE + 1}–{Math.min(page * PAGE_SIZE, filtered.length)} of {filtered.length} events</span><div>
            <button className="icon-button" aria-label="Previous event page" disabled={page <= 1} onClick={() => setParams({ ...(query ? { q: query } : {}), page: String(page - 1) })}><ChevronLeft size={19} /></button><span>Page {page} of {pages}</span>
            <button className="icon-button" aria-label="Next event page" disabled={page >= pages} onClick={() => setParams({ ...(query ? { q: query } : {}), page: String(page + 1) })}><ChevronRight size={19} /></button>
          </div></nav>
        </>}
    </section>
    <ConfirmationDialog open={Boolean(deleting)} title="Delete this event?" onClose={() => setDeleting(null)} onConfirm={remove} confirmLabel="Delete event" busy={busy} danger error={deleteError}>
      <p>“{deleting?.eventName}” will be permanently removed from the shared catalog. This cannot be undone.</p>
    </ConfirmationDialog>
  </div></div>;
}
