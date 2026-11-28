import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { listServices } from '../api/services.js';
import { useAuth } from '../context/AuthContext.jsx';
import { CATEGORIES } from '../utils/constants.js';
import { groupServicesByVendor, pluralize } from '../utils/format.js';
import { homeForRole } from '../utils/navigation.js';
import Badge from '../components/Badge.jsx';
import EmptyState from '../components/EmptyState.jsx';
import ErrorBanner from '../components/ErrorBanner.jsx';
import Icon from '../components/Icon.jsx';
import { CardSkeleton } from '../components/Loaders.jsx';
import ServiceCard from '../components/ServiceCard.jsx';
import VendorCard from '../components/VendorCard.jsx';

const PREVIEW_STOPS = [
  { label: 'Print assignment', place: 'Library', duration: '10 min', time: '13:10' },
  { label: 'Collect parcel', place: 'Block C', duration: '15 min', time: '13:33' },
  { label: 'Buy notebook', place: 'Student Center', duration: '10 min', time: '13:48' },
];

export default function LandingPage() {
  const { user, isStudent } = useAuth();
  const navigate = useNavigate();
  const [keyword, setKeyword] = useState('');
  const [services, setServices] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let ignore = false;
    setLoading(true);
    setError(null);

    listServices({ availableOnly: true })
      .then((data) => {
        if (ignore) return;
        setServices(Array.isArray(data?.services) ? data.services : []);
      })
      .catch((loadError) => {
        if (ignore) return;
        setError(loadError);
        setServices([]);
      })
      .finally(() => {
        if (!ignore) setLoading(false);
      });

    return () => {
      ignore = true;
    };
  }, [reloadKey]);

  function handleSearch(event) {
    event.preventDefault();
    const query = keyword.trim();
    navigate(query ? `/marketplace?keyword=${encodeURIComponent(query)}` : '/marketplace');
  }

  const vendors = groupServicesByVendor(services);
  const featuredVendors = vendors.slice(0, 4);
  const featuredServices = services.slice(0, 3);
  const categoryCounts = {};
  services.forEach((service) => {
    categoryCounts[service.category] = (categoryCounts[service.category] || 0) + 1;
  });

  return (
    <>
      <section className="hero">
        <div className="container hero-grid">
          <div className="hero-copy">
            <span className="eyebrow eyebrow-light">
              <span className="pulse-dot" aria-hidden="true" />
              Your campus, one plan
            </span>
            <h1>
              Every errand.
              <br />
              <span>One smart route.</span>
            </h1>
            <p className="hero-lead">
              Book trusted campus services, track every request, and let the Smart
              Errand Assistant arrange your stops around travel time, opening hours
              and your deadline.
            </p>

            <form className="hero-search" onSubmit={handleSearch} role="search">
              <Icon name="search" size={20} />
              <input
                type="search"
                value={keyword}
                onChange={(event) => setKeyword(event.target.value)}
                placeholder="Search printing, laundry, parcels…"
                aria-label="Search campus services"
              />
              <button type="submit" className="btn btn-primary">
                Search
              </button>
            </form>

            <div className="hero-actions">
              <Link
                to={user ? homeForRole(user) : '/register'}
                className="btn btn-primary btn-lg"
              >
                {user ? 'Open my dashboard' : 'Create a free account'}
                <Icon name="arrowRight" size={18} />
              </Link>
              <Link to="/marketplace" className="btn btn-ghost-light btn-lg">
                Browse services
              </Link>
            </div>

            <dl className="hero-stats">
              <div>
                <dt>Live services</dt>
                <dd>{loading ? '—' : services.length}</dd>
              </div>
              <div>
                <dt>Campus vendors</dt>
                <dd>{loading ? '—' : vendors.length}</dd>
              </div>
              <div>
                <dt>Categories</dt>
                <dd>{loading ? '—' : Object.keys(categoryCounts).length}</dd>
              </div>
            </dl>
          </div>

          <div className="hero-visual">
            <div className="assistant-preview">
              <div className="preview-head">
                <span className="preview-icon">
                  <Icon name="sparkles" size={20} />
                </span>
                <div>
                  <span className="preview-label">Example plan</span>
                  <h3>Smart Errand Assistant</h3>
                </div>
                <Badge tone="green" dot>
                  Feasible
                </Badge>
              </div>

              <div className="preview-route">
                {PREVIEW_STOPS.map((stop, index) => (
                  <div className="preview-stop" key={stop.label}>
                    <span className="preview-step">{index + 1}</span>
                    <div className="preview-stop-copy">
                      <strong>{stop.label}</strong>
                      <small>
                        {stop.place} · {stop.duration}
                      </small>
                    </div>
                    <span className="preview-time">{stop.time}</span>
                  </div>
                ))}
              </div>

              <div className="preview-footer">
                <span>
                  <Icon name="route" size={16} />
                  48 min total
                </span>
                <span>
                  <Icon name="clock" size={16} />
                  12 min buffer
                </span>
              </div>
            </div>

            <div className="hero-float hero-float-top">
              <Icon name="shield" size={18} />
              <span>
                <strong>Java-validated</strong>
                prices &amp; schedules
              </span>
            </div>
            <div className="hero-float hero-float-bottom">
              <Icon name="mapPin" size={18} />
              <span>
                <strong>9 campus stops</strong>
                travel-time aware
              </span>
            </div>
          </div>
        </div>
      </section>

      <section className="section" id="categories">
        <div className="container">
          <div className="section-head">
            <div>
              <span className="eyebrow">Browse the marketplace</span>
              <h2>What do you need today?</h2>
              <p>Six categories, one simple place to find help on campus.</p>
            </div>
            <Link to="/marketplace" className="text-link">
              View all services
              <Icon name="arrowRight" size={16} />
            </Link>
          </div>

          <div className="category-grid">
            {CATEGORIES.map((category) => (
              <Link
                key={category.value}
                to={`/marketplace?category=${category.value}`}
                className="category-card"
              >
                <span className="category-card-icon">
                  <Icon name={category.icon} size={24} />
                </span>
                <div>
                  <h3>{category.label}</h3>
                  <p>{category.blurb}</p>
                </div>
                <span className="category-count">
                  {categoryCounts[category.value] || 0}{' '}
                  {pluralize(categoryCounts[category.value] || 0, 'service', 'services')}
                  <Icon name="chevronRight" size={15} />
                </span>
              </Link>
            ))}
          </div>
        </div>
      </section>

      <section className="section section-tinted">
        <div className="container">
          <div className="section-head">
            <div>
              <span className="eyebrow">Featured vendors</span>
              <h2>Trusted people on campus</h2>
              <p>Every vendor below is live in the marketplace right now.</p>
            </div>
            <Link to="/marketplace" className="text-link">
              Browse all
              <Icon name="arrowRight" size={16} />
            </Link>
          </div>

          {loading && <CardSkeleton count={3} />}
          {!loading && error && (
            <ErrorBanner
              title="Could not load the marketplace"
              error={error}
              onRetry={() => setReloadKey((key) => key + 1)}
            />
          )}
          {!loading && !error && featuredVendors.length === 0 && (
            <EmptyState
              icon="building"
              title="No vendors have listed a service yet"
              message="Create a vendor account and publish the first campus service."
              action={
                <Link to="/register/vendor" className="btn btn-primary">
                  Become a vendor
                </Link>
              }
            />
          )}
          {!loading && !error && featuredVendors.length > 0 && (
            <div className="card-grid card-grid-4">
              {featuredVendors.map((vendor) => (
                <VendorCard key={vendor.vendorId} vendor={vendor} />
              ))}
            </div>
          )}
        </div>
      </section>

      <section className="section">
        <div className="container">
          <div className="section-head">
            <div>
              <span className="eyebrow">Popular right now</span>
              <h2>Services students can book</h2>
            </div>
            <Link to="/marketplace" className="text-link">
              See the full marketplace
              <Icon name="arrowRight" size={16} />
            </Link>
          </div>

          {loading && <CardSkeleton count={3} />}
          {!loading && !error && featuredServices.length === 0 && (
            <EmptyState
              icon="bag"
              title="The marketplace is waiting for its first service"
              message="Vendors can add printing, laundry, parcel and delivery listings in a few clicks."
              action={
                <Link to="/register/vendor" className="btn btn-primary">
                  List a service
                </Link>
              }
            />
          )}
          {!loading && featuredServices.length > 0 && (
            <div className="card-grid card-grid-3">
              {featuredServices.map((service) => (
                <ServiceCard key={service.id} service={service} />
              ))}
            </div>
          )}
        </div>
      </section>

      <section className="section section-assistant">
        <div className="container assistant-band">
          <div className="assistant-band-copy">
            <span className="eyebrow eyebrow-light">Smart Errand Assistant</span>
            <h2>Tell it your errands. Get a realistic plan.</h2>
            <p>
              Add each task, choose a priority and set your deadline. The Java
              scheduler matches providers, checks opening hours, calculates walking
              time and tells you whether the plan actually fits.
            </p>
            <ul className="feature-list">
              <li>
                <Icon name="route" size={17} />
                Recommended visiting order
              </li>
              <li>
                <Icon name="clock" size={17} />
                Arrival, wait and completion times
              </li>
              <li>
                <Icon name="alert" size={17} />
                Deadline warnings and suggestions
              </li>
            </ul>
            <div className="assistant-band-actions">
              <Link
                to={isStudent ? '/student/assistant' : '/login?next=%2Fstudent%2Fassistant'}
                className="btn btn-primary btn-lg"
              >
                {isStudent ? 'Plan my errands' : 'Sign in to plan'}
                <Icon name="sparkles" size={18} />
              </Link>
              <span className="assistant-note">
                Transparent rule-based scheduling. Never claimed to be globally optimal.
              </span>
            </div>
          </div>

          <div className="assistant-band-visual">
            <div className="mini-timeline">
              <div className="mini-timeline-row">
                <span className="mini-dot mini-dot-blue" />
                <div>
                  <strong>Validate errands</strong>
                  <small>Java checks every field</small>
                </div>
              </div>
              <div className="mini-timeline-row">
                <span className="mini-dot mini-dot-blue" />
                <div>
                  <strong>Match providers</strong>
                  <small>Availability and opening hours</small>
                </div>
              </div>
              <div className="mini-timeline-row">
                <span className="mini-dot mini-dot-blue" />
                <div>
                  <strong>Build the route</strong>
                  <small>Travel, task time and priority</small>
                </div>
              </div>
              <div className="mini-timeline-row">
                <span className="mini-dot mini-dot-green" />
                <div>
                  <strong>Check the deadline</strong>
                  <small>Feasibility, warnings, suggestions</small>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <div className="steps-grid">
            <div className="step-card">
              <span className="step-number">01</span>
              <h3>Find a service</h3>
              <p>Search by keyword, category, location or price.</p>
            </div>
            <div className="step-card">
              <span className="step-number">02</span>
              <h3>Book a time</h3>
              <p>Pick a slot. Java checks opening hours and availability.</p>
            </div>
            <div className="step-card">
              <span className="step-number">03</span>
              <h3>Plan the rest</h3>
              <p>Group your errands into one route with a realistic deadline.</p>
            </div>
          </div>
        </div>
      </section>

      <section className="section">
        <div className="container cta-band">
          <div>
            <span className="eyebrow eyebrow-light">Ready when you are</span>
            <h2>Make campus errands feel effortless.</h2>
            <p>Join as a student to book, or as a vendor to reach more students.</p>
          </div>
          <div className="cta-actions">
            <Link to="/register/student" className="btn btn-primary btn-lg">
              Student sign up
            </Link>
            <Link to="/register/vendor" className="btn btn-ghost-light btn-lg">
              Vendor sign up
            </Link>
          </div>
        </div>
      </section>
    </>
  );
}
