import Icon from './Icon.jsx';

export default function EmptyState({
  icon = 'search',
  title = 'Nothing here yet',
  message,
  action,
  compact = false,
}) {
  return (
    <div className={`empty-state ${compact ? 'empty-state-compact' : ''}`.trim()}>
      <span className="empty-icon">
        <Icon name={icon} size={compact ? 22 : 28} />
      </span>
      <h3>{title}</h3>
      {message && <p>{message}</p>}
      {action}
    </div>
  );
}
