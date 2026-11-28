import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { listStudentBookings, updateBookingStatus } from '../api/bookings.js';
import { StatusBadge } from '../components/Badge.jsx';
import BookingCard from '../components/BookingCard.jsx';
import ConfirmDialog from '../components/ConfirmDialog.jsx';
import EmptyState from '../components/EmptyState.jsx';
import ErrorBanner from '../components/ErrorBanner.jsx';
import Icon from '../components/Icon.jsx';
import PageHeader from '../components/PageHeader.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { useToast } from '../context/ToastContext.jsx';
import { ACTIVE_BOOKING_STATUSES, BOOKING_STATUS_META } from '../utils/constants.js';
import { pluralize } from '../utils/format.js';

const TABS = [
  { key: 'ALL', label: 'All', statuses: null },
  { key: 'PENDING', label: 'Pending', statuses: ['PENDING'] },
  { key: 'ACCEPTED', label: 'Accepted', statuses: ['ACCEPTED'] },
  { key: 'IN_PROGRESS', label: 'In progress', statuses: ['IN_PROGRESS'] },
  { key: 'READY_FOR_COLLECTION', label: 'Ready', statuses: ['READY_FOR_COLLECTION'] },
  { key: 'COMPLETED', label: 'Completed', statuses: ['COMPLETED'] },
  { key: 'CLOSED', label: 'Cancelled / rejected', statuses: ['CANCELLED', 'REJECTED'] },
];

function countForTab(bookings, tab) {
  if (!tab.statuses) return bookings.length;
  return bookings.filter((booking) => tab.statuses.includes(booking.status)).length;
}

function sortBookings(bookings) {
  return [...bookings].sort((a, b) => {
    const keyA = `${a.scheduledDate}${a.scheduledTime}`;
    const keyB = `${b.scheduledDate}${b.scheduledTime}`;
    const activeA = ACTIVE_BOOKING_STATUSES.includes(a.status);
    const activeB = ACTIVE_BOOKING_STATUSES.includes(b.status);
    if (activeA && activeB) return keyA.localeCompare(keyB);
    if (activeA) return -1;
    if (activeB) return 1;
    return keyB.localeCompare(keyA);
  });
}

