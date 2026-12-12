import { useEffect, useMemo, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api.js';
import { useCart } from '../cart.jsx';
import { Img, Loading, Notice, Stars, VegMark } from '../ui.jsx';
import { money } from '../utils.js';

export default function RestaurantPage() {
  const { id } = useParams();
  const { cart, count, subtotal, add, setQuantity } = useCart();
  const [data, setData] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    setData(null);
    setError('');
    api.get(`/api/restaurants/${id}`).then(setData).catch((e) => setError(e.message));
  }, [id]);

  const groups = useMemo(() => {
    const byCategory = new Map();
    (data?.menu || []).forEach((item) => {
      if (!byCategory.has(item.category)) byCategory.set(item.category, []);
      byCategory.get(item.category).push(item);
    });
    return [...byCategory];
  }, [data]);

  if (error) return <Notice>{error}</Notice>;
  if (!data) return <Loading />;

  const r = data.restaurant;
  const inThisCart = cart.restaurantId === r.id;
  const quantityOf = (itemId) => (inThisCart ? cart.items.find((i) => i.id === itemId)?.quantity || 0 : 0);

  function addItem(item) {
    if (cart.items.length && cart.restaurantId !== r.id) {
      const ok = window.confirm(`Your cart has items from ${cart.restaurantName}. Start a new cart with ${r.name}?`);
      if (!ok) return;
      add({ id: r.id, name: r.name }, item, true);
      return;
    }
    add({ id: r.id, name: r.name }, item);
  }

  return (
    <article>
      <div className="venue">
        <Img src={r.imageUrl} alt={r.name} className="venue-img" />
        <div className="venue-info">
          <h1>{r.name}</h1>
          <p className="muted">{r.cuisine} · {r.area}</p>
          <p>{r.description}</p>
          <div className="venue-facts">
            <span className="rating-inline"><Stars value={r.rating} /> {r.rating.toFixed(1)} <small>({r.ratingCount})</small></span>
            <span>{r.deliveryMinutes} min</span>
            <span>{r.deliveryFee === 0 ? 'Free delivery' : `${money(r.deliveryFee)} delivery`}</span>
            <span>Min. order {money(r.minOrder)}</span>
          </div>
          {!r.openNow && <Notice kind="warn">This restaurant is closed right now. You can browse the menu, but ordering is paused.</Notice>}
        </div>
      </div>

      {groups.map(([category, items]) => (
        <section key={category} className="menu-group">
          <h2 className="section-title">{category}</h2>
          <div className="menu-list">
            {items.map((item) => {
              const qty = quantityOf(item.id);
              return (
                <div key={item.id} className={`dish ${item.available ? '' : 'is-unavailable'}`}>
                  <div className="dish-text">
                    <h3><VegMark veg={item.veg} /> {item.name}</h3>
                    <p className="dish-price">{money(item.price)}</p>
                    {item.description && <p className="muted">{item.description}</p>}
                  </div>
                  <div className="dish-side">
                    <Img src={item.imageUrl} alt={item.name} className="dish-img" />
                    {!item.available ? (
                      <span className="sold-out">Unavailable</span>
                    ) : qty === 0 ? (
                      <button className="btn btn-small btn-outline" disabled={!r.openNow} onClick={() => addItem(item)}>Add</button>
                    ) : (
                      <div className="stepper">
                        <button onClick={() => setQuantity(item.id, qty - 1)} aria-label={`Remove one ${item.name}`}>−</button>
                        <span>{qty}</span>
                        <button onClick={() => addItem(item)} aria-label={`Add one more ${item.name}`}>+</button>
                      </div>
                    )}
                  </div>
                </div>
              );
            })}
          </div>
        </section>
      ))}

      {inThisCart && count > 0 && (
        <Link to="/cart" className="cart-bar">
          <span>{count} item{count > 1 ? 's' : ''} · {money(subtotal)}</span>
          <strong>View cart</strong>
        </Link>
      )}
    </article>
  );
}
