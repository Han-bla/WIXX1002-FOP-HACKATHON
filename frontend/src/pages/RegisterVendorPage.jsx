import { useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import AuthShell from '../components/AuthShell.jsx';
import ErrorBanner from '../components/ErrorBanner.jsx';
import Icon from '../components/Icon.jsx';
import { FullPageLoader } from '../components/Loaders.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { useToast } from '../context/ToastContext.jsx';
import { CAMPUS_LOCATIONS } from '../utils/constants.js';
import { fieldErrorFor } from '../utils/format.js';
import { homeForRole } from '../utils/navigation.js';

const EMPTY = {
  fullName: '',
  username: '',
  email: '',
  phone: '',
  businessName: '',
  businessLocation: 'Block A',
  password: '',
  confirmPassword: '',
};

export default function RegisterVendorPage() {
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
        role: 'VENDOR',
        fullName: form.fullName.trim(),
        username: form.username.trim(),
        email: form.email.trim(),
        phone: form.phone.trim(),
        businessName: form.businessName.trim(),
        businessLocation: form.businessLocation.trim(),
        password: form.password,
      });
      notify(`Vendor account created for ${signedIn.businessName || signedIn.fullName}.`);
      navigate('/vendor', { replace: true });
    } catch (registerError) {
      setError(registerError);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <AuthShell
      eyebrow="Vendor sign up"
      title="Bring your service to campus"
      subtitle="Create a listing, set your hours and manage bookings from one dashboard."
      asideTitle="Reach students where they already are."
      asideText="Publish your services once, then accept and track requests without leaving the hub."
      points={[
        'Create and update service listings',
        'Control availability and prices',
        'See incoming bookings and revenue',
      ]}
      footer={
        <p>
          Looking to book instead?{' '}
          <Link to="/register/student">Create a student account</Link>
        </p>
      }
    >
      <form className="form-stack" onSubmit={handleSubmit}>
        {error && <ErrorBanner title="Could not create your vendor account" error={error} />}

        <div className="form-grid form-grid-2">
          <div className="field">
            <label htmlFor="vendor-name">Contact name</label>
            <input
              id="vendor-name"
              className={`input${fieldErrorFor(error, 'fullName') ? ' input-error' : ''}`}
              value={form.fullName}
              onChange={(event) => update('fullName', event.target.value)}
              placeholder="Siti Aminah"
              autoComplete="name"
              maxLength={100}
              required
              autoFocus
            />
            {fieldErrorFor(error, 'fullName') && (
              <span className="field-error">{fieldErrorFor(error, 'fullName')}</span>
            )}
          </div>

          <div className="field">
            <label htmlFor="vendor-username">Username</label>
            <input
              id="vendor-username"
              className={`input${fieldErrorFor(error, 'username') ? ' input-error' : ''}`}
              value={form.username}
              onChange={(event) => update('username', event.target.value)}
              placeholder="printshop"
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
        </div>

        <div className="field">
          <label htmlFor="vendor-business">Business name</label>
          <input
            id="vendor-business"
            className={`input${fieldErrorFor(error, 'businessName') ? ' input-error' : ''}`}
            value={form.businessName}
            onChange={(event) => update('businessName', event.target.value)}
            placeholder="Campus Print"
            maxLength={100}
            required
          />
          {fieldErrorFor(error, 'businessName') && (
            <span className="field-error">{fieldErrorFor(error, 'businessName')}</span>
          )}
        </div>

        <div className="field">
          <label htmlFor="vendor-location">Main campus location</label>
          <input
            id="vendor-location"
            className={`input${fieldErrorFor(error, 'businessLocation') ? ' input-error' : ''}`}
            value={form.businessLocation}
            onChange={(event) => update('businessLocation', event.target.value)}
            list="vendor-location-options"
            placeholder="Block A"
            maxLength={80}
            required
          />
          <datalist id="vendor-location-options">
            {CAMPUS_LOCATIONS.map((location) => (
              <option key={location} value={location} />
            ))}
          </datalist>
          {fieldErrorFor(error, 'businessLocation') && (
            <span className="field-error">{fieldErrorFor(error, 'businessLocation')}</span>
          )}
        </div>

        <div className="form-grid form-grid-2">
          <div className="field">
            <label htmlFor="vendor-email">Email</label>
            <input
              id="vendor-email"
              type="email"
              className={`input${fieldErrorFor(error, 'email') ? ' input-error' : ''}`}
              value={form.email}
              onChange={(event) => update('email', event.target.value)}
              placeholder="print@campus.edu"
              autoComplete="email"
              maxLength={120}
              required
            />
            {fieldErrorFor(error, 'email') && (
              <span className="field-error">{fieldErrorFor(error, 'email')}</span>
            )}
          </div>

          <div className="field">
            <label htmlFor="vendor-phone">Phone</label>
            <input
              id="vendor-phone"
              type="tel"
              className={`input${fieldErrorFor(error, 'phone') ? ' input-error' : ''}`}
              value={form.phone}
              onChange={(event) => update('phone', event.target.value)}
              placeholder="0199999999"
              autoComplete="tel"
              maxLength={30}
              required
            />
            {fieldErrorFor(error, 'phone') && (
              <span className="field-error">{fieldErrorFor(error, 'phone')}</span>
            )}
          </div>
        </div>

        <div className="form-grid form-grid-2">
          <div className="field">
            <label htmlFor="vendor-password">Password</label>
            <input
              id="vendor-password"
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
            <label htmlFor="vendor-confirm">Confirm password</label>
            <input
              id="vendor-confirm"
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
          {submitting ? 'Creating account…' : 'Create vendor account'}
          {!submitting && <Icon name="arrowRight" size={18} />}
        </button>

        <p className="form-note">
          Vendor accounts are approved automatically for this MVP. You can add your
          first service as soon as you sign in.
        </p>
      </form>
    </AuthShell>
  );
}
