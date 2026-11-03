import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function RequireAuth() {
  const { user, initializing } = useAuth();
  const location = useLocation();
  if (initializing) return <div className="page-loader"><span className="spinner" /><p>Checking your session…</p></div>;
  return user ? <Outlet /> : <Navigate to="/login" replace state={{ returnUrl: location.pathname + location.search }} />;
}
