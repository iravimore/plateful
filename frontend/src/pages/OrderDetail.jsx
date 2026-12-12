import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api.js';
import { Loading, Notice, StatusBadge, Stars, VegMark } from '../ui.jsx';
import { FLOW, PAYMENT_METHOD, PAYMENT_STATUS, STATUS, formatDate, formatTime, isFinal, money } from '../utils.js';

const TRACKED = ['ACCEPTED', 'PREPARING', 'READY_FOR_PICKUP', 'PICKED_UP'];

export default function OrderDetail() {
  const { id } = useParams();
  const [data, setData] = useState(null);
  const [track, setTrack] = useState(null);
  const [error, setError] = useState('');
  const [actionError, setActionError] = useState('');
  const [rating, setRating] = useState(0);
  const [review, setReview] = useState('');
  const [busy, setBusy] = useState(false);

  async function load(signal) {
    try {
      const detail = await api.get(`/api/orders/${id}`);
      if (signal?.stopped) return null;
      setData(detail);
      if (TRACKED.includes(detail.order.status)) {
        api.get(`/api/delivery/track/${id}`).then((t) => !signal?.stopped && setTrack(t)).catch(() => {});
      }
      return detail;
    } catch (e) {
      if (!signal?.stopped) setError(e.message);
      return null;
    }
  }

  useEffect(() => {
    const signal = { stopped: false };
    let timer;
    const tick = async () => {
      const detail = await load(signal);
      if (detail && !isFinal(detail.order.status) && !signal.stopped) timer = setTimeout(tick, 8000);
    };
    tick();
    return () => {
      signal.stopped = true;
      clearTimeout(timer);
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [id]);

  async function cancelOrder() {
    if (!window.confirm('Cancel this order?')) return;
    setActionError('');
    try {
      await api.post(`/api/orders/${id}/cancel`);
      await load();
    } catch (e) {
      setActionError(e.message);
    }
  }

  async function submitRating(e) {
    e.preventDefault();
    if (!rating) return setActionError('Pick a star rating first');
    setBusy(true);
    setActionError('');
    try {
      await api.post(`/api/orders/${id}/rating`, { rating, review: review.trim() || null });
      await load();
    } catch (err) {
      setActionError(err.message);
    } finally {
      setBusy(false);
    }
  }

  if (error) return <Notice>{error}</Notice>;
  if (!data) return <Loading />;

  const { order, events } = data;
  const reached = new Map(events.map((ev) => [ev.status, ev.happenedAt]));
  const closed = order.status === 'CANCELLED' || order.status === 'REJECTED';
  const canCancel = order.status === 'PLACED' || order.status === 'ACCEPTED';

  return (
    <section className="narrow">
      <Link to="/orders" className="back">← All orders</Link>
      <div className="title-row">
        <h1 className="page-title">{order.restaurantName}</h1>
        <StatusBadge status={order.status} />
      </div>
      <p className="muted">Order #{order.id} · {formatDate(order.createdAt)}</p>

      <div className="panel">
        <ol className="timeline">
          {FLOW.map((step) => {
            const at = reached.get(step);
            const isCurrent = order.status === step;
            return (
              <li key={step} className={`${at ? 'done' : ''} ${isCurrent ? 'current' : ''}`}>
                <span className="dot" />
                <span>{STATUS[step].label}</span>
                {at && <time>{formatTime(at)}</time>}
              </li>
            );
          })}
          {closed && (
            <li className="done current closed">
              <span className="dot" />
              <span>{STATUS[order.status].label}</span>
              <time>{formatTime(reached.get(order.status))}</time>
            </li>
          )}
        </ol>
      </div>

      {order.partnerName && !closed && order.status !== 'DELIVERED' && (
        <div className="panel rider">
          <div>
            <h3>{order.partnerName} is delivering your order</h3>
            {order.partnerPhone && <p className="muted">Call {order.partnerPhone}</p>}
          </div>
          {track?.lat != null && (
            <a className="btn btn-small btn-outline" target="_blank" rel="noreferrer" href={`https://www.google.com/maps?q=${track.lat},${track.lng}`}>
              See last location
            </a>
          )}
        </div>
      )}

      <div className="panel">
        {order.items.map((i) => (
          <div key={i.id} className="line">
            <div><VegMark veg={i.veg} /> {i.quantity} × {i.name}</div>
            <strong>{money(i.price * i.quantity)}</strong>
          </div>
        ))}
        <div className="bill nested">
          <div><span>Item total</span><span>{money(order.subtotal)}</span></div>
          <div><span>Delivery fee</span><span>{order.deliveryFee === 0 ? 'Free' : money(order.deliveryFee)}</span></div>
          <div><span>Taxes</span><span>{money(order.tax)}</span></div>
          <div className="bill-total"><span>Total</span><span>{money(order.total)}</span></div>
        </div>
      </div>

      <div className="panel details">
        <div><span className="muted">Delivering to</span><p>{order.deliveryAddress}</p></div>
        <div><span className="muted">Payment</span><p>{PAYMENT_METHOD[order.paymentMethod]} · {PAYMENT_STATUS[order.paymentStatus] || order.paymentStatus}</p></div>
        {order.note && <div><span className="muted">Your note</span><p>{order.note}</p></div>}
      </div>

      <Notice>{actionError}</Notice>
      {canCancel && <button className="btn btn-danger-outline" onClick={cancelOrder}>Cancel order</button>}

      {order.status === 'DELIVERED' && (
        <div className="panel">
          {order.rating ? (
            <>
              <h3>Your rating</h3>
              <Stars value={order.rating} />
              {order.review && <p>{order.review}</p>}
            </>
          ) : (
            <form onSubmit={submitRating} className="stack">
              <h3>How was your order?</h3>
              <Stars value={rating} onChange={setRating} />
              <textarea rows={2} maxLength={300} value={review} onChange={(e) => setReview(e.target.value)} placeholder="Tell others what you thought (optional)" />
              <button className="btn btn-small" disabled={busy}>Submit rating</button>
            </form>
          )}
        </div>
      )}
    </section>
  );
}
