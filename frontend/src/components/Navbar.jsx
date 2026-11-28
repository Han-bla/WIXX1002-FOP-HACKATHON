import { useEffect, useState } from 'react';
import { Link, NavLink, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext.jsx';
import { useToast } from '../context/ToastContext.jsx';
import { ROLE_LABELS } from '../utils/constants.js';
import { initials } from '../utils/format.js';
import Icon from './Icon.jsx';
import Logo from './Logo.jsx';

function roleHome(user) {
  if (!user) return '/';
  if (user.role === 'STUDENT') return '/student';
  if (user.role === 'VENDOR') return '/vendor';
  return '/';
}

export default function Navbar() {
  const { user, isStudent, isVendor, logout } = useAuth();
  const { notify } = useToast();
  const navigate = useNavigate();
  const location = useLocation();
  const [menuOpen, setMenuOpen] = useState(false);
  const [signingOut, setSigningOut] = useState(false);

  useEffect(() => {
    setMenuOpen(false);
  }, [location.pathname, location.search]);

  async function handleLogout() {
    setSigningOut(true);
    try {
      await logout();
      notify('You have been signed out.', 'info');
      navigate('/');
    } finally {
      setSigningOut(false);
    }
  }

  const links = [{ to: '/marketplace', label: 'Marketplace' }];
  if (isStudent) {
    links.push({ to: '/student/assistant', label: 'Smart Assistant' });
    links.push({ to: '/student/bookings', label: 'My bookings' });
  }
  if (isVendor) {
    links.push({ to: '/vendor', label: 'Vendor dashboard' });
  }

  return (
    <header className="site-header">
      <div className="container nav-shell">
        <Logo variant="light" />

        <nav className="nav-links" aria-label="Main navigation">
          {links.map((link) => (
            <NavLink
              key={link.to}
              to={link.to}
              className={({ isActive }) => `nav-link${isActive ? ' is-active' : ''}`}
            >
              {link.label}
            </NavLink>
          ))}
        </nav>

        <div className="nav-actions">
          {user ? (
            <>
              <Link to={roleHome(user)} className="nav-user" title="Open your dashboard">
                <span className="avatar avatar-sm">{initials(user.fullName)}</span>
                <span className="nav-user-text">
                  <strong>{user.fullName}</strong>
                  <small>{ROLE_LABELS[user.role] || user.role}</small>
                </span>
              </Link>
              <button
                type="button"
                className="btn btn-ghost-light btn-sm nav-logout"
                onClick={handleLogout}
                disabled={signingOut}
              >
                <Icon name="logout" size={17} />
                <span>{signingOut ? 'Signing out…' : 'Sign out'}</span>
              </button>
            </>
          ) : (
            <>
              <Link to="/login" className="nav-link nav-login">
                Log in
              </Link>
              <Link to="/register" className="btn btn-primary btn-sm">
                Get started
              </Link>
            </>
          )}
        </div>

        <button
          type="button"
          className="nav-toggle"
          onClick={() => setMenuOpen((open) => !open)}
          aria-expanded={menuOpen}
          aria-controls="mobile-navigation"
          aria-label={menuOpen ? 'Close menu' : 'Open menu'}
        >
          <Icon name={menuOpen ? 'close' : 'menu'} size={24} />
        </button>
      </div>

      {menuOpen && (
        <div className="mobile-menu" id="mobile-navigation">
          <nav className="container mobile-links" aria-label="Mobile navigation">
            {links.map((link) => (
              <NavLink
                key={link.to}
                to={link.to}
                className={({ isActive }) => `mobile-link${isActive ? ' is-active' : ''}`}
              >
                {link.label}
              </NavLink>
            ))}
            {user ? (
              <div className="mobile-user">
                <div className="mobile-user-row">
                  <span className="avatar avatar-sm">{initials(user.fullName)}</span>
                  <span>
                    <strong>{user.fullName}</strong>
                    <small>{ROLE_LABELS[user.role] || user.role}</small>
                  </span>
                </div>
                <button
                  type="button"
                  className="btn btn-secondary btn-block"
                  onClick={handleLogout}
                  disabled={signingOut}
                >
                  <Icon name="logout" size={17} />
                  {signingOut ? 'Signing out…' : 'Sign out'}
                </button>
              </div>
            ) : (
              <div className="mobile-auth">
                <Link to="/login" className="btn btn-secondary btn-block">
                  Log in
                </Link>
                <Link to="/register" className="btn btn-primary btn-block">
                  Create an account
                </Link>
              </div>
            )}
          </nav>
        </div>
      )}
    </header>
  );
}
