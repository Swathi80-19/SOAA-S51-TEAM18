import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { Link } from 'react-router-dom';

export default function RequireAuth({ roles }) {
  const { user, initializing } = useAuth();
  const location = useLocation();
  if (initializing) return <div className="page-loader"><span className="spinner" /><p>Checking your session…</p></div>;
  if (user && roles && !roles.includes(user.role)) return (
    <div className="page-wrap container-narrow empty-state">
      <h1>Organizer access required</h1>
      <p>This workspace is for organizer accounts. You can continue browsing events with your customer account.</p>
      <Link to="/events" className="button button--dark">Browse events</Link>
    </div>
  );
  return user ? <Outlet /> : <Navigate to="/login" replace state={{ returnUrl: location.pathname + location.search }} />;
}
