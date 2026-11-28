import { Link } from 'react-router-dom';
import Icon from './Icon.jsx';
import Logo from './Logo.jsx';

export default function AuthShell({
  eyebrow,
  title,
  subtitle,
  children,
  asideTitle = 'Campus life, without the queue.',
  asideText = 'Book trusted services, track every request and let the Smart Errand Assistant build your route.',
  points = [
    'Student and vendor accounts in one place',
    'Live booking status from the Java backend',
    'Smart schedules with travel and deadline checks',
  ],
  footer,
}) {
  return (
    <section className="auth-page">
      <div className="container auth-grid">
        <aside className="auth-aside">
          <Logo variant="light" />
          <div className="auth-aside-copy">
            <span className="eyebrow eyebrow-light">Campus Errand Hub</span>
            <h2>{asideTitle}</h2>
            <p>{asideText}</p>
            <ul className="auth-points">
              {points.map((point) => (
                <li key={point}>
                  <span className="auth-point-icon">
                    <Icon name="check" size={14} />
                  </span>
                  {point}
                </li>
              ))}
            </ul>
          </div>
          <div className="auth-aside-foot">
            <span>One account. Every campus errand.</span>
            <Link to="/marketplace" className="text-link text-link-light">
              Explore the marketplace
              <Icon name="arrowRight" size={15} />
            </Link>
          </div>
        </aside>

        <div className="auth-card card">
          <div className="auth-card-head">
            {eyebrow && <span className="eyebrow">{eyebrow}</span>}
            <h1>{title}</h1>
            {subtitle && <p>{subtitle}</p>}
          </div>
          {children}
          {footer && <div className="auth-card-footer">{footer}</div>}
        </div>
      </div>
    </section>
  );
}
