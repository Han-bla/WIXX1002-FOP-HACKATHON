import { Link } from 'react-router-dom';
import { CATEGORY_BY_VALUE } from '../utils/constants.js';
import { formatEnum, initials, pluralize } from '../utils/format.js';
import Badge from './Badge.jsx';
import Icon from './Icon.jsx';

export default function VendorCard({ vendor }) {
  return (
    <article className="card vendor-card">
      <div className="vendor-card-head">
        <span className="avatar avatar-lg">{initials(vendor.vendorName)}</span>
        <div>
          <h3>{vendor.vendorName}</h3>
          <span className="muted-line">
            <Icon name="mapPin" size={14} />
            {vendor.location || 'Campus'}
          </span>
        </div>
      </div>

      <div className="vendor-tags">
        {vendor.categories.slice(0, 3).map((category) => (
          <Badge key={category} tone="blue">
            {CATEGORY_BY_VALUE[category]?.label || formatEnum(category)}
          </Badge>
        ))}
      </div>

      <div className="vendor-card-footer">
        <span>
          {vendor.count} {pluralize(vendor.count, 'service', 'services')}
        </span>
        <Link
          to={`/marketplace?vendorId=${vendor.vendorId}`}
          className="text-link"
        >
          Browse
          <Icon name="arrowRight" size={15} />
        </Link>
      </div>
    </article>
  );
}
