import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { listStudentBookings } from '../api/bookings.js';
import { listServices } from '../api/services.js';
import { useAuth } from '../context/AuthContext.jsx';
import { ACTIVE_BOOKING_STATUSES, CATEGORIES } from '../utils/constants.js';
import {
  formatDate,
  formatTime,
  groupServicesByVendor,
  pluralize,
  todayISO,
} from '../utils/format.js';
import { StatusBadge } from '../components/Badge.jsx';
import EmptyState from '../components/EmptyState.jsx';
import ErrorBanner from '../components/ErrorBanner.jsx';
import Icon from '../components/Icon.jsx';
import { CardSkeleton } from '../components/Loaders.jsx';
import PageHeader from '../components/PageHeader.jsx';
import ServiceCard from '../components/ServiceCard.jsx';

export default function StudentDashboardPage() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [keyword, setKeyword] = useState('');
  const [bookings, setBookings] = useState([]);
  const [services, setServices] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let ignore = false;
    setLoading(true);
    setError(null);

    Promise.all([
      listStudentBookings(user.id),
      listServices({ availableOnly: true }),
    ])
      .then(([bookingData, serviceData]) => {
        if (ignore) return;
        setBookings(Array.isArray(bookingData?.bookings) ? bookingData.bookings : []);
        setServices(Array.isArray(serviceData?.services) ? serviceData.services : []);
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

  function handleSearch(event) {
    event.preventDefault();
    const query = keyword.trim();
    navigate(query ? `/marketplace?keyword=${encodeURIComponent(query)}` : '/marketplace');
  }

  const upcoming = bookings
    .filter((booking) => ACTIVE_BOOKING_STATUSES.includes(booking.status))
    .sort((a, b) =>
      `${a.scheduledDate}${a.scheduledTime}`.localeCompare(`${b.scheduledDate}${b.scheduledTime}`),
    );
  const completed = bookings.filter((booking) => booking.status === 'COMPLETED');
  const vendorCount = groupServicesByVendor(services).length;
  const firstName = (user.fullName || 'student').split(/\s+/)[0];

  return (
    <section className="section dashboard-page">
      <div className="container">
        <PageHeader
          eyebrow="Student dashboard"
          title={`Welcome back, ${firstName}.`}
          description={`Here is what is happening around campus today, ${formatDate(todayISO())}.`}
          actions={
            <Link to="/student/assistant" className="btn btn-primary">
              <Icon name="sparkles" size={17} />
              Plan my errands
            </Link>
          }
        />

        {error && (
          <ErrorBanner
            title="Some dashboard data could not be loaded"
            error={error}
            onRetry={() => setReloadKey((key) => key + 1)}
          />
        )}

        <div className="dashboard-search card">
          <div>
            <h2>What can we help you find?</h2>
            <p>Search real listings from campus vendors.</p>
          </div>
          <form onSubmit={handleSearch} role="search">
            <Icon name="search" size={19} />
            <input
              type="search"
              value={keyword}
              onChange={(event) => setKeyword(event.target.value)}
              placeholder="Try “printing” or “parcel”"
              aria-label="Search services from your dashboard"
            />
            <button type="submit" className="btn btn-primary btn-sm">
              Search
            </button>
          </form>
        </div>

        <div className="stat-grid stat-grid-4">
          <div className="stat-card">
            <span className="stat-icon stat-icon-blue">
              <Icon name="calendar" size={21} />
            </span>
            <div>
              <small>Active bookings</small>
              <strong>{loading ? '—' : upcoming.length}</strong>
            </div>
          </div>
          <div className="stat-card">
            <span className="stat-icon stat-icon-green">
              <Icon name="checkCircle" size={21} />
            </span>
            <div>
              <small>Completed</small>
              <strong>{loading ? '—' : completed.length}</strong>
            </div>
          </div>
          <div className="stat-card">
            <span className="stat-icon stat-icon-navy">
              <Icon name="bag" size={21} />
            </span>
            <div>
              <small>Live services</small>
              <strong>{loading ? '—' : services.length}</strong>
            </div>
          </div>
          <div className="stat-card">
            <span className="stat-icon stat-icon-amber">
              <Icon name="building" size={21} />
            </span>
            <div>
              <small>Campus vendors</small>
              <strong>{loading ? '—' : vendorCount}</strong>
            </div>
          </div>
        </div>

        <div className="dashboard-grid">
          <div className="panel">
            <div className="panel-head">
              <div>
                <span className="eyebrow">Your schedule</span>
                <h2>Upcoming bookings</h2>
              </div>
              <Link to="/student/bookings" className="text-link">
                View all
                <Icon name="arrowRight" size={15} />
              </Link>
            </div>

            {loading && <CardSkeleton count={2} />}
            {!loading && upcoming.length === 0 && (
              <EmptyState
                icon="calendar"
                title="No active bookings"
                message="Browse the marketplace and request a service to see it here."
                compact
                action={
                  <Link to="/marketplace" className="btn btn-secondary btn-sm">
                    Browse services
                  </Link>
                }
              />
            )}
            {!loading && upcoming.length > 0 && (
              <div className="mini-booking-list">
                {upcoming.slice(0, 4).map((booking) => (
                  <Link
                    key={booking.id}
                    to="/student/bookings"
                    className="mini-booking"
                  >
                    <span className="mini-booking-date">
                      <strong>{formatDate(booking.scheduledDate).split(',')[0]}</strong>
                      <small>{formatTime(booking.scheduledTime)}</small>
                    </span>
                    <span className="mini-booking-main">
                      <strong>{booking.serviceTitle}</strong>
                      <small>{booking.vendorName}</small>
                    </span>
                    <StatusBadge status={booking.status} />
                    <Icon name="chevronRight" size={17} className="mini-booking-arrow" />
                  </Link>
                ))}
              </div>
            )}
          </div>

          <div className="assistant-shortcut">
            <span className="assistant-shortcut-icon">
              <Icon name="sparkles" size={26} />
            </span>
            <span className="eyebrow eyebrow-light">Smart Errand Assistant</span>
            <h2>Several errands? One plan.</h2>
            <p>
              Enter your tasks, priorities and deadline. Java builds a realistic
              sequence with travel time, opening hours and deadline warnings.
            </p>
            <Link to="/student/assistant" className="btn btn-primary">
              Generate a plan
              <Icon name="arrowRight" size={17} />
            </Link>
          </div>
        </div>

        <div className="panel">
          <div className="panel-head">
            <div>
              <span className="eyebrow">Explore</span>
              <h2>Browse by category</h2>
            </div>
          </div>
          <div className="dashboard-category-grid">
            {CATEGORIES.map((category) => (
              <Link
                key={category.value}
                to={`/marketplace?category=${category.value}`}
                className="dashboard-category"
              >
                <span className="category-icon">
                  <Icon name={category.icon} size={19} />
                </span>
                <span>{category.label}</span>
                <Icon name="chevronRight" size={15} />
              </Link>
            ))}
          </div>
        </div>

        <div className="panel">
          <div className="panel-head">
            <div>
              <span className="eyebrow">Recommended</span>
              <h2>Available on campus</h2>
            </div>
            <Link to="/marketplace" className="text-link">
              See all {services.length} {pluralize(services.length, 'service', 'services')}
              <Icon name="arrowRight" size={15} />
            </Link>
          </div>

          {loading && <CardSkeleton count={3} />}
          {!loading && services.length === 0 && (
            <EmptyState
              icon="bag"
              title="No services are listed yet"
              message="Check back soon or ask a vendor to publish a listing."
              compact
            />
          )}
          {!loading && services.length > 0 && (
            <div className="card-grid card-grid-3">
              {services.slice(0, 3).map((service) => (
                <ServiceCard key={service.id} service={service} />
              ))}
            </div>
          )}
        </div>
      </div>
    </section>
  );
}
