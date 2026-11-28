import { ArrowUpRight, Ticket } from 'lucide-react';
import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { homeFor, isOrganizer } from '../utils/roles';

export default function Footer() {
  const { user } = useAuth();
  return (
    <footer className="site-footer">
      <div className="container-shell footer-grid">
        <div>
          <Link to={homeFor(user)} className="brand brand--light">
            <span className="brand-mark"><Ticket size={19} /></span>
            <span>StageFront</span>
          </Link>
          <p className="footer-note">Good seats. Clear choices. No booking drama.</p>
        </div>
        <div className="footer-links">
          {!isOrganizer(user) && <Link to="/events">Explore events <ArrowUpRight size={15} /></Link>}
          {isOrganizer(user) ? <Link to="/organizer">Manage events <ArrowUpRight size={15} /></Link> : <Link to="/my-bookings">Find a booking <ArrowUpRight size={15} /></Link>}
          <Link to="/login">Account <ArrowUpRight size={15} /></Link>
        </div>
        <div className="footer-service">
          <span className="service-dot" />
          <div><strong>Made for live experiences</strong><small>Your next good night starts here.</small></div>
        </div>
      </div>
      <div className="container-shell footer-bottom">
        <span>&copy; {new Date().getFullYear()} StageFront</span>
        <span>Built for the rush.</span>
      </div>
    </footer>
  );
}
