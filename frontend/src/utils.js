export const money = (n) => '\u20B9' + Number(n || 0).toLocaleString('en-IN');

// Same rule the order service uses: 5% of the food total, rounded to the nearest rupee.
export const taxFor = (subtotal) => Math.floor((subtotal * 5 + 50) / 100);

export const STATUS = {
  PLACED: { label: 'Order placed', tone: 'info' },
  ACCEPTED: { label: 'Accepted', tone: 'info' },
  PREPARING: { label: 'Preparing', tone: 'warn' },
  READY_FOR_PICKUP: { label: 'Ready for pickup', tone: 'warn' },
  PICKED_UP: { label: 'On the way', tone: 'warn' },
  DELIVERED: { label: 'Delivered', tone: 'good' },
  CANCELLED: { label: 'Cancelled', tone: 'bad' },
  REJECTED: { label: 'Declined by restaurant', tone: 'bad' },
};

export const FLOW = ['PLACED', 'ACCEPTED', 'PREPARING', 'READY_FOR_PICKUP', 'PICKED_UP', 'DELIVERED'];

export const isFinal = (status) => ['DELIVERED', 'CANCELLED', 'REJECTED'].includes(status);

export const PAYMENT_STATUS = {
  PENDING: 'Pay on delivery',
  PAID: 'Paid online',
  COLLECTED: 'Cash collected',
  REFUND_PENDING: 'Refund in progress',
  REFUNDED: 'Refunded',
  CANCELLED: 'Cancelled',
};

export const PAYMENT_METHOD = { COD: 'Cash on delivery', UPI: 'UPI', CARD: 'Card' };

export function formatDate(iso) {
  if (!iso) return '';
  return new Date(iso).toLocaleString('en-IN', { day: 'numeric', month: 'short', hour: 'numeric', minute: '2-digit' });
}

export function formatTime(iso) {
  if (!iso) return '';
  return new Date(iso).toLocaleTimeString('en-IN', { hour: 'numeric', minute: '2-digit' });
}

export const homeFor = (role) =>
  ({ CUSTOMER: '/', RESTAURANT: '/restaurant', DELIVERY: '/delivery', ADMIN: '/admin' })[role] || '/';
