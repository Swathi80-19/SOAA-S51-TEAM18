import { useState } from 'react';
import { Link, NavLink } from 'react-router-dom';
import { LogOut, Menu, Ticket, UserRound, X } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { homeFor, isOrganizer } from '../utils/roles';

export default function Navbar() {
  const { user, logout } = useAuth();
  const [menuOpen, setMenuOpen] = useState(false);

  const links = isOrganizer(user) ? [
    { to: '/organizer', label: 'Manage events' },
  ] : [
    { to: '/', label: 'Home' },
    { to: '/events', label: 'Events' },
    { to: '/my-bookings', label: 'My bookings' },
  ];

  return (
    <header className="site-header">
      <nav className="nav-shell" aria-label="Main navigation">
        <Link to={homeFor(user)} className="brand" aria-label="StageFront home">
          <span className="brand-mark"><Ticket size={19} strokeWidth={2.4} /></span>
          <span>StageFront</span>
        </Link>

        <div className="desktop-nav">
          {links.map((link) => (
            <NavLink
              key={link.to}
              to={link.to}
              end={link.to === '/'}
              className={({ isActive }) => `nav-link ${isActive ? 'is-active' : ''}`}
            >
              {link.label}
            </NavLink>
          ))}
        </div>

        <div className="desktop-auth">
          {user ? (
            <div className="user-menu">
              <span className="user-avatar"><UserRound size={16} /></span>
              <span className="user-name">{user.name || user.email}</span>
              {isOrganizer(user) && <span className="role-label">Organizer</span>}
              <button onClick={logout} className="icon-button" aria-label="Sign out" title="Sign out">
                <LogOut size={17} />
              </button>
            </div>
          ) : (
            <>
              <Link to="/login" className="nav-link">Sign in</Link>
              <Link to="/register" className="button button--dark button--small">Get started</Link>
            </>
          )}
        </div>

        <button
          onClick={() => setMenuOpen((open) => !open)}
          className="mobile-menu-button"
          aria-label="Toggle menu"
          aria-expanded={menuOpen}
        >
          {menuOpen ? <X size={22} /> : <Menu size={22} />}
        </button>

        {menuOpen && (
          <div className="mobile-menu">
            {links.map((link) => (
              <Link key={link.to} to={link.to} className="mobile-menu-link" onClick={() => setMenuOpen(false)}>{link.label}</Link>
            ))}
            <div className="mobile-menu-actions">
              {user ? (
                <button onClick={logout} className="button button--outline">Sign out</button>
              ) : (
                <>
                  <Link to="/login" className="button button--outline" onClick={() => setMenuOpen(false)}>Sign in</Link>
                  <Link to="/register" className="button button--dark" onClick={() => setMenuOpen(false)}>Get started</Link>
                </>
              )}
            </div>
          </div>
        )}
      </nav>
    </header>
  );
}
