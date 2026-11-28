import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { createBooking } from '../api/bookings.js';
import { checkServiceAvailability, getService } from '../api/services.js';
import Badge from '../components/Badge.jsx';
import EmptyState from '../components/EmptyState.jsx';
import ErrorBanner from '../components/ErrorBanner.jsx';
import Icon from '../components/Icon.jsx';
import PageLoader, { InlineLoader } from '../components/Loaders.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { useToast } from '../context/ToastContext.jsx';
import { CATEGORY_BY_VALUE } from '../utils/constants.js';
import {
  defaultBookingSlot,
  formatDate,
  formatDateTime,
  formatEnum,
  formatPrice,
  formatTime,
  initials,
  todayISO,
} from '../utils/format.js';

export default function ServiceDetailsPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { user, isStudent } = useAuth();
  const { notify } = useToast();

  const [slot] = useState(() => defaultBookingSlot());
  const [service, setService] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [reloadKey, setReloadKey] = useState(0);

  const [bookingDate, setBookingDate] = useState(slot.date);
  const [bookingTime, setBookingTime] = useState(slot.time);
  const [notes, setNotes] = useState('');
  const [booking, setBooking] = useState(null);
  const [bookingError, setBookingError] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  const [availability, setAvailability] = useState(null);
  const [availabilityLoading, setAvailabilityLoading] = useState(false);
  const [availabilityError, setAvailabilityError] = useState(null);

  useEffect(() => {
    let ignore = false;
    setLoading(true);
    setError(null);
    setService(null);

    getService(id)
      .then((data) => {
        if (!ignore) setService(data);
      })
      .catch((loadError) => {
        if (!ignore) setError(loadError);
      })
      .finally(() => {
        if (!ignore) setLoading(false);
      });

    return () => {
      ignore = true;
    };
  }, [id, reloadKey]);

  useEffect(() => {
    if (!service || !bookingTime) return undefined;
    let ignore = false;
    setAvailabilityLoading(true);
    setAvailabilityError(null);

    const timer = window.setTimeout(() => {
      checkServiceAvailability(service.id, bookingTime)
        .then((data) => {
          if (!ignore) setAvailability(data);
        })
        .catch((checkError) => {
          if (!ignore) {
            setAvailability(null);
            setAvailabilityError(checkError);
          }
        })
        .finally(() => {
          if (!ignore) setAvailabilityLoading(false);
        });
    }, 350);

    return () => {
      ignore = true;
      window.clearTimeout(timer);
    };
  }, [service, bookingTime]);

  async function handleBooking(event) {
    event.preventDefault();
    setSubmitting(true);
    setBookingError(null);

    try {
      const created = await createBooking({
        serviceId: Number(id),
        scheduledDate: bookingDate,
        scheduledTime: bookingTime,
        notes: notes.trim() || undefined,
      });
      setBooking(created);
      notify('Booking request sent to the vendor.');
    } catch (submitError) {
      setBookingError(submitError);
    } finally {
      setSubmitting(false);
    }
  }

  function bookAnother() {
    setBooking(null);
    setBookingError(null);
    const nextSlot = defaultBookingSlot();
    setBookingDate(nextSlot.date);
    setBookingTime(nextSlot.time);
    setNotes('');
  }

  if (loading) return <PageLoader label="Loading service details…" />;

  if (error || !service) {
    return (
      <section className="section">
        <div className="container narrow-container">
          <ErrorBanner
            title="Could not load this service"
            error={error}
            onRetry={() => setReloadKey((key) => key + 1)}
          />
          <Link to="/marketplace" className="btn btn-secondary">
            <Icon name="arrowLeft" size={17} />
            Back to marketplace
          </Link>
        </div>
      </section>
    );
  }

  const category = CATEGORY_BY_VALUE[service.category] || {
    label: formatEnum(service.category),
    icon: 'grid',
  };
  const openNow = availability?.available && availability?.openAtRequestedTime;
  const bookingAllowed = service.available;

  return (
    <section className="section service-details-page">
      <div className="container">
        <nav className="breadcrumb" aria-label="Breadcrumb">
          <Link to="/marketplace">Marketplace</Link>
          <Icon name="chevronRight" size={14} />
          <Link to={`/marketplace?category=${service.category}`}>{category.label}</Link>
          <Icon name="chevronRight" size={14} />
          <span>{service.title}</span>
        </nav>

        <div className="service-detail-layout">
          <div className="service-detail-main">
            <div className="service-detail-head">
              <div className="service-detail-badges">
                <Badge tone="blue">
                  <Icon name={category.icon} size={14} />
                  {category.label}
                </Badge>
                <Badge tone={service.available ? 'green' : 'slate'} dot>
                  {service.available ? 'Available for booking' : 'Unavailable'}
                </Badge>
              </div>
              <h1>{service.title}</h1>
              <div className="service-detail-vendor">
                <span className="avatar avatar-sm">{initials(service.vendorName)}</span>
                <div>
                  <strong>{service.vendorName}</strong>
                  <span>
                    <Icon name="mapPin" size={14} />
                    {service.location}
                  </span>
                </div>
              </div>
            </div>

            <div className="panel">
              <h2>About this service</h2>
              <p className="service-long-description">{service.description}</p>

              <div className="detail-grid">
                <div className="detail-item">
                  <span className="detail-icon">
                    <Icon name="wallet" size={18} />
                  </span>
                  <div>
                    <small>Price</small>
                    <strong>{formatPrice(service.price)}</strong>
                  </div>
                </div>
                <div className="detail-item">
                  <span className="detail-icon">
                    <Icon name="clock" size={18} />
                  </span>
                  <div>
                    <small>Service duration</small>
                    <strong>{service.durationMinutes} minutes</strong>
                  </div>
                </div>
                <div className="detail-item">
                  <span className="detail-icon">
                    <Icon name="calendar" size={18} />
                  </span>
                  <div>
                    <small>Opening hours</small>
                    <strong>{service.openingHoursText}</strong>
                  </div>
                </div>
                <div className="detail-item">
                  <span className="detail-icon">
                    <Icon name="mapPin" size={18} />
                  </span>
                  <div>
                    <small>Location</small>
                    <strong>{service.location}</strong>
                  </div>
                </div>
              </div>
            </div>

            <div className="panel">
              <h2>Check opening hours</h2>
              <p className="muted">
                The vendor's opening hours and availability are checked by the
                backend, not by this page.
              </p>
              <div className="availability-row">
                <div className="field">
                  <label htmlFor="availability-time">Time</label>
                  <input
                    id="availability-time"
                    type="time"
                    className="input"
                    value={bookingTime}
                    onChange={(event) => setBookingTime(event.target.value)}
                    required
                  />
                </div>
                <div className="availability-result" aria-live="polite">
                  {availabilityLoading && <InlineLoader label="Checking…" />}
                  {!availabilityLoading && availabilityError && (
                    <span className="availability-bad">
                      <Icon name="alert" size={16} />
                      {availabilityError.message}
                    </span>
                  )}
                  {!availabilityLoading && !availabilityError && availability && (
                    <span className={openNow ? 'availability-good' : 'availability-bad'}>
                      <Icon name={openNow ? 'checkCircle' : 'alert'} size={17} />
                      {availability.message}
                    </span>
                  )}
                </div>
              </div>
            </div>

            <div className="panel">
              <h2>How booking works</h2>
              <ol className="how-list">
                <li>
                  <span>1</span>
                  <div>
                    <strong>Send a request</strong>
                    <p>The vendor receives your requested date and time.</p>
                  </div>
                </li>
                <li>
                  <span>2</span>
                  <div>
                    <strong>The vendor responds</strong>
                    <p>Accepted, rejected or cancelled — the backend enforces the rules.</p>
                  </div>
                </li>
                <li>
                  <span>3</span>
                  <div>
                    <strong>Track it to completion</strong>
                    <p>Follow every status change from your bookings page.</p>
                  </div>
                </li>
              </ol>
            </div>
          </div>

          <aside className="booking-panel">
            <div className="card booking-panel-card">
              {booking ? (
                <div className="booking-success">
                  <span className="success-icon">
                    <Icon name="checkCircle" size={30} />
                  </span>
                  <h2>Request sent</h2>
                  <p>
                    Booking #{booking.id} for <strong>{booking.serviceTitle}</strong> is{' '}
                    <Badge tone="amber" dot>
                      {formatEnum(booking.status)}
                    </Badge>
                  </p>
                  <dl className="success-summary">
                    <div>
                      <dt>When</dt>
                      <dd>{formatDateTime(booking.scheduledDate, booking.scheduledTime)}</dd>
                    </div>
                    <div>
                      <dt>Vendor</dt>
                      <dd>{booking.vendorName}</dd>
                    </div>
                    <div>
                      <dt>Total</dt>
                      <dd>{formatPrice(booking.totalPrice)}</dd>
                    </div>
                  </dl>
                  <button
                    type="button"
                    className="btn btn-primary btn-block"
                    onClick={() => navigate('/student/bookings')}
                  >
                    View my bookings
                    <Icon name="arrowRight" size={17} />
                  </button>
                  <button type="button" className="btn btn-secondary btn-block" onClick={bookAnother}>
                    Book another slot
                  </button>
                </div>
              ) : (
                <>
                  <div className="booking-panel-head">
                    <div>
                      <span className="eyebrow">Book this service</span>
                      <h2>{formatPrice(service.price)}</h2>
                      <span className="muted">Final price is set by the backend.</span>
                    </div>
                    <Badge tone={service.available ? 'green' : 'slate'} dot>
                      {service.available ? 'Open for requests' : 'Unavailable'}
                    </Badge>
                  </div>

                  {!user && (
                    <div className="booking-guest">
                      <Icon name="lock" size={20} />
                      <p>Log in with a student account to request this booking.</p>
                      <Link
                        to={`/login?next=${encodeURIComponent(`/services/${id}`)}`}
                        className="btn btn-primary btn-block"
                      >
                        Log in to book
                      </Link>
                      <Link to="/register/student" className="btn btn-secondary btn-block">
                        Create a student account
                      </Link>
                    </div>
                  )}

                  {user && !isStudent && (
                    <div className="booking-guest">
                      <Icon name="info" size={20} />
                      <p>
                        You are signed in as a {formatEnum(user.role).toLowerCase()}. Only
                        student accounts can create bookings.
                      </p>
                      <Link to="/marketplace" className="btn btn-secondary btn-block">
                        Keep browsing
                      </Link>
                    </div>
                  )}

                  {isStudent && (
                    <form className="form-stack booking-form" onSubmit={handleBooking}>
                      {bookingError && (
                        <ErrorBanner title="Booking could not be created" error={bookingError} />
                      )}

                      {!bookingAllowed && (
                        <div className="alert alert-warning" role="status">
                          <Icon name="alert" size={19} />
                          <div className="alert-body">
                            <strong>This listing is switched off</strong>
                            <p>The vendor is not accepting new requests right now.</p>
                          </div>
                        </div>
                      )}

                      <div className="field">
                        <label htmlFor="booking-date">Date</label>
                        <input
                          id="booking-date"
                          type="date"
                          className="input"
                          value={bookingDate}
                          min={todayISO()}
                          onChange={(event) => setBookingDate(event.target.value)}
                          required
                        />
                      </div>

                      <div className="field">
                        <label htmlFor="booking-time">Time</label>
                        <input
                          id="booking-time"
                          type="time"
                          className="input"
                          value={bookingTime}
                          onChange={(event) => setBookingTime(event.target.value)}
                          required
                        />
                        <span className="field-hint">
                          Opening hours: {service.openingHoursText}. The whole service
                          must fit inside them.
                        </span>
                      </div>

                      <div className="field">
                        <label htmlFor="booking-notes">
                          Notes <span className="label-optional">optional</span>
                        </label>
                        <textarea
                          id="booking-notes"
                          className="input textarea"
                          value={notes}
                          onChange={(event) => setNotes(event.target.value)}
                          placeholder="e.g. Print 40 pages, double-sided"
                          rows={3}
                          maxLength={500}
                        />
                        <span className="field-hint">{notes.length}/500 characters</span>
                      </div>

                      <button
                        type="submit"
                        className="btn btn-primary btn-block btn-lg"
                        disabled={submitting || !bookingAllowed}
                      >
                        {submitting ? 'Sending request…' : 'Request booking'}
                        {!submitting && <Icon name="arrowRight" size={18} />}
                      </button>

                      <p className="form-note">
                        Java checks the date, time, opening hours, duplicate bookings
                        and the final price before saving.
                      </p>
                    </form>
                  )}
                </>
              )}
            </div>

            <div className="booking-help card">
              <Icon name="shield" size={19} />
              <div>
                <strong>Safe by design</strong>
                <p>The browser never sets the price or the student identity.</p>
              </div>
            </div>
          </aside>
        </div>
      </div>
    </section>
  );
}
