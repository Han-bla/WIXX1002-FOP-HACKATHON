import { useEffect, useMemo, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import {
  listVendorBookings,
  updateBookingStatus,
} from '../api/bookings.js';
import { deleteService, listServices, updateService } from '../api/services.js';
import { StatusBadge } from '../components/Badge.jsx';
import BookingCard from '../components/BookingCard.jsx';
import ConfirmDialog from '../components/ConfirmDialog.jsx';
import EmptyState from '../components/EmptyState.jsx';
import ErrorBanner from '../components/ErrorBanner.jsx';
import Icon from '../components/Icon.jsx';
import PageHeader from '../components/PageHeader.jsx';
import ServiceFormModal from '../components/ServiceFormModal.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { useToast } from '../context/ToastContext.jsx';
import {
  ACTIVE_BOOKING_STATUSES,
  BOOKING_STATUS_META,
  CATEGORY_BY_VALUE,
} from '../utils/constants.js';
import { formatEnum, formatPrice, pluralize } from '../utils/format.js';

const TABS = [
  { key: 'overview', label: 'Overview', icon: 'chart' },
  { key: 'services', label: 'My services', icon: 'briefcase' },
  { key: 'bookings', label: 'Incoming bookings', icon: 'calendar' },
];

const BOOKING_FILTERS = [
  { key: 'ALL', label: 'All', statuses: null },
  { key: 'PENDING', label: 'Pending', statuses: ['PENDING'] },
  { key: 'ACCEPTED', label: 'Accepted', statuses: ['ACCEPTED'] },
  { key: 'IN_PROGRESS', label: 'In progress', statuses: ['IN_PROGRESS'] },
  { key: 'READY_FOR_COLLECTION', label: 'Ready', statuses: ['READY_FOR_COLLECTION'] },
  { key: 'COMPLETED', label: 'Completed', statuses: ['COMPLETED'] },
  { key: 'CLOSED', label: 'Closed', statuses: ['CANCELLED', 'REJECTED'] },
];

const STATUS_ORDER = [
  'PENDING',
  'ACCEPTED',
  'IN_PROGRESS',
  'READY_FOR_COLLECTION',
  'COMPLETED',
  'REJECTED',
  'CANCELLED',
];

export default function VendorDashboardPage() {
  const { user } = useAuth();
  const { notify } = useToast();
  const [searchParams, setSearchParams] = useSearchParams();
  const activeTab = searchParams.get('tab') || 'overview';

  const [services, setServices] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [reloadKey, setReloadKey] = useState(0);

  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [deleteTarget, setDeleteTarget] = useState(null);
  const [busyServiceId, setBusyServiceId] = useState(null);
  const [bookingFilter, setBookingFilter] = useState('ALL');
  const [cancelTarget, setCancelTarget] = useState(null);
  const [busyAction, setBusyAction] = useState('');

  useEffect(() => {
    let ignore = false;
    setLoading(true);
    setError(null);

    Promise.all([
      listServices({ vendorId: user.id, availableOnly: false }),
      listVendorBookings(user.id),
    ])
      .then(([serviceData, bookingData]) => {
        if (ignore) return;
        setServices(Array.isArray(serviceData?.services) ? serviceData.services : []);
        setBookings(Array.isArray(bookingData?.bookings) ? bookingData.bookings : []);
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

  function refresh() {
    setReloadKey((key) => key + 1);
  }

  function setTab(key) {
    const next = new URLSearchParams(searchParams);
    next.set('tab', key);
    setSearchParams(next, { replace: true });
  }

  function openCreate() {
    setEditing(null);
    setFormOpen(true);
  }

  function openEdit(service) {
    setEditing(service);
    setFormOpen(true);
  }

  async function toggleAvailability(service) {
    setBusyServiceId(service.id);
    try {
      await updateService(service.id, {
        title: service.title,
        description: service.description,
        category: service.category,
        price: service.price,
        location: service.location,
        openTime: service.openTime,
        closeTime: service.closeTime,
        durationMinutes: service.durationMinutes,
        available: !service.available,
      });
      notify(
        service.available
          ? `${service.title} is now unavailable.`
          : `${service.title} is now available.`,
      );
      refresh();
    } catch (toggleError) {
      notify(toggleError.message, 'error');
    } finally {
      setBusyServiceId(null);
    }
  }

  async function confirmDelete() {
    if (!deleteTarget) return;
    setBusyServiceId(deleteTarget.id);
    try {
      await deleteService(deleteTarget.id);
      notify('Service deactivated. Existing bookings are preserved.');
      setDeleteTarget(null);
      refresh();
    } catch (deleteError) {
      notify(deleteError.message, 'error');
    } finally {
      setBusyServiceId(null);
    }
  }

  function handleBookingAction(booking, status) {
    if (status === 'CANCELLED') {
      setCancelTarget(booking);
      return;
    }
    performBookingAction(booking, status);
  }

  async function performBookingAction(booking, status) {
    const actionKey = `${booking.id}:${status}`;
    setBusyAction(actionKey);
    try {
      const updated = await updateBookingStatus(booking.id, status);
      setBookings((current) =>
        current.map((item) => (item.id === updated.id ? updated : item)),
      );
      notify(`Booking #${booking.id} is now ${status.replaceAll('_', ' ').toLowerCase()}.`);
    } catch (actionError) {
      notify(actionError.message, 'error');
    } finally {
      setBusyAction('');
      setCancelTarget(null);
    }
  }

  const stats = useMemo(() => {
    const completed = bookings.filter((booking) => booking.status === 'COMPLETED');
    const revenue = completed.reduce((sum, booking) => sum + Number(booking.totalPrice || 0), 0);
    const counts = {};
    STATUS_ORDER.forEach((status) => {
      counts[status] = bookings.filter((booking) => booking.status === status).length;
    });
    return {
      activeServices: services.filter((service) => service.available).length,
      pending: counts.PENDING,
      active: bookings.filter((booking) => ACTIVE_BOOKING_STATUSES.includes(booking.status)).length,
      completed: completed.length,
      revenue,
      average: completed.length ? revenue / completed.length : 0,
      counts,
      maxCount: Math.max(1, ...Object.values(counts)),
    };
  }, [services, bookings]);

  const activeFilter = BOOKING_FILTERS.find((filter) => filter.key === bookingFilter) || BOOKING_FILTERS[0];
  const filteredBookings = activeFilter.statuses
    ? bookings.filter((booking) => activeFilter.statuses.includes(booking.status))
    : bookings;
  const sortedBookings = [...filteredBookings].sort((a, b) =>
    `${b.scheduledDate}${b.scheduledTime}`.localeCompare(`${a.scheduledDate}${a.scheduledTime}`),
  );

  return (
    <section className="section dashboard-page vendor-page">
      <div className="container">
        <PageHeader
          eyebrow="Vendor dashboard"
          title={`Welcome, ${user.businessName || user.fullName}.`}
          description="Manage your listings, control availability and respond to incoming booking requests."
          actions={
            <>
              <button
                type="button"
                className="btn btn-primary"
                onClick={openCreate}
              >
                <Icon name="plus" size={17} />
                New service
              </button>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={refresh}
                disabled={loading}
              >
                <Icon name="refresh" size={17} />
                Refresh
              </button>
            </>
          }
        />

        <div className="dashboard-tabs" role="tablist" aria-label="Vendor dashboard sections">
          {TABS.map((tab) => (
            <button
              key={tab.key}
              type="button"
              role="tab"
              aria-selected={activeTab === tab.key}
              className={`dashboard-tab${activeTab === tab.key ? ' is-active' : ''}`}
              onClick={() => setTab(tab.key)}
            >
              <Icon name={tab.icon} size={17} />
              {tab.label}
              {tab.key === 'bookings' && stats.pending > 0 && (
                <span className="tab-badge">{stats.pending}</span>
              )}
            </button>
          ))}
        </div>

        {error && (
          <ErrorBanner
            title="Could not load your dashboard"
            error={error}
            onRetry={refresh}
          />
        )}

        {activeTab === 'overview' && (
          <>
            <div className="stat-grid stat-grid-4">
              <div className="stat-card">
                <span className="stat-icon stat-icon-blue">
                  <Icon name="briefcase" size={21} />
                </span>
                <div>
                  <small>Active services</small>
                  <strong>{loading ? '—' : `${stats.activeServices}/${services.length}`}</strong>
                </div>
              </div>
              <div className="stat-card">
                <span className="stat-icon stat-icon-amber">
                  <Icon name="calendar" size={21} />
                </span>
                <div>
                  <small>Pending requests</small>
                  <strong>{loading ? '—' : stats.pending}</strong>
                </div>
              </div>
              <div className="stat-card">
                <span className="stat-icon stat-icon-navy">
                  <Icon name="checkCircle" size={21} />
                </span>
                <div>
                  <small>Completed bookings</small>
                  <strong>{loading ? '—' : stats.completed}</strong>
                </div>
              </div>
              <div className="stat-card">
                <span className="stat-icon stat-icon-green">
                  <Icon name="wallet" size={21} />
                </span>
                <div>
                  <small>Completed revenue</small>
                  <strong>{loading ? '—' : formatPrice(stats.revenue)}</strong>
                </div>
              </div>
            </div>

            <div className="vendor-overview-grid">
              <div className="panel revenue-panel">
                <span className="eyebrow">Simple revenue statistics</span>
                <h2>{formatPrice(stats.revenue)}</h2>
                <p>From {stats.completed} completed {pluralize(stats.completed, 'booking', 'bookings')}</p>
                <div className="revenue-details">
                  <div>
                    <small>Average completed value</small>
                    <strong>{formatPrice(stats.average)}</strong>
                  </div>
                  <div>
                    <small>Active bookings</small>
                    <strong>{stats.active}</strong>
                  </div>
                </div>
                <p className="form-note">
                  Revenue is display-only: it sums the server-set totals of
                  completed bookings. No price is calculated in the browser.
                </p>
              </div>

              <div className="panel">
                <div className="panel-head">
                  <div>
                    <span className="eyebrow">At a glance</span>
                    <h2>Bookings by status</h2>
                  </div>
                </div>
                <div className="status-chart">
                  {STATUS_ORDER.map((status) => (
                    <div className="status-chart-row" key={status}>
                      <span className="status-chart-label">{BOOKING_STATUS_META[status].label}</span>
                      <div className="status-chart-track">
                        <span
                          className={`status-chart-fill status-fill-${status.toLowerCase()}`}
                          style={{ width: `${(stats.counts[status] / stats.maxCount) * 100}%` }}
                        />
                      </div>
                      <strong>{stats.counts[status]}</strong>
                    </div>
                  ))}
                </div>
              </div>
            </div>

            <div className="panel">
              <div className="panel-head">
                <div>
                  <span className="eyebrow">Needs attention</span>
                  <h2>Recent bookings</h2>
                </div>
                <button type="button" className="text-link" onClick={() => setTab('bookings')}>
                  Manage all
                  <Icon name="arrowRight" size={15} />
                </button>
              </div>
              {bookings.length === 0 ? (
                <EmptyState
                  icon="calendar"
                  title="No bookings yet"
                  message="Once students request your services, they will appear here."
                  compact
                />
              ) : (
                <div className="mini-booking-list">
                  {bookings.slice(0, 5).map((booking) => (
                    <div className="mini-booking" key={booking.id}>
                      <span className="mini-booking-date">
                        <strong>#{booking.id}</strong>
                        <small>{booking.scheduledDate}</small>
                      </span>
                      <span className="mini-booking-main">
                        <strong>{booking.serviceTitle}</strong>
                        <small>{booking.studentName}</small>
                      </span>
                      <StatusBadge status={booking.status} />
                      <strong className="mini-booking-price">{formatPrice(booking.totalPrice)}</strong>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </>
        )}

        {activeTab === 'services' && (
          <div className="panel">
            <div className="panel-head">
              <div>
                <span className="eyebrow">Your catalogue</span>
                <h2>Service listings</h2>
                <p>{services.length} listings · {stats.activeServices} currently available</p>
              </div>
              <button type="button" className="btn btn-primary btn-sm" onClick={openCreate}>
                <Icon name="plus" size={16} />
                Create service
              </button>
            </div>

            {services.length === 0 ? (
              <EmptyState
                icon="briefcase"
                title="You have not listed a service yet"
                message="Create your first listing so students can find and book you."
                action={
                  <button type="button" className="btn btn-primary" onClick={openCreate}>
                    Create a service
                  </button>
                }
              />
            ) : (
              <div className="table-scroll">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Service</th>
                      <th>Category</th>
                      <th>Price</th>
                      <th>Location &amp; hours</th>
                      <th>Availability</th>
                      <th>Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {services.map((service) => (
                      <tr key={service.id} data-service-id={service.id}>
                        <td>
                          <strong>{service.title}</strong>
                          <small>{service.description}</small>
                          <small>{service.durationMinutes} min service</small>
                        </td>
                        <td>
                          <span className="table-chip">
                            {CATEGORY_BY_VALUE[service.category]?.label || formatEnum(service.category)}
                          </span>
                        </td>
                        <td className="table-price">{formatPrice(service.price)}</td>
                        <td>
                          <span className="table-line">
                            <Icon name="mapPin" size={14} />
                            {service.location}
                          </span>
                          <span className="table-line">
                            <Icon name="clock" size={14} />
                            {service.openingHoursText}
                          </span>
                        </td>
                        <td>
                          <button
                            type="button"
                            className={`availability-toggle${service.available ? ' is-on' : ''}`}
                            onClick={() => toggleAvailability(service)}
                            disabled={busyServiceId === service.id}
                            aria-pressed={service.available}
                          >
                            <span className="toggle-dot" />
                            {busyServiceId === service.id
                              ? 'Saving…'
                              : service.available
                                ? 'Available'
                                : 'Unavailable'}
                          </button>
                        </td>
                        <td>
                          <div className="table-actions">
                            <button
                              type="button"
                              className="icon-button"
                              onClick={() => openEdit(service)}
                              aria-label={`Edit ${service.title}`}
                              title="Edit"
                            >
                              <Icon name="edit" size={17} />
                            </button>
                            <button
                              type="button"
                              className="icon-button icon-button-danger"
                              onClick={() => setDeleteTarget(service)}
                              aria-label={`Deactivate ${service.title}`}
                              title="Deactivate"
                            >
                              <Icon name="trash" size={17} />
                            </button>
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        )}

        {activeTab === 'bookings' && (
          <div className="panel">
            <div className="panel-head">
              <div>
                <span className="eyebrow">Requests</span>
                <h2>Incoming bookings</h2>
                <p>Accept, start, mark ready and complete from one place.</p>
              </div>
            </div>

            <div className="tabs tabs-compact" role="tablist" aria-label="Booking filters">
              {BOOKING_FILTERS.map((filter) => {
                const count = filter.statuses
                  ? bookings.filter((booking) => filter.statuses.includes(booking.status)).length
                  : bookings.length;
                return (
                  <button
                    key={filter.key}
                    type="button"
                    role="tab"
                    aria-selected={bookingFilter === filter.key}
                    className={`tab${bookingFilter === filter.key ? ' is-active' : ''}`}
                    onClick={() => setBookingFilter(filter.key)}
                  >
                    {filter.label}
                    <span className="tab-count">{count}</span>
                  </button>
                );
              })}
            </div>

            {sortedBookings.length === 0 ? (
              <EmptyState
                icon="calendar"
                title={`No ${activeFilter.label.toLowerCase()} bookings`}
                message="New requests from students will show up here."
              />
            ) : (
              <div className="booking-list">
                {sortedBookings.map((booking) => (
                  <BookingCard
                    key={booking.id}
                    booking={booking}
                    viewerRole="VENDOR"
                    onAction={handleBookingAction}
                    busyAction={busyAction}
                  />
                ))}
              </div>
            )}
          </div>
        )}
      </div>

      <ServiceFormModal
        open={formOpen}
        initial={editing}
        onClose={() => {
          setFormOpen(false);
          setEditing(null);
        }}
        onSaved={refresh}
      />

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Deactivate this service?"
        message={`${deleteTarget?.title || ''} will be hidden from the marketplace. Existing bookings stay readable.`}
        confirmLabel="Deactivate"
        busy={busyServiceId === deleteTarget?.id}
        onClose={() => setDeleteTarget(null)}
        onConfirm={confirmDelete}
      />

      <ConfirmDialog
        open={Boolean(cancelTarget)}
        title="Cancel this booking?"
        message={`Booking #${cancelTarget?.id} for ${cancelTarget?.serviceTitle || ''} will be cancelled.`}
        confirmLabel="Yes, cancel booking"
        busy={Boolean(busyAction)}
        onClose={() => setCancelTarget(null)}
        onConfirm={() => performBookingAction(cancelTarget, 'CANCELLED')}
      />
    </section>
  );
}
