import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { Empty, Loading, Notice, StatusBadge } from '../ui.jsx';
import { formatDate, money } from '../utils.js';

export default function Orders() {
  const [orders, setOrders] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    api.get('/api/orders').then(setOrders).catch((e) => setError(e.message));
  }, []);

  return (
    <section className="narrow">
      <h1 className="page-title">Your orders</h1>
      <Notice>{error}</Notice>
      {!orders && !error && <Loading />}
      {orders && orders.length === 0 && <Empty title="No orders yet"><Link to="/">Order your first meal</Link></Empty>}
      {orders && orders.map((o) => (
        <Link key={o.id} to={`/orders/${o.id}`} className="panel order-row">
          <div>
            <h3>{o.restaurantName}</h3>
            <p className="muted">
              {o.items.map((i) => `${i.quantity} × ${i.name}`).join(', ')}
            </p>
            <p className="muted">{formatDate(o.createdAt)}</p>
          </div>
          <div className="order-row-side">
            <StatusBadge status={o.status} />
            <strong>{money(o.total)}</strong>
          </div>
        </Link>
      ))}
    </section>
  );
}
