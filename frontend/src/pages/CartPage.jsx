import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import { useCart } from '../cart.jsx';
import { Empty, Notice, VegMark } from '../ui.jsx';
import { money, taxFor } from '../utils.js';

export default function CartPage() {
  const { cart, subtotal, setQuantity, clear } = useCart();
  const { user } = useAuth();
  const navigate = useNavigate();
  const [restaurant, setRestaurant] = useState(null);

  useEffect(() => {
    if (!cart.restaurantId) return;
    api.get(`/api/restaurants/${cart.restaurantId}`).then((d) => setRestaurant(d.restaurant)).catch(() => {});
  }, [cart.restaurantId]);

  if (cart.items.length === 0) {
    return (
      <Empty title="Your cart is empty">
        <Link to="/">Find something to eat</Link>
      </Empty>
    );
  }

  const fee = restaurant?.deliveryFee ?? 0;
  const tax = taxFor(subtotal);
  const total = subtotal + fee + tax;
  const minOrder = restaurant?.minOrder ?? 0;
  const belowMinimum = subtotal < minOrder;

  function checkout() {
    if (!user) navigate('/login?next=/checkout');
    else navigate('/checkout');
  }

  return (
    <section className="narrow">
      <h1 className="page-title">Your cart</h1>
      <p className="muted">From <Link to={`/restaurants/${cart.restaurantId}`}>{cart.restaurantName}</Link></p>

      <div className="panel">
        {cart.items.map((item) => (
          <div key={item.id} className="line">
            <div><VegMark veg={item.veg} /> {item.name}</div>
            <div className="stepper">
              <button onClick={() => setQuantity(item.id, item.quantity - 1)} aria-label={`Remove one ${item.name}`}>−</button>
              <span>{item.quantity}</span>
              <button onClick={() => setQuantity(item.id, Math.min(20, item.quantity + 1))} aria-label={`Add one more ${item.name}`}>+</button>
            </div>
            <strong>{money(item.price * item.quantity)}</strong>
          </div>
        ))}
      </div>

      <div className="panel bill">
        <div><span>Item total</span><span>{money(subtotal)}</span></div>
        <div><span>Delivery fee</span><span>{fee === 0 ? 'Free' : money(fee)}</span></div>
        <div><span>Taxes</span><span>{money(tax)}</span></div>
        <div className="bill-total"><span>To pay</span><span>{money(total)}</span></div>
      </div>

      {belowMinimum && <Notice kind="warn">Add {money(minOrder - subtotal)} more to reach the minimum order of {money(minOrder)}.</Notice>}

      <div className="actions">
        <button className="btn btn-ghost" onClick={clear}>Clear cart</button>
        <button className="btn" disabled={belowMinimum} onClick={checkout}>Continue to checkout</button>
      </div>
    </section>
  );
}
