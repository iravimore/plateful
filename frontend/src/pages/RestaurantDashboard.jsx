import { useCallback, useEffect, useState } from 'react';
import { api } from '../api.js';
import { Empty, Img, Loading, Notice, StatusBadge, Switch, Tabs, VegMark } from '../ui.jsx';
import { formatDate, money } from '../utils.js';

const NEXT_STEP = {
  ACCEPTED: ['PREPARING', 'Start preparing'],
  PREPARING: ['READY_FOR_PICKUP', 'Mark ready for pickup'],
};

export default function RestaurantDashboard() {
  const [tab, setTab] = useState('orders');
  const [restaurant, setRestaurant] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    api.get('/api/restaurant-panel/restaurant').then(setRestaurant).catch((e) => setError(e.message));
  }, []);

  async function toggleOpen(value) {
    try {
      setRestaurant(await api.patch(`/api/restaurant-panel/restaurant/open?value=${value}`));
    } catch (e) {
      setError(e.message);
    }
  }

  if (error && !restaurant) return <Notice>{error}</Notice>;
  if (!restaurant) return <Loading />;

  return (
    <section>
      <div className="dash-head">
        <div>
          <h1 className="page-title">{restaurant.name}</h1>
          <p className="muted">{restaurant.cuisine} · {restaurant.area}</p>
        </div>
        <label className="open-toggle">
          <span>{restaurant.openNow ? 'Accepting orders' : 'Closed'}</span>
          <Switch checked={restaurant.openNow} onChange={toggleOpen} label="Accepting orders" />
        </label>
      </div>
      <Notice>{error}</Notice>
      <Tabs tabs={[['orders', 'Orders'], ['menu', 'Menu']]} value={tab} onChange={setTab} />
      {tab === 'orders' ? <OrdersTab /> : <MenuTab />}
    </section>
  );
}

function OrdersTab() {
  const [orders, setOrders] = useState(null);
  const [error, setError] = useState('');
  const [busyId, setBusyId] = useState(null);

  const load = useCallback(() => {
    api.get('/api/restaurant-panel/orders').then(setOrders).catch((e) => setError(e.message));
  }, []);

  useEffect(() => {
    load();
    const timer = setInterval(load, 10000);
    return () => clearInterval(timer);
  }, [load]);

  async function move(id, status) {
    setBusyId(id);
    setError('');
    try {
      await api.patch(`/api/restaurant-panel/orders/${id}/status`, { status });
      load();
    } catch (e) {
      setError(e.message);
    } finally {
      setBusyId(null);
    }
  }

  if (!orders) return <Loading />;
  const incoming = orders.filter((o) => o.status === 'PLACED');
  const kitchen = orders.filter((o) => ['ACCEPTED', 'PREPARING'].includes(o.status));
  const handover = orders.filter((o) => ['READY_FOR_PICKUP', 'PICKED_UP'].includes(o.status));
  const past = orders.filter((o) => ['DELIVERED', 'CANCELLED', 'REJECTED'].includes(o.status)).slice(0, 12);

  const card = (o, actions) => (
    <div key={o.id} className="panel order-card">
      <div className="title-row">
        <h3>#{o.id} · {o.customerName}</h3>
        <StatusBadge status={o.status} />
      </div>
      <ul className="plain">
        {o.items.map((i) => <li key={i.id}><VegMark veg={i.veg} /> {i.quantity} × {i.name}</li>)}
      </ul>
      {o.note && <p className="note">“{o.note}”</p>}
      <p className="muted">{formatDate(o.createdAt)} · {money(o.total)} · {o.paymentMethod === 'COD' ? 'Cash on delivery' : 'Paid online'}</p>
      {actions}
    </div>
  );

  return (
    <div className="stack">
      <Notice>{error}</Notice>
      <h2 className="section-title">New orders {incoming.length > 0 && <span className="count">{incoming.length}</span>}</h2>
      {incoming.length === 0 && <Empty title="No new orders">New orders show up here automatically.</Empty>}
      {incoming.map((o) => card(o, (
        <div className="actions">
          <button className="btn btn-danger-outline btn-small" disabled={busyId === o.id} onClick={() => move(o.id, 'REJECTED')}>Decline</button>
          <button className="btn btn-small" disabled={busyId === o.id} onClick={() => move(o.id, 'ACCEPTED')}>Accept order</button>
        </div>
      )))}

      {kitchen.length > 0 && <h2 className="section-title">In the kitchen</h2>}
      {kitchen.map((o) => card(o, (
        <div className="actions">
          <button className="btn btn-small" disabled={busyId === o.id} onClick={() => move(o.id, NEXT_STEP[o.status][0])}>{NEXT_STEP[o.status][1]}</button>
        </div>
      )))}

      {handover.length > 0 && <h2 className="section-title">Waiting for the rider</h2>}
      {handover.map((o) => card(o, o.partnerName && <p className="muted">Rider: {o.partnerName}</p>))}

      {past.length > 0 && <h2 className="section-title">Recent history</h2>}
      {past.map((o) => card(o))}
    </div>
  );
}

