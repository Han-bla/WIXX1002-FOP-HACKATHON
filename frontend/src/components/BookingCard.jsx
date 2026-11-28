import { BOOKING_ACTION_LABELS, BOOKING_STATUS_META } from '../utils/constants.js';
import { formatDateTime, formatPrice } from '../utils/format.js';
import Badge, { StatusBadge } from './Badge.jsx';
import Icon from './Icon.jsx';

function actionTone(status) {
  if (status === 'REJECTED' || status === 'CANCELLED') return 'btn-danger';
  if (status === 'ACCEPTED' || status === 'IN_PROGRESS') return 'btn-primary';
  return 'btn-secondary';
}

export default function BookingCard({ booking, viewerRole, onAction, busyAction }) {
  const actions = Array.isArray(booking.nextStatuses) ? booking.nextStatuses : [];
  const isVendorView = viewerRole === 'VENDOR';
  const isFinal = ['COMPLETED', 'REJECTED', 'CANCELLED'].includes(booking.status);

  return (
    <article className={`card booking-card${isFinal ? ' is-final' : ''}`} data-booking-id={booking.id}>
      <div className="booking-card-head">
        <div>
          <span className="booking-ref">Booking #{booking.id}</span>
          <h3>{booking.serviceTitle}</h3>
        </div>
        <div className="booking-head-right">
          <StatusBadge status={booking.status} meta={BOOKING_STATUS_META} />
          <strong className="booking-price">{formatPrice(booking.totalPrice)}</strong>
        </div>
      </div>

      <div className="booking-details">
        <span>
          <Icon name="calendar" size={16} />
          {formatDateTime(booking.scheduledDate, booking.scheduledTime)}
        </span>
        <span>
          <Icon name={isVendorView ? 'user' : 'building'} size={16} />
          {isVendorView ? booking.studentName : booking.vendorName}
        </span>
        <span>
          <Icon name="briefcase" size={16} />
          {isVendorView ? `Service #${booking.serviceId}` : `Vendor #${booking.vendorId}`}
        </span>
      </div>

      {booking.notes && (
        <p className="booking-notes">
          <Icon name="info" size={15} />
          {booking.notes}
        </p>
      )}

      <div className="booking-card-footer">
        <span className="booking-status-note">
          {isFinal
            ? 'This booking is closed.'
            : actions.length
              ? 'Actions are allowed by the backend for your role.'
              : 'No actions available for you right now.'}
        </span>
        {actions.length > 0 && (
          <div className="booking-actions">
            {actions.map((status) => (
              <button
                key={status}
                type="button"
                className={`btn btn-sm ${actionTone(status)}`}
                disabled={Boolean(busyAction)}
                onClick={() => onAction(booking, status)}
              >
                {busyAction === `${booking.id}:${status}` ? 'Working…' : BOOKING_ACTION_LABELS[status] || status}
              </button>
            ))}
          </div>
        )}
      </div>

      {booking.status === 'READY_FOR_COLLECTION' && (
        <div className="booking-ready-note">
          <Badge tone="teal" dot>
            Ready for collection
          </Badge>
          <span>Please collect your item from the vendor.</span>
        </div>
      )}
    </article>
  );
}
