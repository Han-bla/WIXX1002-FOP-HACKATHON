import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext.jsx';
import { FullPageLoader } from './Loaders.jsx';

function homeFor(user) {
  if (!user) return '/login';
  if (user.role === 'STUDENT') return '/student';
  if (user.role === 'VENDOR') return '/vendor';
  return '/';
}

export default function ProtectedRoute({ roles, children }) {
  const { user, initialising } = useAuth();
  const location = useLocation();

  if (initialising) {
    return <FullPageLoader />;
  }

  if (!user) {
    const next = encodeURIComponent(`${location.pathname}${location.search}`);
    return <Navigate to={`/login?next=${next}`} replace />;
  }

  if (roles && !roles.includes(user.role)) {
    return <Navigate to={homeFor(user)} replace />;
  }

  return children;
}
