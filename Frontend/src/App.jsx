import { createBrowserRouter, createRoutesFromElements, RouterProvider, Route, Navigate } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import { EventsProvider } from './context/EventsContext';
import RequireAuth from './components/RequireAuth';
import Layout from './components/Layout';
import LandingPage from './pages/LandingPage';
import EventsPage from './pages/EventsPage';
import EventDetailPage from './pages/EventDetailPage';
import BookingPage from './pages/BookingPage';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import MyBookingsPage from './pages/MyBookingsPage';
import NotFoundPage from './pages/NotFoundPage';
import OrganizerPage from './pages/OrganizerPage';
import EventFormPage from './pages/EventFormPage';
import EventAttendeesPage from './pages/EventAttendeesPage';
import { isOrganizer, ORGANIZER_ROLES } from './utils/roles';

function Home() {
  const { user, initializing } = useAuth();
  if (initializing) return <div className="page-loader" role="status"><span className="spinner" /> Checking your session…</div>;
  return isOrganizer(user) ? <Navigate to="/organizer" replace /> : <LandingPage />;
}

const router = createBrowserRouter(createRoutesFromElements(
  <Route path="/" element={<Layout />}>
    <Route index element={<Home />} />
    <Route path="events" element={<EventsPage />} />
    <Route path="events/:eventId" element={<EventDetailPage />} />
    <Route element={<RequireAuth />}>
      <Route path="bookings/:bookingId" element={<BookingPage />} />
      <Route path="my-bookings" element={<MyBookingsPage />} />
    </Route>
    <Route element={<RequireAuth roles={ORGANIZER_ROLES} />}>
      <Route path="organizer" element={<OrganizerPage />} />
      <Route path="organizer/events/new" element={<EventFormPage key="new" />} />
      <Route path="organizer/events/:eventId/edit" element={<EventFormPage key="edit" />} />
      <Route path="organizer/events/:eventId/attendees" element={<EventAttendeesPage />} />
    </Route>
    <Route path="login" element={<LoginPage />} />
    <Route path="register" element={<RegisterPage />} />
    <Route path="*" element={<NotFoundPage />} />
  </Route>
));

export default function App() {
  return (
    <AuthProvider>
      <EventsProvider>
      <RouterProvider router={router} />
      </EventsProvider>
    </AuthProvider>
  );
}