const emptyItem = { name: '', description: '', category: '', price: '', veg: true, imageUrl: '' };

function MenuTab() {
  const [items, setItems] = useState(null);
  const [form, setForm] = useState(emptyItem);
  const [editingId, setEditingId] = useState(null);
  const [error, setError] = useState('');

  const load = useCallback(() => {
    api.get('/api/restaurant-panel/menu').then(setItems).catch((e) => setError(e.message));
  }, []);
  useEffect(load, [load]);

  async function save(e) {
    e.preventDefault();
    setError('');
    const body = { ...form, price: Number(form.price), imageUrl: form.imageUrl.trim() || null };
    try {
      if (editingId) await api.put(`/api/restaurant-panel/menu/${editingId}`, body);
      else await api.post('/api/restaurant-panel/menu', body);
      setForm(emptyItem);
      setEditingId(null);
      load();
    } catch (err) {
      setError(err.message);
    }
  }

  async function setAvailable(item, value) {
    try {
      await api.patch(`/api/restaurant-panel/menu/${item.id}/availability?value=${value}`);
      load();
    } catch (err) {
      setError(err.message);
    }
  }

  async function remove(item) {
    if (!window.confirm(`Remove ${item.name} from the menu?`)) return;
    try {
      await api.del(`/api/restaurant-panel/menu/${item.id}`);
      load();
    } catch (err) {
      setError(err.message);
    }
  }

  function edit(item) {
    setEditingId(item.id);
    setForm({ name: item.name, description: item.description || '', category: item.category, price: item.price, veg: item.veg, imageUrl: item.imageUrl || '' });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  if (!items) return <Loading />;

  return (
    <div className="stack">
      <form className="panel form-grid" onSubmit={save}>
        <h2>{editingId ? 'Edit item' : 'Add a dish'}</h2>
        <label>Name<input required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} /></label>
        <label>Category<input required list="categories" value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })} />
          <datalist id="categories">{[...new Set(items.map((i) => i.category))].map((c) => <option key={c} value={c} />)}</datalist>
        </label>
        <label>Price (₹)<input required type="number" min="1" value={form.price} onChange={(e) => setForm({ ...form, price: e.target.value })} /></label>
        <label>Photo link<input type="url" value={form.imageUrl} onChange={(e) => setForm({ ...form, imageUrl: e.target.value })} placeholder="https://…" /></label>
        <label className="wide">Description<input value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} /></label>
        <label className="check"><input type="checkbox" checked={form.veg} onChange={(e) => setForm({ ...form, veg: e.target.checked })} /> Vegetarian</label>
        <Notice>{error}</Notice>
        <div className="actions">
          {editingId && <button type="button" className="btn btn-ghost btn-small" onClick={() => { setEditingId(null); setForm(emptyItem); }}>Cancel</button>}
          <button className="btn btn-small">{editingId ? 'Save changes' : 'Add to menu'}</button>
        </div>
      </form>

      <div className="panel">
        {items.length === 0 && <Empty title="Your menu is empty">Add your first dish above.</Empty>}
        {items.map((item) => (
          <div key={item.id} className="menu-row">
            <Img src={item.imageUrl} alt={item.name} className="menu-thumb" />
            <div className="menu-row-text">
              <h3><VegMark veg={item.veg} /> {item.name}</h3>
              <p className="muted">{item.category} · {money(item.price)}</p>
            </div>
            <div className="menu-row-actions">
              <label className="open-toggle"><span>{item.available ? 'Available' : 'Sold out'}</span>
                <Switch checked={item.available} onChange={(v) => setAvailable(item, v)} label={`${item.name} availability`} />
              </label>
              <button className="link-button" onClick={() => edit(item)}>Edit</button>
              <button className="link-button danger" onClick={() => remove(item)}>Remove</button>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
