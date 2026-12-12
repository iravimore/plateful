import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api } from '../api.js';
import RestaurantCard from '../components/RestaurantCard.jsx';
import { Empty, Img, Loading, Notice, VegMark } from '../ui.jsx';
import { money } from '../utils.js';

const HERO_PHOTOS = [
  'https://images.unsplash.com/photo-1585937421612-70a008356fbe?auto=format&fit=crop&w=700&q=70',
  'https://images.unsplash.com/photo-1513104890138-7c749659a591?auto=format&fit=crop&w=500&q=70',
  'https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?auto=format&fit=crop&w=500&q=70',
];

export default function Home() {
  const [params] = useSearchParams();
  const q = (params.get('q') || '').trim();

  const [cuisines, setCuisines] = useState([]);
  const [cuisine, setCuisine] = useState('');
  const [vegOnly, setVegOnly] = useState(false);
  const [sort, setSort] = useState('rating');
  const [list, setList] = useState(null);
  const [found, setFound] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    api.get('/api/restaurants/cuisines').then(setCuisines).catch(() => {});
  }, []);

  useEffect(() => {
    setError('');
    if (q) {
      setFound(null);
      api.get(`/api/restaurants/search?q=${encodeURIComponent(q)}`).then(setFound).catch((e) => setError(e.message));
      return;
    }
    setList(null);
    const qs = new URLSearchParams({ sort });
    if (cuisine) qs.set('cuisine', cuisine);
    if (vegOnly) qs.set('veg', 'true');
    api.get(`/api/restaurants?${qs}`).then(setList).catch((e) => setError(e.message));
  }, [q, cuisine, vegOnly, sort]);

  if (q) {
    return (
      <section>
        <h1 className="page-title">Results for “{q}”</h1>
        <Notice>{error}</Notice>
        {!found && !error && <Loading />}
        {found && found.restaurants.length === 0 && found.items.length === 0 && (
          <Empty title="Nothing matched your search">Try a dish name like “biryani” or a cuisine like “pizza”.</Empty>
        )}
        {found && found.restaurants.length > 0 && (
          <>
            <h2 className="section-title">Restaurants</h2>
            <div className="grid">{found.restaurants.map((r) => <RestaurantCard key={r.id} restaurant={r} />)}</div>
          </>
        )}
        {found && found.items.length > 0 && (
          <>
            <h2 className="section-title">Dishes</h2>
            <div className="hit-list">
              {found.items.map((hit) => (
                <Link key={hit.item.id} to={`/restaurants/${hit.restaurantId}`} className="hit">
                  <Img src={hit.item.imageUrl} alt={hit.item.name} className="hit-img" />
                  <div>
                    <h3><VegMark veg={hit.item.veg} /> {hit.item.name}</h3>
                    <p className="muted">{hit.restaurantName} · {hit.cuisine}</p>
                  </div>
                  <strong>{money(hit.item.price)}</strong>
                </Link>
              ))}
            </div>
          </>
        )}
      </section>
    );
  }

  return (
    <>
      <section className="hero">
        <div className="hero-copy">
          <h1>Dinner from the kitchens around you</h1>
          <p>Forty-two restaurants across Bengaluru, delivered hot to your door.</p>
        </div>
        <div className="hero-photos" aria-hidden="true">
          {HERO_PHOTOS.map((src, i) => (
            <Img key={src} src={src} alt="" className={`hero-photo hero-photo-${i + 1}`} />
          ))}
        </div>
      </section>

      <section>
        <div className="filters">
          <div className="chips" role="group" aria-label="Cuisine">
            <button className={`chip ${cuisine === '' ? 'active' : ''}`} onClick={() => setCuisine('')}>All</button>
            {cuisines.map((c) => (
              <button key={c} className={`chip ${cuisine === c ? 'active' : ''}`} onClick={() => setCuisine(c)}>{c}</button>
            ))}
          </div>
          <div className="filter-controls">
            <label className="check">
              <input type="checkbox" checked={vegOnly} onChange={(e) => setVegOnly(e.target.checked)} />
              Pure veg
            </label>
            <select value={sort} onChange={(e) => setSort(e.target.value)} aria-label="Sort by">
              <option value="rating">Top rated</option>
              <option value="time">Fastest delivery</option>
              <option value="fee">Lowest delivery fee</option>
            </select>
          </div>
        </div>

        <Notice>{error}</Notice>
        {!list && !error && <Loading />}
        {list && list.length === 0 && <Empty title="No restaurants here yet">Try another cuisine or clear the veg filter.</Empty>}
        {list && <div className="grid">{list.map((r) => <RestaurantCard key={r.id} restaurant={r} />)}</div>}
      </section>
    </>
  );
}
