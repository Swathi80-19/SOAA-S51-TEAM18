const PALETTES = ['poster-violet', 'poster-sun', 'poster-blue', 'poster-coral', 'poster-ink'];

export function formatBookingOpening(value) {
  if (!value) return 'at the announced time';
  const instant = new Date(/(Z|[+-]\d{2}:\d{2})$/.test(value) ? value : `${value}+05:30`);
  if (Number.isNaN(instant.getTime())) return 'at the announced time';
  return `${new Intl.DateTimeFormat('en-IN', { dateStyle: 'medium', timeStyle: 'short', timeZone: 'Asia/Kolkata' }).format(instant)} IST`;
}

export function normalizeEvent(event) {
  if (!event || !Number.isInteger(Number(event.eventId)) || Number(event.eventId) <= 0) {
    throw new Error('EventService returned an invalid event.');
  }
  const date = event.eventDate;
  return {
    ...event,
    eventId: Number(event.eventId),
    eventName: event.eventName || `Event ${event.eventId}`,
    eventDate: date && !date.includes('T') && event.eventTime ? `${date}T${event.eventTime}` : date,
    priceFrom: Number(event.price ?? event.priceFrom) || 0,
    totalSeats: Number(event.totalSeats) || 0,
    availableSeats: Number(event.availableSeats) || 0,
    category: event.category || 'Live event',
    city: event.city || '',
    location: event.location || 'Venue to be announced',
    palette: event.palette || PALETTES[Number(event.eventId) % PALETTES.length],
  };
}

export function formatEventDate(value, options = {}) {
  const date = value ? new Date(value) : null;
  if (!date || Number.isNaN(date.getTime())) return 'Date to be announced';
  return new Intl.DateTimeFormat('en-IN', {
    day: 'numeric', month: 'short', year: options.year === false ? undefined : 'numeric', ...options,
  }).format(date);
}

export function formatEventTime(value) {
  const date = value ? new Date(value) : null;
  if (!date || Number.isNaN(date.getTime())) return 'Time to be announced';
  return date.toLocaleTimeString('en-IN', { hour: 'numeric', minute: '2-digit' });
}

export function formatCurrency(value) {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency', currency: 'INR', maximumFractionDigits: 0,
  }).format(Number(value) || 0);
}
