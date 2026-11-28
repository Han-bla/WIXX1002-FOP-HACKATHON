import { Link } from 'react-router-dom';
import { CATEGORY_BY_VALUE } from '../utils/constants.js';
import { formatEnum, formatPrice } from '../utils/format.js';
import Badge from './Badge.jsx';
import Icon from './Icon.jsx';

export default function ServiceCard({ service }) {
  const category =
    CATEGORY_BY_VALUE[service.category] || {
      label: formatEnum(service.category),
      icon: 'grid',
    };

  return (
    <article className="card service-card" data-service-id={service.id}>
      <div className="service-card-top">
        <span className="category-icon">
          <Icon name={category.icon} size={21} />
        </span>
        <Badge tone={service.available ? 'green' : 'slate'} dot>
          {service.available ? 'Available' : 'Unavailable'}
        </Badge>
      </div>

      <div className="service-card-body">
        <span className="service-category">{category.label}</span>
        <h3>
          <Link to={`/services/${service.id}`}>{service.title}</Link>
        </h3>
        <p className="service-description">{service.description}</p>

        <div className="service-meta">
          <span>
            <Icon name="building" size={15} />
            {service.vendorName}
          </span>
          <span>
            <Icon name="mapPin" size={15} />
            {service.location}
          </span>
          <span>
            <Icon name="clock" size={15} />
            {service.openingHoursText}
          </span>
          <span>
            <Icon name="route" size={15} />
            {service.durationMinutes} min service
          </span>
        </div>
      </div>

      <div className="service-card-footer">
        <div className="service-price">
          <small>Price</small>
          <strong>{formatPrice(service.price)}</strong>
        </div>
        <Link to={`/services/${service.id}`} className="btn btn-secondary btn-sm">
          View details
          <Icon name="arrowRight" size={16} />
        </Link>
      </div>
    </article>
  );
}
