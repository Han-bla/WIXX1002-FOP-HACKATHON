import { useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import AuthShell from '../components/AuthShell.jsx';
import ErrorBanner from '../components/ErrorBanner.jsx';
import Icon from '../components/Icon.jsx';
import { FullPageLoader } from '../components/Loaders.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { useToast } from '../context/ToastContext.jsx';
import { fieldErrorFor } from '../utils/format.js';
import { homeForRole } from '../utils/navigation.js';

const EMPTY = {
  fullName: '',
  username: '',
  email: '',
  phone: '',
  studentNumber: '',
  password: '',
  confirmPassword: '',
};

export default function RegisterStudentPage() {
  const { user, initialising, register } = useAuth();
  const { notify } = useToast();
  const navigate = useNavigate();
  const [form, setForm] = useState(EMPTY);
  const [error, setError] = useState(null);
  const [confirmError, setConfirmError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  if (initialising) return <FullPageLoader />;
  if (user) return <Navigate to={homeForRole(user)} replace />;

  function update(field, value) {
    setForm((current) => ({ ...current, [field]: value }));
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setConfirmError('');

    if (form.password !== form.confirmPassword) {
      setConfirmError('Passwords do not match.');
      return;
    }

    setSubmitting(true);
    setError(null);

    try {
      const signedIn = await register({
        role: 'STUDENT',
        fullName: form.fullName.trim(),
        username: form.username.trim(),
        email: form.email.trim(),
        phone: form.phone.trim(),
        studentNumber: form.studentNumber.trim(),
        password: form.password,
      });
      notify(`Welcome to Campus Errand Hub, ${signedIn.fullName}.`);
      navigate('/student', { replace: true });
    } catch (registerError) {
      setError(registerError);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <AuthShell
      eyebrow="Student sign up"
      title="Create your student account"
      subtitle="Book campus services and plan your errands in one place."
      asideTitle="Your timetable is busy enough."
      asideText="Let the hub handle the queue, the travel time and the deadline maths."
      points={[
        'Book services and track each status',
        'Plan multiple errands in one route',
        'See deadline warnings before you leave',
      ]}
      footer={
        <p>
          Want to offer a service instead?{' '}
          <Link to="/register/vendor">Create a vendor account</Link>
        </p>
      }
    >
      <form className="form-stack" onSubmit={handleSubmit}>
        {error && <ErrorBanner title="Could not create your account" error={error} />}

        <div className="field">
          <label htmlFor="student-name">Full name</label>
          <input
            id="student-name"
            className={`input${fieldErrorFor(error, 'fullName') ? ' input-error' : ''}`}
            value={form.fullName}
            onChange={(event) => update('fullName', event.target.value)}
            placeholder="Ali Rahman"
            autoComplete="name"
            maxLength={100}
            required
            autoFocus
          />
          {fieldErrorFor(error, 'fullName') && (
            <span className="field-error">{fieldErrorFor(error, 'fullName')}</span>
          )}
        </div>

        <div className="form-grid form-grid-2">
          <div className="field">
            <label htmlFor="student-username">Username</label>
            <input
              id="student-username"
              className={`input${fieldErrorFor(error, 'username') ? ' input-error' : ''}`}
              value={form.username}
              onChange={(event) => update('username', event.target.value)}
              placeholder="ali"
              autoComplete="username"
              minLength={3}
              maxLength={20}
              pattern="[A-Za-z0-9_.]+"
              title="3–20 letters, digits, underscores or dots."
              required
            />
            {fieldErrorFor(error, 'username') ? (
              <span className="field-error">{fieldErrorFor(error, 'username')}</span>
            ) : (
              <span className="field-hint">3–20 letters, digits, _ or .</span>
            )}
          </div>

          <div className="field">
            <label htmlFor="student-number">Student number</label>
            <input
              id="student-number"
              className={`input${fieldErrorFor(error, 'studentNumber') ? ' input-error' : ''}`}
              value={form.studentNumber}
              onChange={(event) => update('studentNumber', event.target.value)}
              placeholder="A1001"
              maxLength={30}
              required
            />
            {fieldErrorFor(error, 'studentNumber') && (
              <span className="field-error">{fieldErrorFor(error, 'studentNumber')}</span>
            )}
          </div>
        </div>

        <div className="field">
          <label htmlFor="student-email">Email</label>
          <input
            id="student-email"
            type="email"
            className={`input${fieldErrorFor(error, 'email') ? ' input-error' : ''}`}
            value={form.email}
            onChange={(event) => update('email', event.target.value)}
            placeholder="ali@campus.edu"
            autoComplete="email"
            maxLength={120}
            required
          />
          {fieldErrorFor(error, 'email') && (
            <span className="field-error">{fieldErrorFor(error, 'email')}</span>
          )}
        </div>

        <div className="field">
          <label htmlFor="student-phone">Phone</label>
          <input
            id="student-phone"
            type="tel"
            className={`input${fieldErrorFor(error, 'phone') ? ' input-error' : ''}`}
            value={form.phone}
            onChange={(event) => update('phone', event.target.value)}
            placeholder="0123456789"
            autoComplete="tel"
            maxLength={30}
            required
          />
          {fieldErrorFor(error, 'phone') && (
            <span className="field-error">{fieldErrorFor(error, 'phone')}</span>
          )}
        </div>

        <div className="form-grid form-grid-2">
          <div className="field">
            <label htmlFor="student-password">Password</label>
            <input
              id="student-password"
              type="password"
              className={`input${fieldErrorFor(error, 'password') ? ' input-error' : ''}`}
              value={form.password}
              onChange={(event) => update('password', event.target.value)}
              placeholder="At least 8 characters"
              autoComplete="new-password"
              minLength={8}
              maxLength={64}
              required
            />
            <span className="field-hint">8–64 characters, with a letter and a digit.</span>
          </div>

          <div className="field">
            <label htmlFor="student-confirm">Confirm password</label>
            <input
              id="student-confirm"
              type="password"
              className={`input${confirmError ? ' input-error' : ''}`}
              value={form.confirmPassword}
              onChange={(event) => update('confirmPassword', event.target.value)}
              placeholder="Repeat your password"
              autoComplete="new-password"
              required
            />
            {confirmError && <span className="field-error">{confirmError}</span>}
          </div>
        </div>

        <button type="submit" className="btn btn-primary btn-block btn-lg" disabled={submitting}>
          {submitting ? 'Creating account…' : 'Create student account'}
          {!submitting && <Icon name="arrowRight" size={18} />}
        </button>

        <p className="form-note">
          By registering you agree to use the marketplace respectfully. Passwords
          are stored as salted PBKDF2 hashes, never as plain text.
        </p>
      </form>
    </AuthShell>
  );
}
