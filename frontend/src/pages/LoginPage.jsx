import { useState } from 'react';
import { Link, Navigate, useNavigate, useSearchParams } from 'react-router-dom';
import AuthShell from '../components/AuthShell.jsx';
import ErrorBanner from '../components/ErrorBanner.jsx';
import Icon from '../components/Icon.jsx';
import { FullPageLoader } from '../components/Loaders.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { useToast } from '../context/ToastContext.jsx';
import { homeForRole, safeNextPath } from '../utils/navigation.js';

export default function LoginPage() {
  const { user, initialising, login } = useAuth();
  const { notify } = useToast();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const next = searchParams.get('next') || '';

  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  if (initialising) return <FullPageLoader />;
  if (user) return <Navigate to={safeNextPath(next, homeForRole(user))} replace />;

  async function handleSubmit(event) {
    event.preventDefault();
    setSubmitting(true);
    setError(null);

    try {
      const signedIn = await login(identifier.trim(), password);
      notify(`Welcome back, ${signedIn.fullName}.`);
      navigate(safeNextPath(next, homeForRole(signedIn)), { replace: true });
    } catch (loginError) {
      setError(loginError);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <AuthShell
      eyebrow="Welcome back"
      title="Log in to Campus Errand Hub"
      subtitle="Use your username or email address to continue."
      asideTitle="Pick up where you left off."
      asideText="Your bookings, services and saved plans are waiting on the other side."
      footer={
        <p>
          New here? <Link to="/register">Create an account</Link>
        </p>
      }
    >
      <form className="form-stack" onSubmit={handleSubmit}>
        {error && <ErrorBanner title="Could not sign you in" error={error} />}

        <div className="field">
          <label htmlFor="login-identifier">Username or email</label>
          <div className="input-wrap">
            <span className="input-icon">
              <Icon name="user" size={18} />
            </span>
            <input
              id="login-identifier"
              className="input input-with-icon"
              value={identifier}
              onChange={(event) => setIdentifier(event.target.value)}
              placeholder="ali or ali@campus.edu"
              autoComplete="username"
              required
              autoFocus
            />
          </div>
        </div>

        <div className="field">
          <label htmlFor="login-password">Password</label>
          <div className="input-wrap">
            <span className="input-icon">
              <Icon name="lock" size={18} />
            </span>
            <input
              id="login-password"
              type={showPassword ? 'text' : 'password'}
              className="input input-with-icon input-with-action"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              placeholder="Your password"
              autoComplete="current-password"
              required
            />
            <button
              type="button"
              className="input-action"
              onClick={() => setShowPassword((visible) => !visible)}
              aria-label={showPassword ? 'Hide password' : 'Show password'}
            >
              <Icon name={showPassword ? 'eyeOff' : 'eye'} size={18} />
            </button>
          </div>
        </div>

        <button type="submit" className="btn btn-primary btn-block btn-lg" disabled={submitting}>
          {submitting ? 'Signing in…' : 'Log in'}
          {!submitting && <Icon name="arrowRight" size={18} />}
        </button>

        <p className="form-note">
          Sessions last 8 hours. Restarting the backend signs everyone out because
          tokens are kept in memory.
        </p>
      </form>
    </AuthShell>
  );
}
