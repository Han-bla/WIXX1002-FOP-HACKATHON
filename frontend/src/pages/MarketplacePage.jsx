import { useEffect, useMemo, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { listServices } from '../api/services.js';
import EmptyState from '../components/EmptyState.jsx';
import ErrorBanner from '../components/ErrorBanner.jsx';
import Icon from '../components/Icon.jsx';
import { CardSkeleton } from '../components/Loaders.jsx';
import PageHeader from '../components/PageHeader.jsx';
import ServiceCard from '../components/ServiceCard.jsx';
import { CATEGORIES } from '../utils/constants.js';
import { pluralize } from '../utils/format.js';

const SORT_OPTIONS = [
  { value: 'recommended', label: 'Recommended' },
  { value: 'price-asc', label: 'Price: low to high' },
  { value: 'price-desc', label: 'Price: high to low' },
  { value: 'duration', label: 'Shortest service' },
  { value: 'title', label: 'Name A–Z' },
];

export default function MarketplacePage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const searchKey = searchParams.toString();

  const keywordParam = searchParams.get('keyword') || '';
  const categoryParam = searchParams.get('category') || '';
  const locationParam = searchParams.get('location') || '';
  const minPriceParam = searchParams.get('minPrice') || '';
  const maxPriceParam = searchParams.get('maxPrice') || '';
  const vendorIdParam = searchParams.get('vendorId') || '';
  const includeUnavailable = searchParams.get('availableOnly') === 'false';

  const [keyword, setKeyword] = useState(keywordParam);
  const [location, setLocation] = useState(locationParam);
  const [minPrice, setMinPrice] = useState(minPriceParam);
  const [maxPrice, setMaxPrice] = useState(maxPriceParam);
  const [sort, setSort] = useState('recommended');
  const [filtersOpen, setFiltersOpen] = useState(false);

  const [services, setServices] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    setKeyword(keywordParam);
    setLocation(locationParam);
    setMinPrice(minPriceParam);
    setMaxPrice(maxPriceParam);
  }, [keywordParam, locationParam, minPriceParam, maxPriceParam]);

  useEffect(() => {
    let ignore = false;
    setLoading(true);
    setError(null);

    listServices({
      keyword: keywordParam || undefined,
      category: categoryParam || undefined,
      location: locationParam || undefined,
      minPrice: minPriceParam || undefined,
      maxPrice: maxPriceParam || undefined,
      availableOnly: includeUnavailable ? false : undefined,
      vendorId: vendorIdParam || undefined,
    })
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
    // searchKey captures every URL filter.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [searchKey, reloadKey]);

  function setParam(key, value) {
    const next = new URLSearchParams(searchParams);
    if (value === undefined || value === null || String(value).trim() === '') {
      next.delete(key);
    } else {
      next.set(key, String(value));
    }
    setSearchParams(next, { replace: true });
  }

  function handleSearch(event) {
    event.preventDefault();
    setParam('keyword', keyword.trim());
  }

  function applyAdvancedFilters(event) {
    event.preventDefault();
    const next = new URLSearchParams(searchParams);
    const values = { location, minPrice, maxPrice };
    Object.entries(values).forEach(([key, value]) => {
      if (String(value).trim() === '') next.delete(key);
      else next.set(key, String(value).trim());
    });
    setSearchParams(next, { replace: true });
    setFiltersOpen(false);
  }

  function clearFilters() {
    setSearchParams({}, { replace: true });
    setSort('recommended');
  }

  const sortedServices = useMemo(() => {
    const list = [...services];
    if (sort === 'price-asc') list.sort((a, b) => a.price - b.price);
    if (sort === 'price-desc') list.sort((a, b) => b.price - a.price);
    if (sort === 'duration') list.sort((a, b) => a.durationMinutes - b.durationMinutes);
    if (sort === 'title') list.sort((a, b) => a.title.localeCompare(b.title));
    return list;
  }, [services, sort]);

  const vendorName = services.length > 0 ? services[0].vendorName : null;
  const activeFilterCount = [
    categoryParam,
    locationParam,
    minPriceParam,
    maxPriceParam,
    includeUnavailable,
    vendorIdParam,
  ].filter(Boolean).length;

  return (
    <section className="section marketplace-page">
      <div className="container">
        <PageHeader
          eyebrow="Marketplace"
          title="Find a campus service"
          description="Search real listings from approved campus vendors. Availability, prices and booking rules come straight from the Java backend."
          actions={
            <Link to="/student/assistant" className="btn btn-secondary">
              <Icon name="sparkles" size={17} />
              Plan multiple errands
            </Link>
          }
        />

        <form className="market-search" onSubmit={handleSearch} role="search">
          <Icon name="search" size={20} />
          <input
            type="search"
            value={keyword}
            onChange={(event) => setKeyword(event.target.value)}
            placeholder="Search by title or description…"
            aria-label="Search services by keyword"
          />
          <button type="submit" className="btn btn-primary">
            Search
          </button>
        </form>

        <div className="category-chips" role="group" aria-label="Filter by category">
          <button
            type="button"
            className={`chip${!categoryParam ? ' is-active' : ''}`}
            onClick={() => setParam('category', '')}
          >
            All categories
          </button>
          {CATEGORIES.map((category) => (
            <button
              key={category.value}
              type="button"
              className={`chip${categoryParam === category.value ? ' is-active' : ''}`}
              onClick={() =>
                setParam('category', categoryParam === category.value ? '' : category.value)
              }
            >
              <Icon name={category.icon} size={15} />
              {category.label}
            </button>
          ))}
        </div>

        {vendorIdParam && (
          <div className="filter-banner">
            <span>
              <Icon name="building" size={16} />
              Showing services from {vendorName || `vendor #${vendorIdParam}`}
            </span>
            <button type="button" className="text-button" onClick={() => setParam('vendorId', '')}>
              Clear vendor filter
            </button>
          </div>
        )}

        <div className="market-layout">
          <aside className={`filter-panel${filtersOpen ? ' is-open' : ''}`} aria-label="Filters">
            <div className="filter-head">
              <h2>
                <Icon name="filter" size={18} />
                Filters
              </h2>
              <button type="button" className="text-button" onClick={clearFilters}>
                Reset
              </button>
            </div>

            <form className="filter-form" onSubmit={applyAdvancedFilters}>
              <div className="field">
                <label htmlFor="filter-location">Location</label>
                <input
                  id="filter-location"
                  className="input"
                  value={location}
                  onChange={(event) => setLocation(event.target.value)}
                  placeholder="e.g. Block A"
                />
              </div>

              <div className="field">
                <label>Price range</label>
                <div className="price-range">
                  <input
                    className="input"
                    type="number"
                    min="0"
                    step="0.01"
                    value={minPrice}
                    onChange={(event) => setMinPrice(event.target.value)}
                    placeholder="Min"
                    aria-label="Minimum price"
                  />
                  <span>to</span>
                  <input
                    className="input"
                    type="number"
                    min="0"
                    step="0.01"
                    value={maxPrice}
                    onChange={(event) => setMaxPrice(event.target.value)}
                    placeholder="Max"
                    aria-label="Maximum price"
                  />
                </div>
              </div>

              <label className="checkbox-row checkbox-row-compact">
                <input
                  type="checkbox"
                  checked={includeUnavailable}
                  onChange={(event) => setParam('availableOnly', event.target.checked ? 'false' : '')}
                />
                <span>
                  <strong>Include unavailable</strong>
                  <small>Show listings switched off by the vendor.</small>
                </span>
              </label>

              <button type="submit" className="btn btn-primary btn-block">
                Apply filters
              </button>
            </form>

            <div className="filter-note">
              <Icon name="info" size={15} />
              The backend validates every filter value, including category and price.
            </div>
          </aside>

          <div className="market-results">
            <div className="results-bar">
              <div>
                <strong>
                  {loading
                    ? 'Searching…'
                    : `${services.length} ${pluralize(services.length, 'service', 'services')}`}
                </strong>
                {activeFilterCount > 0 && (
                  <span className="muted-line">
                    {activeFilterCount} {pluralize(activeFilterCount, 'filter', 'filters')} active
                  </span>
                )}
              </div>

              <div className="results-actions">
                <button
                  type="button"
                  className="btn btn-secondary btn-sm filter-toggle"
                  onClick={() => setFiltersOpen((open) => !open)}
                  aria-expanded={filtersOpen}
                >
                  <Icon name="filter" size={16} />
                  Filters
                </button>
                <label className="sort-control">
                  <span>Sort</span>
                  <select
                    className="input select select-sm"
                    value={sort}
                    onChange={(event) => setSort(event.target.value)}
                    aria-label="Sort services"
                  >
                    {SORT_OPTIONS.map((option) => (
                      <option key={option.value} value={option.value}>
                        {option.label}
                      </option>
                    ))}
                  </select>
                </label>
              </div>
            </div>

            {loading && <CardSkeleton count={6} />}

            {!loading && error && (
              <ErrorBanner
                title="Could not load services"
                error={error}
                onRetry={() => setReloadKey((key) => key + 1)}
              />
            )}

            {!loading && !error && sortedServices.length === 0 && (
              <EmptyState
                icon="search"
                title="No services match these filters"
                message="Try a different keyword, category or price range."
                action={
                  <button type="button" className="btn btn-primary" onClick={clearFilters}>
                    Clear all filters
                  </button>
                }
              />
            )}

            {!loading && !error && sortedServices.length > 0 && (
              <div className="card-grid card-grid-3">
                {sortedServices.map((service) => (
                  <ServiceCard key={service.id} service={service} />
                ))}
              </div>
            )}
          </div>
        </div>
      </div>
    </section>
  );
}
