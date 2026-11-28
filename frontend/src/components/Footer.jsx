import { Link } from 'react-router-dom';
import Logo from './Logo.jsx';
import Icon from './Icon.jsx';

export default function Footer() {
  return (
    <footer className="site-footer">
      <div className="container footer-grid">
        <div className="footer-brand">
          <Logo variant="light" />
          <p>
            One place to book trusted campus services and plan every errand around
            your timetable.
          </p>
          <span className="footer-note">
            <Icon name="shield" size={15} />
            Bookings and schedules are validated by the Java backend.
          </span>
        </div>

        <div className="footer-column">
          <h4>Explore</h4>
          <Link to="/marketplace">Marketplace</Link>
          <Link to="/marketplace?category=PRINTING">Printing</Link>
          <Link to="/marketplace?category=LAUNDRY">Laundry</Link>
          <Link to="/marketplace?category=PARCEL">Parcels</Link>
        </div>

        <div className="footer-column">
          <h4>Your account</h4>
          <Link to="/login">Log in</Link>
          <Link to="/register/student">Student sign up</Link>
          <Link to="/register/vendor">Vendor sign up</Link>
          <Link to="/student/assistant">Smart Errand Assistant</Link>
        </div>

        <div className="footer-column">
          <h4>Campus</h4>
          <span>Library</span>
          <span>Student Center</span>
          <span>Block A · B · C</span>
          <span>Hostel · Cafeteria</span>
        </div>
      </div>

      <div className="container footer-bottom">
        <span>© {new Date().getFullYear()} Campus Errand Hub. Student project.</span>
        <span>React frontend · Spring Boot API</span>
      </div>
    </footer>
  );
}
