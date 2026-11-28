import axios from 'axios';
import { normalizeEvent } from '../data/events';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' },
});

api.interceptors.request.use((config) => {
  const isPublicAuth = ['/users/login', '/users/register'].includes(config.url);
  const token = localStorage.getItem('sf_token');
  if (!isPublicAuth && token && !config.headers.Authorization) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use((response) => response, (error) => {
  if (error.response?.status === 401 && error.config?.headers?.Authorization) {
    localStorage.removeItem('sf_token');
    localStorage.removeItem('sf_user');
    window.dispatchEvent(new Event('sf:session-expired'));
  }
  return Promise.reject(error);
});

const normalizeAvailability = ({ data, ...response }) => ({
  ...response,
  data: { ...data, heldSeats: data.seatsHeld ?? data.heldSeats ?? 0, bookedSeats: data.seatsBooked ?? data.bookedSeats ?? 0 },
});

export const bookingApi = {
  checkAvailability: (eventId, config) => api.get(`/bookings/availability/${eventId}`, config).then(normalizeAvailability),
  holdSeats: ({ eventId, seatCount }) => api.post('/bookings/hold', { eventId, seatCount }),
  confirmBooking: (bookingId) => api.post(`/bookings/confirm/${bookingId}`),
  cancelBooking: (bookingId) => api.post(`/bookings/cancel/${bookingId}`),
  getBooking: (bookingId, config) => api.get(`/bookings/displayBooking/${bookingId}`, config),
  getMyBookings: (config) => api.get('/bookings', config),
};

export const eventApi = {
  create: (event) => api.post('/events/addEvent', event),
  update: (eventId, event) => api.put(`/events/updateEventById/${eventId}`, event),
  remove: (eventId) => api.delete(`/events/removeEventById/${eventId}`),
  attendees: (eventId, config) => api.get(`/events/users/${eventId}`, config),
  getAllEvents: async (config) => {
    const response = await api.get('/events/displayEvents', config);
    if (!Array.isArray(response.data)) throw new Error('EventService returned an invalid event list.');
    return { ...response, data: response.data.map(normalizeEvent) };
  },
  getEvent: async (eventId, config) => {
    const response = await api.get(`/events/displayEventById/${eventId}`, config);
    return { ...response, data: normalizeEvent(response.data) };
  },
};

export const authApi = {
  login: (credentials) => api.post('/users/login', credentials),
  register: (data) => api.post('/users/register', data),
  profile: (config) => api.get('/users/profile', config),
};

export function getApiError(error, fallback = 'Something went wrong. Please try again.') {
  if (axios.isCancel(error)) return '';
  if (!error?.response) return error?.message === 'Network Error' || error?.code
    ? 'Cannot reach the server. Check that the API Gateway and services are running, then try again.'
    : error?.message || fallback;
  const body = error.response.data;
  if (typeof body === 'string' && body.trim() && !body.trim().startsWith('<')) return body;
  if (body?.message) return body.message;
  if (error.response.status === 401) return 'Your session has expired. Please sign in again.';
  if (error.response.status === 403) return 'You do not have access to this resource.';
  if (error.response.status >= 500) return 'A service is unavailable. Please try again shortly.';
  return body?.error || fallback;
}

export default api;
