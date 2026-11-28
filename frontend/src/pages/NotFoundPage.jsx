import { Link } from 'react-router-dom';
import Icon from '../components/Icon.jsx';

export default function NotFoundPage() {
  return (
    <section className="section not-found">
      <div className="container">
        <div className="not-found-card card">
          <span className="not-found-code">404</span>
          <span className="not-found-icon">
            <Icon name="compass" size={32} />
          </span>
          <h1>This route is off the map</h1>
          <p>
            The page you were looking for does not exist. Head back to the hub or
            browse the marketplace instead.
          </p>
          <div className="not-found-actions">
            <Link to="/" className="btn btn-primary">
              <Icon name="home" size={17} />
              Back to home
            </Link>
            <Link to="/marketplace" className="btn btn-secondary">
              Browse services
            </Link>
          </div>
        </div>
      </div>
    </section>
  );
}
