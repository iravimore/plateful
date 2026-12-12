import { Link } from 'react-router-dom';
import { Img } from '../ui.jsx';
import { money } from '../utils.js';

export default function RestaurantCard({ restaurant: r }) {
  return (
    <Link to={`/restaurants/${r.id}`} className={`rcard ${r.openNow ? '' : 'is-closed'}`}>
      <div className="rcard-media">
        <Img src={r.imageUrl} alt={r.name} className="rcard-img" />
        <span className="rating-pill">★ {r.rating.toFixed(1)}</span>
        {!r.openNow && <span className="closed-tag">Closed</span>}
      </div>
      <div className="rcard-body">
        <h3>{r.name}</h3>
        <p className="muted">{r.cuisine} · {r.area}</p>
        <p className="rcard-meta">
          <span>{r.deliveryMinutes} min</span>
          <span>{r.deliveryFee === 0 ? 'Free delivery' : `${money(r.deliveryFee)} delivery`}</span>
        </p>
      </div>
    </Link>
  );
}
