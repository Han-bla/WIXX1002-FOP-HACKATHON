import { Link, Navigate } from 'react-router-dom';
import Icon from '../components/Icon.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { homeForRole } from '../utils/navigation.js';

export default function RegisterChoicePage() {
  const { user, initialising } = useAuth();

  if (!initialising && user) {
    return <Navigate to={homeForRole(user)} replace />;
  }

  return (
    <section className="section register-choice">
      <div className="container">
        <div className="register-choice-head">
          <span className="eyebrow">Join Campus Errand Hub</span>
          <h1>How will you use the hub?</h1>
          <p>
            Choose the account that fits you. Both accounts are free, and you can
            sign in immediately after registering.
          </p>
        </div>

        <div className="choice-grid">
          <article className="choice-card card">
            <span className="choice-icon">
              <Icon name="book" size={26} />
            </span>
            <h2>I'm a student</h2>
            <p>
              Browse campus services, book a time, track requests and plan multiple
              errands in one schedule.
            </p>
            <ul className="choice-list">
              <li>
                <Icon name="check" size={15} />
                Book printing, laundry, parcels and more
              </li>
              <li>
                <Icon name="check" size={15} />
                Track every booking status
              </li>
              <li>
                <Icon name="check" size={15} />
                Use the Smart Errand Assistant
              </li>
            </ul>
            <Link to="/register/student" className="btn btn-primary btn-block">
              Create a student account
              <Icon name="arrowRight" size={17} />
            </Link>
          </article>

          <article className="choice-card card choice-card-vendor">
            <span className="choice-icon">
              <Icon name="briefcase" size={26} />
            </span>
            <h2>I'm a vendor</h2>
            <p>
              Publish services, set prices and opening hours, then manage incoming
              bookings from one dashboard.
            </p>
            <ul className="choice-list">
              <li>
                <Icon name="check" size={15} />
                Create and edit service listings
              </li>
              <li>
                <Icon name="check" size={15} />
                Accept, start, ready and complete bookings
              </li>
              <li>
                <Icon name="check" size={15} />
                See simple revenue statistics
              </li>
            </ul>
            <Link to="/register/vendor" className="btn btn-primary btn-block">
              Create a vendor account
              <Icon name="arrowRight" size={17} />
            </Link>
          </article>
        </div>

        <p className="register-choice-foot">
          Already have an account? <Link to="/login">Log in</Link>
        </p>
      </div>
    </section>
  );
}