export default function StudentBookingsPage() {
  const { user } = useAuth();
  const { notify } = useToast();
  const [bookings, setBookings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [activeTab, setActiveTab] = useState('ALL');
  const [reloadKey, setReloadKey] = useState(0);
  const [cancelTarget, setCancelTarget] = useState(null);
  const [busyAction, setBusyAction] = useState('');

  useEffect(() => {
    let ignore = false;
    setLoading(true);
    setError(null);

    listStudentBookings(user.id)
      .then((data) => {
        if (ignore) return;
        setBookings(Array.isArray(data?.bookings) ? data.bookings : []);
      })
      .catch((loadError) => {
        if (ignore) return;
        setError(loadError);
      })
      .finally(() => {
        if (!ignore) setLoading(false);
      });

    return () => {
      ignore = true;
    };
  }, [user.id, reloadKey]);

  function handleAction(booking, status) {
    if (status === 'CANCELLED') {
      setCancelTarget(booking);
      return;
    }
    performAction(booking, status);
  }

  async function performAction(booking, status) {
    const actionKey = `${booking.id}:${status}`;
    setBusyAction(actionKey);
    try {
      const updated = await updateBookingStatus(booking.id, status);
      setBookings((current) =>
        current.map((item) => (item.id === updated.id ? updated : item)),
      );
      notify(`Booking #${booking.id} updated to ${status.replaceAll('_', ' ').toLowerCase()}.`);
    } catch (actionError) {
      notify(actionError.message, 'error');
    } finally {
      setBusyAction('');
      setCancelTarget(null);
    }
  }

  const activeTabDef = TABS.find((tab) => tab.key === activeTab) || TABS[0];
  const visible = sortBookings(
    activeTabDef.statuses
      ? bookings.filter((booking) => activeTabDef.statuses.includes(booking.status))
      : bookings,
  );

  const pending = bookings.filter((booking) => booking.status === 'PENDING').length;
  const active = bookings.filter((booking) =>
    ACTIVE_BOOKING_STATUSES.includes(booking.status),
  ).length;
  const completed = bookings.filter((booking) => booking.status === 'COMPLETED').length;
  const closed = bookings.filter((booking) =>
    ['CANCELLED', 'REJECTED'].includes(booking.status),
  ).length;

  return (
    <section className="section bookings-page">
      <div className="container">
        <PageHeader
          eyebrow="My bookings"
          title="Every request, in one place"
          description="Track your bookings from pending to completed. Status changes are decided by the backend for your role."
          actions={
            <>
              <Link to="/marketplace" className="btn btn-secondary">
                <Icon name="plus" size={17} />
                New booking
              </Link>
              <button
                type="button"
                className="btn btn-primary"
                onClick={() => setReloadKey((key) => key + 1)}
                disabled={loading}
              >
                <Icon name="refresh" size={17} />
                Refresh
              </button>
            </>
          }
        />

        <div className="booking-stat-strip">
          <div>
            <strong>{loading ? '—' : bookings.length}</strong>
            <span>Total</span>
          </div>
          <div>
            <strong>{loading ? '—' : pending}</strong>
            <span>Awaiting vendor</span>
          </div>
          <div>
            <strong>{loading ? '—' : active}</strong>
            <span>Active</span>
          </div>
          <div>
            <strong>{loading ? '—' : completed}</strong>
            <span>Completed</span>
          </div>
          <div>
            <strong>{loading ? '—' : closed}</strong>
            <span>Closed</span>
          </div>
        </div>

        {error && (
          <ErrorBanner
            title="Could not load your bookings"
            error={error}
            onRetry={() => setReloadKey((key) => key + 1)}
          />
        )}

        <div className="tabs" role="tablist" aria-label="Booking status filters">
          {TABS.map((tab) => (
            <button
              key={tab.key}
              type="button"
              role="tab"
              aria-selected={activeTab === tab.key}
              className={`tab${activeTab === tab.key ? ' is-active' : ''}`}
              onClick={() => setActiveTab(tab.key)}
            >
              {tab.label}
              <span className="tab-count">{countForTab(bookings, tab)}</span>
            </button>
          ))}
        </div>

        {loading && (
          <div className="booking-list">
            {[1, 2].map((item) => (
              <div className="card skeleton-card" key={item} aria-hidden="true">
                <div className="skeleton skeleton-line skeleton-short" />
                <div className="skeleton skeleton-line skeleton-title" />
                <div className="skeleton skeleton-line skeleton-medium" />
              </div>
            ))}
          </div>
        )}

        {!loading && visible.length === 0 && (
          <EmptyState
            icon="calendar"
            title={`No ${activeTabDef.label.toLowerCase()} bookings`}
            message="Try another status tab, or find a service in the marketplace."
            action={
              <Link to="/marketplace" className="btn btn-primary">
                Browse services
              </Link>
            }
          />
        )}

        {!loading && visible.length > 0 && (
          <>
            <p className="results-caption">
              Showing {visible.length} {pluralize(visible.length, 'booking', 'bookings')}
            </p>
            <div className="booking-list">
              {visible.map((booking) => (
                <BookingCard
                  key={booking.id}
                  booking={booking}
                  viewerRole="STUDENT"
                  onAction={handleAction}
                  busyAction={busyAction}
                />
              ))}
            </div>
          </>
        )}

        <div className="booking-legend card">
          <h2>Status guide</h2>
          <div className="legend-list">
            {Object.entries(BOOKING_STATUS_META).map(([status, meta]) => (
              <span key={status}>
                <StatusBadge status={status} />
                <small>{legendText(status)}</small>
              </span>
            ))}
          </div>
        </div>
      </div>

      <ConfirmDialog
        open={Boolean(cancelTarget)}
        title="Cancel this booking?"
        message={`Booking #${cancelTarget?.id} for ${cancelTarget?.serviceTitle || ''} will be cancelled. This cannot be undone.`}
        confirmLabel="Yes, cancel booking"
        busy={Boolean(busyAction)}
        onClose={() => setCancelTarget(null)}
        onConfirm={() => performAction(cancelTarget, 'CANCELLED')}
      />
    </section>
  );
}

function legendText(status) {
  switch (status) {
    case 'PENDING':
      return 'Sent, waiting for the vendor';
    case 'ACCEPTED':
      return 'Vendor accepted the request';
    case 'IN_PROGRESS':
      return 'Vendor is working on it';
    case 'READY_FOR_COLLECTION':
      return 'Ready for you to collect';
    case 'COMPLETED':
      return 'Finished and closed';
    case 'REJECTED':
      return 'Vendor declined the request';
    case 'CANCELLED':
      return 'Cancelled by you or the vendor';
    default:
      return '';
  }
}
