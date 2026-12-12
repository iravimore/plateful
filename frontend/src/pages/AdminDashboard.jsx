import { useCallback, useEffect, useState } from 'react';
import { api } from '../api.js';
import { Empty, Loading, Notice, StatusBadge, Switch, Tabs } from '../ui.jsx';
import { PAYMENT_METHOD, PAYMENT_STATUS, STATUS, formatDate, money } from '../utils.js';

export default function AdminDashboard() {
  const [tab, setTab] = useState('overview');
  return (
    <section>
      <h1 className="page-title">Admin</h1>
      <Tabs
        tabs={[['overview', 'Overview'], ['orders', 'Orders'], ['payments', 'Payments'], ['restaurants', 'Restaurants'], ['partners', 'Delivery partners'], ['users', 'Users']]}
        value={tab}
        onChange={setTab}
      />
      {tab === 'overview' && <Overview />}
      {tab === 'orders' && <Orders />}
      {tab === 'payments' && <Payments />}
      {tab === 'restaurants' && <Restaurants />}
      {tab === 'partners' && <Partners />}
      {tab === 'users' && <Users />}
    </section>
  );
}

/** Small helper so each tab loads its list the same way. */
function useList(url) {
  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const reload = useCallback(() => {
    api.get(url).then(setData).catch((e) => setError(e.message));
  }, [url]);
  useEffect(() => {
    setData(null);
    reload();
  }, [reload]);
  return { data, error, setError, reload };
}

function Overview() {
  const stats = useList('/api/admin/stats');
  const users = useList('/api/admin/users');
  const restaurants = useList('/api/admin/restaurants');
  const partners = useList('/api/admin/delivery/partners');

  if (stats.error) return <Notice>{stats.error}</Notice>;
  if (!stats.data) return <Loading />;
  const s = stats.data;
  const peak = Math.max(1, ...s.last7Days.map((d) => d.orders));

  const tiles = [
    ['Orders today', s.todayOrders],
    ['Active orders', s.active],
    ['Delivered', s.delivered],
    ['Revenue (delivered)', money(s.revenue)],
    ['Customers', users.data ? users.data.filter((u) => u.role === 'CUSTOMER').length : '–'],
    ['Restaurants', restaurants.data ? restaurants.data.length : '–'],
    ['Delivery partners', partners.data ? partners.data.length : '–'],
    ['Cancelled / declined', s.cancelled],
  ];

  return (
    <div className="stack">
      <div className="tiles">
        {tiles.map(([label, value]) => (
          <div key={label} className="tile"><span className="muted">{label}</span><strong>{value}</strong></div>
        ))}
      </div>

      <div className="two-col">
        <div className="panel">
          <h2>Last 7 days</h2>
          <div className="bars">
            {s.last7Days.map((d) => (
              <div key={d.date} className="bar-col" title={`${d.orders} orders · ${money(d.revenue)}`}>
                <span className="bar-value">{d.orders}</span>
                <div className="bar" style={{ height: `${Math.max(4, (d.orders / peak) * 100)}%` }} />
                <span className="bar-label">{new Date(d.date).toLocaleDateString('en-IN', { weekday: 'short' })}</span>
              </div>
            ))}
          </div>
        </div>
        <div className="panel">
          <h2>Busiest restaurants</h2>
          {s.topRestaurants.length === 0 && <p className="muted">Orders will rank here once they come in.</p>}
          {s.topRestaurants.map((r) => (
            <div key={r.name} className="line"><span>{r.name}</span><strong>{r.count}</strong></div>
          ))}
        </div>
      </div>

      <div className="panel">
        <h2>Orders by status</h2>
        <div className="status-grid">
          {Object.entries(s.byStatus).map(([status, count]) => (
            <div key={status}><StatusBadge status={status} /> <strong>{count}</strong></div>
          ))}
        </div>
      </div>
    </div>
  );
}

