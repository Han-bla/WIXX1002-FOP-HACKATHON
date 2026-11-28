import Icon from './Icon.jsx';

export default function ErrorBanner({
  title = 'Something went wrong',
  message,
  error,
  onRetry,
  retryLabel = 'Try again',
}) {
  const text = message || (error && error.message) || 'Please try again.';
  return (
    <div className="alert alert-error" role="alert">
      <Icon name="alert" size={20} className="alert-icon" />
      <div className="alert-body">
        <strong>{title}</strong>
        <p>{text}</p>
        {onRetry && (
          <button type="button" className="btn btn-secondary btn-sm" onClick={onRetry}>
            <Icon name="refresh" size={16} />
            {retryLabel}
          </button>
        )}
      </div>
    </div>
  );
}
