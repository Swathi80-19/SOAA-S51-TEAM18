import { useEffect, useRef, useState } from 'react';
import { Link, useBlocker, useLocation, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Save } from 'lucide-react';
import api, { eventApi, getApiError } from '../api';
import { useEvents } from '../context/EventsContext';
import FormField from '../components/FormField';
import ConfirmationDialog from '../components/ConfirmationDialog';

const EMPTY = { eventName: '', location: '', category: '', subcategory: '', eventDate: '', eventTime: '', totalSeats: '', price: '', description: '', bookingAvailableFrom: '' };
const FIELDS = Object.keys(EMPTY);

export default function EventFormPage() {
  const { eventId } = useParams();
  const editing = Boolean(eventId);
  const navigate = useNavigate();
  const location = useLocation();
  const returnTo = location.state?.returnTo?.startsWith('/organizer?') ? location.state.returnTo : '/organizer';
  const { refresh } = useEvents();
  const [form, setForm] = useState(EMPTY);
  const [original, setOriginal] = useState(EMPTY);
  const [snapshot, setSnapshot] = useState(null);
  const [loading, setLoading] = useState(editing);
  const [loadError, setLoadError] = useState('');
  const [errors, setErrors] = useState({});
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);
  const [retry, setRetry] = useState(0);
  const saved = useRef(false);
  const inFlight = useRef(false);
  const dirty = JSON.stringify(form) !== JSON.stringify(original);
  const blocker = useBlocker(({ currentLocation, nextLocation }) => !saved.current && dirty && (currentLocation.pathname !== nextLocation.pathname || currentLocation.search !== nextLocation.search));

  useEffect(() => {
    if (!editing) return;
    const controller = new AbortController();
    api.get(`/events/displayEventById/${eventId}`, { signal: controller.signal }).then(({ data }) => {
      if (controller.signal.aborted) return;
      const value = Object.fromEntries(FIELDS.map((field) => [field, String(data[field] ?? '')]));
      value.eventDate = value.eventDate.slice(0, 10);
      value.eventTime = value.eventTime.slice(0, 5);
      value.bookingAvailableFrom = value.bookingAvailableFrom.slice(0, 19);
      setSnapshot(data); setForm(value); setOriginal(value); setLoadError('');
    }).catch((requestError) => { if (!controller.signal.aborted) setLoadError(getApiError(requestError)); })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [editing, eventId, retry]);

  useEffect(() => {
    if (!dirty) return;
    const warn = (event) => { event.preventDefault(); event.returnValue = ''; };
    window.addEventListener('beforeunload', warn);
    return () => window.removeEventListener('beforeunload', warn);
  }, [dirty]);

  const committed = (snapshot?.heldSeats || 0) + (snapshot?.bookedSeats || 0);
  const submit = async (event) => {
    event.preventDefault();
    if (inFlight.current) return;
    const invalid = {};
    if (!form.eventName.trim()) invalid.eventName = 'Enter an event name.';
    if (!/^\d{4}-\d{2}-\d{2}$/.test(form.eventDate) || Number.isNaN(Date.parse(form.eventDate))) invalid.eventDate = 'Choose a valid event date.';
    if (!/^([01]\d|2[0-3]):[0-5]\d$/.test(form.eventTime)) invalid.eventTime = 'Choose a valid event time.';
    if (form.bookingAvailableFrom && Number.isNaN(Date.parse(form.bookingAvailableFrom))) invalid.bookingAvailableFrom = 'Choose a valid booking opening date and time.';
    if (!Number.isInteger(Number(form.totalSeats)) || Number(form.totalSeats) < Math.max(1, committed)) invalid.totalSeats = `Enter a whole number of at least ${Math.max(1, committed)} seats.`;
    if (!form.price.trim() || !Number.isFinite(Number(form.price)) || Number(form.price) < 0) invalid.price = 'Enter a price of ₹0 or more.';
    if (!form.description.trim()) invalid.description = 'Add a description for customers.';
    if (form.description.length > 255) invalid.description = 'Keep the description to 255 characters or fewer.';
    for (const name of ['eventName', 'location', 'category', 'subcategory']) if (form[name].length > 255) invalid[name] = 'Use 255 characters or fewer.';
    setErrors(invalid); setError('');
    if (Object.keys(invalid).length) { document.getElementById(Object.keys(invalid)[0])?.focus(); return; }
    inFlight.current = true; setSaving(true);
    try {
      const payload = { ...form, eventName: form.eventName.trim(), location: form.location.trim(), category: form.category.trim(), subcategory: form.subcategory.trim(), description: form.description.trim(), totalSeats: Number(form.totalSeats), price: Number(form.price), eventTime: `${form.eventTime}:00`, bookingAvailableFrom: form.bookingAvailableFrom || null };
      if (editing) {
        const { data: latest } = await api.get(`/events/displayEventById/${eventId}`);
        if (snapshot?.updatedAt && latest.updatedAt !== snapshot.updatedAt) throw new Error('This event changed while you were editing. Reload the latest details before saving. Your draft is still here.');
        await eventApi.update(eventId, payload);
      } else await eventApi.create(payload);
      saved.current = true;
      await refresh();
      navigate(returnTo, { state: { message: `“${payload.eventName}” ${editing ? 'updated' : 'created'}.` } });
    } catch (requestError) { setError(getApiError(requestError, 'The event could not be saved. Your details are still here.')); }
    finally { inFlight.current = false; setSaving(false); }
  };

  const field = (name, label, type = 'text', hint, options = {}) => <FormField key={name} name={name} label={label} error={errors[name]} hint={hint}>
    <input id={name} name={name} type={type} value={form[name]} disabled={saving} onChange={(event) => setForm((value) => ({ ...value, [name]: event.target.value }))}
      aria-invalid={Boolean(errors[name])} aria-describedby={`${name}-error${hint ? ` ${name}-hint` : ''}`} {...options} />
  </FormField>;

  return <div className="page-wrap organizer-page"><div className="container-narrow">
    <Link className="back-link" to={returnTo}><ArrowLeft size={17} /> Event catalog</Link>
    <header className="organizer-form-heading"><h1>{editing ? 'Fine-tune the details.' : 'Bring the next night to life.'}</h1><p>{editing ? 'Changes apply to the shared catalog and preserve existing ticket reservations.' : 'Create an event for customers to discover and book.'}</p></header>
    {loading ? <div className="inline-loader" role="status"><span className="spinner" /> Loading event details…</div> : loadError ? <div className="empty-state"><h2>Event details are unavailable</h2><p role="alert">{loadError}</p><button className="button button--outline" onClick={() => { setLoading(true); setRetry((value) => value + 1); }}>Try again</button></div> :
      <form className="organizer-form" noValidate onSubmit={submit} aria-busy={saving}>
        <section><h2>The essentials</h2><p>Give customers a clear picture of what’s happening.</p><div className="organizer-form-grid">
          {field('eventName', 'Event name', 'text', undefined, { required: true, maxLength: 255 })}
          {field('location', 'Location', 'text', 'Optional · Venue or city', { maxLength: 255 })}
          {field('category', 'Category', 'text', 'Optional · For example, Music', { maxLength: 255 })}
          {field('subcategory', 'Subcategory', 'text', 'Optional · For example, Live concert', { maxLength: 255 })}
          <FormField name="description" label="Description" error={errors.description} className="form-field--full" hint="Up to 255 characters. Explain what customers can expect.">
            <textarea className="resize-none" id="description" value={form.description} required maxLength={255} rows={4} disabled={saving} aria-invalid={Boolean(errors.description)} aria-describedby="description-error description-hint" onChange={(event) => setForm((value) => ({ ...value, description: event.target.value }))} />
          </FormField>
        </div></section>
        <section><h2>Date & tickets</h2><p>Ticket inventory starts at the capacity you set.</p><div className="organizer-form-grid">
          {field('eventDate', 'Event date', 'date', undefined, { required: true })}
          {field('eventTime', 'Event time', 'time', 'Local venue time', { required: true })}
          {field('bookingAvailableFrom', 'Bookings open', 'datetime-local', 'Optional · India time (IST). Leave blank to open bookings immediately.', { step: 1 })}
          {field('totalSeats', 'Total seats', 'number', editing ? `${committed} seats are held or confirmed. Capacity cannot be lower than this.` : 'The total number of tickets available.', { required: true, min: Math.max(1, committed), step: 1 })}
          {field('price', 'Ticket price (₹)', 'number', 'Use 0 for a free event.', { required: true, min: 0, step: '0.01' })}
        </div></section>
        <div className="form-save-feedback">{error && <div className="form-alert" role="alert">{error}</div>}</div>
        <div className="organizer-form-actions"><Link className="button button--outline" to={returnTo}>Cancel</Link><button className="button button--dark" type="submit" disabled={saving}><Save size={17} /> {saving ? 'Saving…' : editing ? 'Save changes' : 'Create event'}</button></div>
      </form>}
    <ConfirmationDialog open={blocker.state === 'blocked'} title={saving ? 'An event is being saved' : 'Leave without saving?'} onClose={() => blocker.reset?.()} onConfirm={() => blocker.proceed?.()} confirmLabel="Discard changes" busy={saving} danger>
      <p>{saving ? 'Wait for the request to finish so you can see whether it was saved.' : 'Your unsaved event details will be lost. Keep working to finish your changes.'}</p>
    </ConfirmationDialog>
  </div></div>;
}
