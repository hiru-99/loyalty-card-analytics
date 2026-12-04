import axios from 'axios';

const http = axios.create({ baseURL: '/api' });
const data = (p) => p.then((r) => r.data);

/** Pulls the human-readable message out of a Spring ProblemDetail error. */
export const errorMessage = (e) => e?.response?.data?.detail || e?.message || 'Something went wrong';

export const api = {
  // customers & cards
  customers: () => data(http.get('/customers')),
  customer: (id) => data(http.get(`/customers/${id}`)),
  registerCustomer: (body) => data(http.post('/customers', body)),
  cardLookup: (cardNumber) => data(http.get(`/cards/${encodeURIComponent(cardNumber)}`)),

  // customer views
  insights: (id) => data(http.get(`/customers/${id}/insights`)),
  purchases: (id, limit = 30) => data(http.get(`/customers/${id}/purchases`, { params: { limit } })),
  offers: (id) => data(http.get(`/customers/${id}/offers`)),
  notifications: (id) => data(http.get(`/customers/${id}/notifications`)),
  unreadCount: (id) => data(http.get(`/customers/${id}/notifications/unread-count`)),
  markRead: (notificationId) => data(http.patch(`/notifications/${notificationId}/read`)),
  markAllRead: (id) => data(http.patch(`/customers/${id}/notifications/read-all`)),

  // catalog
  products: () => data(http.get('/products')),
  createProduct: (body) => data(http.post('/products', body)),
  brands: () => data(http.get('/brands')),
  createBrand: (name) => data(http.post('/brands', { name })),
  categories: () => data(http.get('/categories')),
  createCategory: (name) => data(http.post('/categories', { name })),

  // POS
  checkout: (body) => data(http.post('/purchases', body)),

  // promotions
  promotions: () => data(http.get('/promotions')),
  createPromotion: (body) => data(http.post('/promotions', body)),
  notifyPromotion: (id) => data(http.post(`/promotions/${id}/notify`)),

  // admin
  storeInsights: () => data(http.get('/admin/insights')),
  recompute: () => data(http.post('/admin/recompute')),
};