function Orders() {
  const [status, setStatus] = useState('');
  const { data, error } = useList(`/api/admin/orders${status ? `?status=${status}` : ''}`);
  return (
    <div className="stack">
      <div className="toolbar">
        <select value={status} onChange={(e) => setStatus(e.target.value)} aria-label="Filter by status">
          <option value="">All statuses</option>
          {Object.keys(STATUS).map((key) => <option key={key} value={key}>{STATUS[key].label}</option>)}
        </select>
      </div>
      <Notice>{error}</Notice>
      {!data && !error && <Loading />}
      {data && data.length === 0 && <Empty title="No orders found" />}
      {data && data.length > 0 && (
        <div className="table-wrap">
          <table>
            <thead><tr><th>#</th><th>Customer</th><th>Restaurant</th><th>Total</th><th>Payment</th><th>Rider</th><th>Status</th><th>Placed</th></tr></thead>
            <tbody>
              {data.map((o) => (
                <tr key={o.id}>
                  <td>{o.id}</td><td>{o.customerName}</td><td>{o.restaurantName}</td><td>{money(o.total)}</td>
                  <td>{PAYMENT_METHOD[o.paymentMethod]}</td><td>{o.partnerName || '–'}</td>
                  <td><StatusBadge status={o.status} /></td><td>{formatDate(o.createdAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

function Payments() {
  const [status, setStatus] = useState('');
  const { data, error, setError, reload } = useList(`/api/admin/payments${status ? `?status=${status}` : ''}`);

  async function refund(payment) {
    if (!window.confirm(`Refund ${money(payment.amount)} for order #${payment.orderId}?`)) return;
    try {
      await api.post(`/api/admin/payments/${payment.id}/refund`);
      reload();
    } catch (e) {
      setError(e.message);
    }
  }

  const total = (list, ...statuses) => list.filter((p) => statuses.includes(p.status)).reduce((n, p) => n + p.amount, 0);

  return (
    <div className="stack">
      {data && (
        <div className="tiles">
          <div className="tile"><span className="muted">Received online</span><strong>{money(total(data, 'PAID'))}</strong></div>
          <div className="tile"><span className="muted">Cash collected</span><strong>{money(total(data, 'COLLECTED'))}</strong></div>
          <div className="tile"><span className="muted">Refunds waiting</span><strong>{money(total(data, 'REFUND_PENDING'))}</strong></div>
          <div className="tile"><span className="muted">Refunded</span><strong>{money(total(data, 'REFUNDED'))}</strong></div>
        </div>
      )}
      <div className="toolbar">
        <select value={status} onChange={(e) => setStatus(e.target.value)} aria-label="Filter by status">
          <option value="">All payments</option>
          {Object.entries(PAYMENT_STATUS).map(([key, label]) => <option key={key} value={key}>{label}</option>)}
        </select>
      </div>
      <Notice>{error}</Notice>
      {!data && !error && <Loading />}
      {data && data.length === 0 && <Empty title="No payments found" />}
      {data && data.length > 0 && (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Order</th><th>Amount</th><th>Method</th><th>Status</th><th>Reference</th><th>Date</th><th /></tr></thead>
            <tbody>
              {data.map((p) => (
                <tr key={p.id}>
                  <td>#{p.orderId}</td><td>{money(p.amount)}</td><td>{PAYMENT_METHOD[p.paymentMethod]}</td>
                  <td>{PAYMENT_STATUS[p.status]}</td><td>{p.refundRef || p.transactionRef || '–'}</td><td>{formatDate(p.createdAt)}</td>
                  <td>{(p.status === 'REFUND_PENDING' || p.status === 'PAID') && <button className="link-button" onClick={() => refund(p)}>Refund</button>}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

const blankRestaurant = { name: '', cuisine: '', area: '', address: '', description: '', imageUrl: '', ownerEmail: '', deliveryMinutes: 30, deliveryFee: 30, minOrder: 150, pureVeg: false };

function Restaurants() {
  const { data, error, setError, reload } = useList('/api/admin/restaurants');
  const [form, setForm] = useState(blankRestaurant);
  const [open, setOpen] = useState(false);
  const set = (key) => (e) => setForm({ ...form, [key]: e.target.value });

  async function toggle(r, value) {
    try {
      await api.patch(`/api/admin/restaurants/${r.id}/active?value=${value}`);
      reload();
    } catch (e) {
      setError(e.message);
    }
  }

  async function create(e) {
    e.preventDefault();
    setError('');
    try {
      await api.post('/api/admin/restaurants', {
        ...form,
        imageUrl: form.imageUrl.trim() || null,
        deliveryMinutes: Number(form.deliveryMinutes),
        deliveryFee: Number(form.deliveryFee),
        minOrder: Number(form.minOrder),
      });
      setForm(blankRestaurant);
      setOpen(false);
      reload();
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <div className="stack">
      <div className="toolbar"><button className="btn btn-small" onClick={() => setOpen(!open)}>{open ? 'Close form' : 'Add restaurant'}</button></div>
      {open && (
        <form className="panel form-grid" onSubmit={create}>
          <p className="muted wide">Create the owner's account in the Users tab first, then use the same email here.</p>
          <label>Name<input required value={form.name} onChange={set('name')} /></label>
          <label>Cuisine<input required value={form.cuisine} onChange={set('cuisine')} /></label>
          <label>Area<input required value={form.area} onChange={set('area')} /></label>
          <label>Owner email<input required type="email" value={form.ownerEmail} onChange={set('ownerEmail')} /></label>
          <label className="wide">Address<input required value={form.address} onChange={set('address')} /></label>
          <label className="wide">Tagline<input value={form.description} onChange={set('description')} /></label>
          <label className="wide">Photo link<input type="url" value={form.imageUrl} onChange={set('imageUrl')} /></label>
          <label>Delivery time (min)<input type="number" min="5" value={form.deliveryMinutes} onChange={set('deliveryMinutes')} /></label>
          <label>Delivery fee (₹)<input type="number" min="0" value={form.deliveryFee} onChange={set('deliveryFee')} /></label>
          <label>Minimum order (₹)<input type="number" min="0" value={form.minOrder} onChange={set('minOrder')} /></label>
          <label className="check"><input type="checkbox" checked={form.pureVeg} onChange={(e) => setForm({ ...form, pureVeg: e.target.checked })} /> Pure veg</label>
          <button className="btn btn-small">Create restaurant</button>
        </form>
      )}
      <Notice>{error}</Notice>
      {!data && !error && <Loading />}
      {data && (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Restaurant</th><th>Cuisine</th><th>Area</th><th>Owner</th><th>Rating</th><th>Listed</th></tr></thead>
            <tbody>
              {data.map((r) => (
                <tr key={r.id}>
                  <td>{r.name}</td><td>{r.cuisine}</td><td>{r.area}</td><td>{r.ownerEmail}</td>
                  <td>★ {r.rating.toFixed(1)} <small className="muted">({r.ratingCount})</small></td>
                  <td><Switch checked={r.active} onChange={(v) => toggle(r, v)} label={`${r.name} listed`} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

function Partners() {
  const { data, error, setError, reload } = useList('/api/admin/delivery/partners');

  async function setBlocked(p, value) {
    try {
      await api.patch(`/api/admin/delivery/partners/${p.id}/blocked?value=${value}`);
      reload();
    } catch (e) {
      setError(e.message);
    }
  }

  return (
    <div className="stack">
      <Notice>{error}</Notice>
      {!data && !error && <Loading />}
      {data && data.length === 0 && <Empty title="No delivery partners yet" />}
      {data && data.length > 0 && (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Name</th><th>Email</th><th>Phone</th><th>Vehicle</th><th>Deliveries</th><th>Last seen</th><th>Active</th></tr></thead>
            <tbody>
              {data.map((p) => (
                <tr key={p.id}>
                  <td>{p.name}</td><td>{p.email}</td><td>{p.phone || '–'}</td><td>{p.vehicle}</td><td>{p.totalDeliveries}</td>
                  <td>{p.lastSeenAt ? formatDate(p.lastSeenAt) : '–'}</td>
                  <td><Switch checked={!p.blocked} onChange={(v) => setBlocked(p, !v)} label={`${p.name} active`} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

const blankUser = { name: '', email: '', phone: '', password: '', role: 'RESTAURANT' };

function Users() {
  const [role, setRole] = useState('');
  const { data, error, setError, reload } = useList(`/api/admin/users${role ? `?role=${role}` : ''}`);
  const [form, setForm] = useState(blankUser);
  const [open, setOpen] = useState(false);
  const set = (key) => (e) => setForm({ ...form, [key]: e.target.value });

  async function toggle(u, value) {
    try {
      await api.patch(`/api/admin/users/${u.id}/active?value=${value}`);
      reload();
    } catch (e) {
      setError(e.message);
    }
  }

  async function create(e) {
    e.preventDefault();
    setError('');
    try {
      await api.post('/api/admin/users', { ...form, phone: form.phone || null });
      setForm(blankUser);
      setOpen(false);
      reload();
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <div className="stack">
      <div className="toolbar">
        <select value={role} onChange={(e) => setRole(e.target.value)} aria-label="Filter by role">
          <option value="">All roles</option>
          <option value="CUSTOMER">Customers</option>
          <option value="RESTAURANT">Restaurant owners</option>
          <option value="DELIVERY">Delivery partners</option>
          <option value="ADMIN">Admins</option>
        </select>
        <button className="btn btn-small" onClick={() => setOpen(!open)}>{open ? 'Close form' : 'Add account'}</button>
      </div>
      {open && (
        <form className="panel form-grid" onSubmit={create}>
          <label>Name<input required value={form.name} onChange={set('name')} /></label>
          <label>Email<input required type="email" value={form.email} onChange={set('email')} /></label>
          <label>Phone<input inputMode="numeric" pattern="\d{10}" maxLength={10} value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value.replace(/\D/g, '') })} /></label>
          <label>Password<input required type="password" minLength={6} value={form.password} onChange={set('password')} /></label>
          <label>Role
            <select value={form.role} onChange={set('role')}>
              <option value="RESTAURANT">Restaurant owner</option>
              <option value="DELIVERY">Delivery partner</option>
              <option value="CUSTOMER">Customer</option>
              <option value="ADMIN">Admin</option>
            </select>
          </label>
          <button className="btn btn-small">Create account</button>
        </form>
      )}
      <Notice>{error}</Notice>
      {!data && !error && <Loading />}
      {data && (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Name</th><th>Email</th><th>Phone</th><th>Role</th><th>Joined</th><th>Active</th></tr></thead>
            <tbody>
              {data.map((u) => (
                <tr key={u.id}>
                  <td>{u.name}</td><td>{u.email}</td><td>{u.phone || '–'}</td><td>{u.role.charAt(0) + u.role.slice(1).toLowerCase()}</td>
                  <td>{formatDate(u.createdAt)}</td>
                  <td><Switch checked={u.active} onChange={(v) => toggle(u, v)} label={`${u.name} active`} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
