import { useCallback, useEffect, useState } from 'react';
import { api } from '../api.js';
import { Empty, Loading, Notice, Tabs } from '../ui.jsx';
import { formatDate, money } from '../utils.js';

export default function DeliveryDashboard() {
  const [tab, setTab] = useState('requests');
  const [me, setMe] = useState(null);
  const [requests, setRequests] = useState(null);
  const [mine, setMine] = useState(null);
  const [error, setError] = useState('');
  const [busyId, setBusyId] = useState(null);

  const load = useCallback(() => {
    Promise.all([api.get('/api/delivery/me'), api.get('/api/delivery/requests'), api.get('/api/delivery/my')])
      .then(([m, r, t]) => { setMe(m); setRequests(r); setMine(t); })
      .catch((e) => setError(e.message));
  }, []);

  useEffect(() => {
    load();
    const timer = setInterval(load, 10000);
    return () => clearInterval(timer);
  }, [load]);

  async function act(taskId, action, body) {
    setBusyId(taskId);
    setError('');
    try {
      await api.post(`/api/delivery/tasks/${taskId}/${action}`, body);
      load();
    } catch (e) {
      setError(e.message);
    } finally {
      setBusyId(null);
    }
  }

  function shareLocation(taskId) {
    if (!navigator.geolocation) return setError('Location is not available on this device');
    navigator.geolocation.getCurrentPosition(
      (pos) => act(taskId, 'location', { lat: pos.coords.latitude, lng: pos.coords.longitude }),
      () => setError('Allow location access in your browser to share where you are'),
      { enableHighAccuracy: true, timeout: 10000 }
    );
  }

  if (!me || !requests || !mine) return error ? <Notice>{error}</Notice> : <Loading />;

  const active = mine.filter((t) => ['ACCEPTED', 'PICKED_UP'].includes(t.status));
  const history = mine.filter((t) => ['DELIVERED', 'CANCELLED'].includes(t.status));

  const route = (t) => (
    <div className="route">
      <div><span className="muted">Pick up from</span><p><strong>{t.restaurantName}</strong><br />{t.pickupAddress}</p></div>
      <div><span className="muted">Deliver to</span><p><strong>{t.customerName}</strong><br />{t.dropAddress}</p></div>
    </div>
  );

  return (
    <section>
      <div className="dash-head">
        <div>
          <h1 className="page-title">{me.partner.name}</h1>
          <p className="muted">{me.partner.vehicle} · {me.completed} delivered · {me.active} in progress</p>
        </div>
      </div>
      {me.partner.blocked && <Notice kind="warn">Your delivery account is on hold. Please contact support to start taking orders again.</Notice>}
      <Notice>{error}</Notice>
      <Tabs tabs={[['requests', `Requests (${requests.length})`], ['active', `Active (${active.length})`], ['history', 'History']]} value={tab} onChange={setTab} />

      {tab === 'requests' && (
        <div className="stack">
          {requests.length === 0 && <Empty title="No requests right now">New delivery requests appear here as restaurants accept orders.</Empty>}
          {requests.map((t) => (
            <div key={t.id} className="panel order-card">
              <div className="title-row"><h3>Order #{t.orderId}</h3><strong>{money(t.orderTotal)}</strong></div>
              {route(t)}
              {t.cashToCollect > 0 && <p className="note">Collect {money(t.cashToCollect)} in cash</p>}
              <div className="actions">
                <button className="btn btn-small" disabled={busyId === t.id || me.partner.blocked} onClick={() => act(t.id, 'accept')}>Accept delivery</button>
              </div>
            </div>
          ))}
        </div>
      )}

      {tab === 'active' && (
        <div className="stack">
          {active.length === 0 && <Empty title="Nothing in progress">Accept a request to get started.</Empty>}
          {active.map((t) => (
            <div key={t.id} className="panel order-card">
              <div className="title-row">
                <h3>Order #{t.orderId}</h3>
                <span className={`badge ${t.status === 'PICKED_UP' ? 'badge-warn' : 'badge-info'}`}>{t.status === 'PICKED_UP' ? 'On the way' : 'Heading to restaurant'}</span>
              </div>
              {route(t)}
              {t.cashToCollect > 0 && <p className="note">Collect {money(t.cashToCollect)} in cash</p>}
              {t.locationUpdatedAt && <p className="muted">Location shared {formatDate(t.locationUpdatedAt)}</p>}
              <div className="actions">
                <button className="btn btn-outline btn-small" disabled={busyId === t.id} onClick={() => shareLocation(t.id)}>Share my location</button>
                {t.status === 'ACCEPTED' && <button className="btn btn-small" disabled={busyId === t.id} onClick={() => act(t.id, 'pickup')}>Picked up</button>}
                {t.status === 'PICKED_UP' && <button className="btn btn-small" disabled={busyId === t.id} onClick={() => act(t.id, 'deliver')}>Delivered</button>}
              </div>
            </div>
          ))}
        </div>
      )}

      {tab === 'history' && (
        <div className="stack">
          {history.length === 0 && <Empty title="No past deliveries yet" />}
          {history.map((t) => (
            <div key={t.id} className="panel order-row">
              <div>
                <h3>Order #{t.orderId} · {t.restaurantName}</h3>
                <p className="muted">{t.dropAddress}</p>
              </div>
              <div className="order-row-side">
                <span className={`badge ${t.status === 'DELIVERED' ? 'badge-good' : 'badge-bad'}`}>{t.status === 'DELIVERED' ? 'Delivered' : 'Cancelled'}</span>
                <small className="muted">{formatDate(t.deliveredAt || t.createdAt)}</small>
              </div>
            </div>
          ))}
        </div>
      )}
    </section>
  );
}
