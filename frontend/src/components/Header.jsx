import { useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth.jsx';
import { useCart } from '../cart.jsx';
import { homeFor } from '../utils.js';

export default function Header() {
  const { user, logout } = useAuth();
  const { count } = useCart();
  const navigate = useNavigate();
  const [query, setQuery] = useState('');
  const isCustomer = !user || user.role === 'CUSTOMER';

  function search(e) {
    e.preventDefault();
    navigate(query.trim() ? `/?q=${encodeURIComponent(query.trim())}` : '/');
  }

  return (
    <header className="site-header">
      <div className="container header-row">
        <Link to={user ? homeFor(user.role) : '/'} className="logo">
          <span className="logo-dot" />
          Plateful
        </Link>

        {isCustomer && (
          <form className="header-search" onSubmit={search} role="search">
            <input value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Search restaurants or dishes" aria-label="Search restaurants or dishes" />
          </form>
        )}

        <nav className="header-nav">
          {isCustomer && user && <NavLink to="/orders">Orders</NavLink>}
          {isCustomer && (
            <NavLink to="/cart" className="cart-link">
              Cart
              {count > 0 && <span className="cart-count">{count}</span>}
            </NavLink>
          )}
          {user ? (
            <>
              {user.role !== 'CUSTOMER' && <NavLink to={homeFor(user.role)}>Dashboard</NavLink>}
              <button className="link-button" onClick={() => { logout(); navigate('/'); }}>
                Sign out
              </button>
            </>
          ) : (
            <Link to="/login" className="btn btn-small">Sign in</Link>
          )}
        </nav>
      </div>
    </header>
  );
}
