import { BOOKING_STATUS_META } from '../utils/constants.js';
import { formatEnum } from '../utils/format.js';

export default function Badge({ tone = 'slate', dot = false, children, className = '' }) {
  return (
    <span className={`badge badge-${tone} ${className}`.trim()}>
      {dot && <span className="badge-dot" aria-hidden="true" />}
      {children}
    </span>
  );
}

export function StatusBadge({ status, meta = BOOKING_STATUS_META }) {
  const item = meta[status] || { label: formatEnum(status), tone: 'slate' };
  return (
    <Badge tone={item.tone} dot>
      {item.label}
    </Badge>
  );
}
