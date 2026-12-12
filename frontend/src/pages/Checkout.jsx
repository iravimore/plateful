import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import { useCart } from '../cart.jsx';
import { Empty, Notice } from '../ui.jsx';
import { money, taxFor } from '../utils.js';

export default function Checkout() {
  const { user } = useAuth();
  const { cart, subtotal, clear } = useCart();
  const navigate = useNavigate();

  const [restaurant, setRestaurant] = useState(null);
  const [address, setAddress] = useState('');
  const [phone, setPhone] = useState(user?.phone || '');
  const [note, setNote] = useState('');
  const [method, setMethod] = useState('UPI');
  const [upi, setUpi] = useState('');
  const [card, setCard] = useState({ number: '', expiry: '', cvv: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (!cart.restaurantId) return;
    api.get(`/api/restaurants/${cart.restaurantId}`).then((d) => setRestaurant(d.restaurant)).catch(() => {});
  }, [cart.restaurantId]);

  if (cart.items.length === 0) {
    return <Empty title="Your cart is empty"><Link to="/">Browse restaurants</Link></Empty>;
  }

  const fee = restaurant?.deliveryFee ?? 0;
  const tax = taxFor(subtotal);
  const total = subtotal + fee + tax;

  function validatePayment() {
    if (method === 'UPI' && !/^[\w.\-]{2,}@[a-zA-Z]{2,}$/.test(upi.trim())) return 'Enter a valid UPI ID, like name@bank';
    if (method === 'CARD') {
      if (card.number.replace(/\D/g, '').length !== 16) return 'Enter the 16-digit card number';
      if (!/^(0[1-9]|1[0-2])\/\d{2}$/.test(card.expiry)) return 'Enter the card expiry as MM/YY';
      if (!/^\d{3}$/.test(card.cvv)) return 'Enter the 3-digit CVV';
    }
    return '';
  }

  async function placeOrder(e) {
    e.preventDefault();
    setError('');
    const paymentError = validatePayment();
    if (paymentError) return setError(paymentError);

    setBusy(true);
    try {
      const order = await api.post('/api/orders', {
        restaurantId: cart.restaurantId,
        items: cart.items.map((i) => ({ menuItemId: i.id, quantity: i.quantity })),
        address,
        phone,
        paymentMethod: method,
        note: note.trim() || null,
        cardLast4: method === 'CARD' ? card.number.replace(/\D/g, '').slice(-4) : null,
      });
      clear();
      navigate(`/orders/${order.id}`, { replace: true });
    } catch (err) {
      setError(err.message);
      setBusy(false);
    }
  }

  return (
    <section className="narrow">
      <h1 className="page-title">Checkout</h1>
      <form onSubmit={placeOrder} className="stack">
        <div className="panel stack">
          <h2>Delivery details</h2>
          <label>Address
            <textarea required rows={3} value={address} onChange={(e) => setAddress(e.target.value)} placeholder="Flat, building, street, landmark" />
          </label>
          <label>Phone number
            <input required inputMode="numeric" pattern="\d{10}" maxLength={10} value={phone} onChange={(e) => setPhone(e.target.value.replace(/\D/g, ''))} placeholder="10-digit mobile number" />
          </label>
          <label>Note for the restaurant <small className="muted">(optional)</small>
            <input maxLength={200} value={note} onChange={(e) => setNote(e.target.value)} placeholder="Less spicy, no onions…" />
          </label>
        </div>

        <div className="panel stack">
          <h2>Payment</h2>
          <div className="radio-row">
            {[['UPI', 'UPI'], ['CARD', 'Card'], ['COD', 'Cash on delivery']].map(([key, label]) => (
              <label key={key} className={`radio ${method === key ? 'active' : ''}`}>
                <input type="radio" name="method" checked={method === key} onChange={() => setMethod(key)} />
                {label}
              </label>
            ))}
          </div>
          {method === 'UPI' && (
            <label>UPI ID
              <input value={upi} onChange={(e) => setUpi(e.target.value)} placeholder="name@bank" autoComplete="off" />
            </label>
          )}
          {method === 'CARD' && (
            <div className="card-fields">
              <label>Card number
                <input inputMode="numeric" value={card.number} maxLength={19} autoComplete="cc-number"
                  onChange={(e) => setCard({ ...card, number: e.target.value.replace(/\D/g, '').replace(/(.{4})/g, '$1 ').trim() })} placeholder="1234 5678 9012 3456" />
              </label>
              <label>Expiry
                <input value={card.expiry} maxLength={5} autoComplete="cc-exp" placeholder="MM/YY"
                  onChange={(e) => setCard({ ...card, expiry: e.target.value.replace(/[^\d/]/g, '') })} />
              </label>
              <label>CVV
                <input type="password" inputMode="numeric" value={card.cvv} maxLength={3} autoComplete="cc-csc"
                  onChange={(e) => setCard({ ...card, cvv: e.target.value.replace(/\D/g, '') })} />
              </label>
            </div>
          )}
          {method === 'COD' && <p className="muted">Pay {money(total)} in cash when your order arrives.</p>}
        </div>

        <div className="panel bill">
          <div><span>Item total</span><span>{money(subtotal)}</span></div>
          <div><span>Delivery fee</span><span>{fee === 0 ? 'Free' : money(fee)}</span></div>
          <div><span>Taxes</span><span>{money(tax)}</span></div>
          <div className="bill-total"><span>To pay</span><span>{money(total)}</span></div>
        </div>

        <Notice>{error}</Notice>
        <button className="btn btn-wide" disabled={busy}>{busy ? 'Placing order…' : method === 'COD' ? `Place order · ${money(total)}` : `Pay ${money(total)}`}</button>
      </form>
    </section>
  );
}
