import { Outlet, useLocation } from 'react-router-dom';
import { useEffect } from 'react';
import Navbar from './Navbar';
import Footer from './Footer';

export default function Layout() {
  const { pathname } = useLocation();
  useEffect(() => {
    const title = pathname.endsWith('/attendees') ? 'Event attendees' : pathname.endsWith('/edit') ? 'Edit event'
      : pathname.endsWith('/new') ? 'Create event' : pathname.startsWith('/organizer') ? 'Manage events'
        : pathname === '/login' ? 'Sign in' : pathname === '/register' ? 'Create account' : pathname === '/my-bookings' ? 'My bookings' : 'Live events';
    document.title = `${title} · StageFront`;
  }, [pathname]);
  return (
    <div className="app-shell">
      <Navbar />
      <main id="main-content" className="main-content">
        <Outlet />
      </main>
      <Footer />
    </div>
  );
}
