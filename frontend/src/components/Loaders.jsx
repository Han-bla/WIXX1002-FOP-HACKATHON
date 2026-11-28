import Icon from './Icon.jsx';

export default function PageLoader({ label = 'Loading…' }) {
  return (
    <div className="page-loader" role="status" aria-live="polite">
      <span className="spinner" aria-hidden="true" />
      <span>{label}</span>
    </div>
  );
}

export function InlineLoader({ label = 'Loading…' }) {
  return (
    <span className="inline-loader" role="status">
      <span className="spinner spinner-sm" aria-hidden="true" />
      {label}
    </span>
  );
}

export function CardSkeleton({ count = 3 }) {
  const items = Array.from({ length: count }, (_, index) => index);
  return (
    <div className="card-grid" aria-hidden="true">
      {items.map((item) => (
        <div className="card skeleton-card" key={item}>
          <div className="skeleton skeleton-line skeleton-short" />
          <div className="skeleton skeleton-line skeleton-title" />
          <div className="skeleton skeleton-line" />
          <div className="skeleton skeleton-line skeleton-medium" />
          <div className="skeleton skeleton-footer" />
        </div>
      ))}
    </div>
  );
}

export function FullPageLoader({ label = 'Checking your session…' }) {
  return (
    <div className="full-page-loader">
      <div className="loader-card">
        <Icon name="compass" size={30} />
        <PageLoader label={label} />
      </div>
    </div>
  );
}
