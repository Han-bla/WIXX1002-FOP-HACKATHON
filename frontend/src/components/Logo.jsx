import { Link } from 'react-router-dom';

export default function Logo({ variant = 'light', compact = false, to = '/' }) {
  return (
    <Link to={to} className={`logo logo-${variant}`} aria-label="Campus Errand Hub home">
      <svg className="logo-mark" viewBox="0 0 44 44" role="img" aria-hidden="true">
        <rect x="1" y="1" width="42" height="42" rx="12" fill="currentColor" />
        <path d="M22 10 36 17 22 24 8 17Z" fill="#FFFFFF" />
        <path
          d="M13.5 20.5v6.2c0 2.6 17 2.6 17 0v-6.2"
          fill="none"
          stroke="#8FC2FF"
          strokeWidth="2.6"
          strokeLinecap="round"
        />
        <path d="M35 18v7" stroke="#8FC2FF" strokeWidth="2.4" strokeLinecap="round" />
        <circle cx="35" cy="27" r="1.7" fill="#8FC2FF" />
      </svg>
      {!compact && (
        <span className="logo-text">
          Campus <strong>Errand Hub</strong>
        </span>
      )}
    </Link>
  );
}
