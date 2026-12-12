import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from './auth.jsx';
import { homeFor } from './utils.js';
import { Loading } from './ui.jsx';

export default function RequireRole({ roles, children }) {
  const { user, ready } = useAuth();
  const location = useLocation();
  if (!ready) return <Loading />;
  if (!user) return <Navigate to={`/login?next=${encodeURIComponent(location.pathname)}`} replace />;
  if (!roles.includes(user.role)) return <Navigate to={homeFor(user.role)} replace />;
  return children;
}
