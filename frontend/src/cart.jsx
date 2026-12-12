import { createContext, useContext, useEffect, useMemo, useState } from 'react';

const KEY = 'plateful.cart';
const empty = { restaurantId: null, restaurantName: '', items: [] };

const CartContext = createContext(null);

function load() {
  try {
    return JSON.parse(localStorage.getItem(KEY)) || empty;
  } catch {
    return empty;
  }
}

export function CartProvider({ children }) {
  const [cart, setCart] = useState(load);

  useEffect(() => {
    try {
      localStorage.setItem(KEY, JSON.stringify(cart));
    } catch {
      /* storage can be unavailable in private mode; the cart just won't persist */
    }
  }, [cart]);

  // `reset` starts a fresh cart when the person switches restaurants.
  function add(restaurant, item, reset = false) {
    setCart((current) => {
      const base = reset || current.restaurantId !== restaurant.id ? { restaurantId: restaurant.id, restaurantName: restaurant.name, items: [] } : current;
      const existing = base.items.find((i) => i.id === item.id);
      const items = existing
        ? base.items.map((i) => (i.id === item.id ? { ...i, quantity: Math.min(20, i.quantity + 1) } : i))
        : [...base.items, { id: item.id, name: item.name, price: item.price, veg: item.veg, quantity: 1 }];
      return { ...base, items };
    });
  }

  function setQuantity(itemId, quantity) {
    setCart((current) => {
      const items = current.items.map((i) => (i.id === itemId ? { ...i, quantity } : i)).filter((i) => i.quantity > 0);
      return items.length ? { ...current, items } : empty;
    });
  }

  const clear = () => setCart(empty);

  const totals = useMemo(
    () => ({
      count: cart.items.reduce((n, i) => n + i.quantity, 0),
      subtotal: cart.items.reduce((n, i) => n + i.quantity * i.price, 0),
    }),
    [cart]
  );

  return <CartContext.Provider value={{ cart, ...totals, add, setQuantity, clear }}>{children}</CartContext.Provider>;
}

export const useCart = () => useContext(CartContext);
