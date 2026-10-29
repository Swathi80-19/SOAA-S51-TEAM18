const STORAGE_KEY = 'stagefront_booking_ids';

export function getSavedBookingIds() {
  try {
    const value = JSON.parse(localStorage.getItem(STORAGE_KEY) || '[]');
    return Array.isArray(value) ? value : [];
  } catch {
    return [];
  }
}

export function saveBookingId(bookingId) {
  const id = Number(bookingId);
  if (!Number.isInteger(id) || id <= 0) return;
  const next = [id, ...getSavedBookingIds().filter((item) => item !== id)].slice(0, 20);
  localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
}

export function removeBookingId(bookingId) {
  const id = Number(bookingId);
  localStorage.setItem(
    STORAGE_KEY,
    JSON.stringify(getSavedBookingIds().filter((item) => item !== id)),
  );
}
