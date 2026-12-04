import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { NavLink, Navigate, Route, Routes, useLocation, useNavigate } from 'react-router-dom';
import { api } from './api.js';
import Dashboard from './pages/customer/Dashboard.jsx';
import Purchases from './pages/customer/Purchases.jsx';
import Offers from './pages/customer/Offers.jsx';
import Notifications from './pages/customer/Notifications.jsx';
import StoreInsights from './pages/admin/StoreInsights.jsx';
import Pos from './pages/admin/Pos.jsx';
import Promotions from './pages/admin/Promotions.jsx';
import Catalog from './pages/admin/Catalog.jsx';
import Customers from './pages/admin/Customers.jsx';

const SessionContext = createContext(null);
export const useSession = () => useContext(SessionContext);

const STORAGE_KEY = 'loyalty.customerId';

function readStoredCustomer() {
  try {
    return Number(localStorage.getItem(STORAGE_KEY)) || null;
  } catch {
    return null;
  }
}

export default function App() {
  const [customers, setCustomers] = useState([]);
  const [customerId, setCustomerIdState] = useState(readStoredCustomer);
  const [unread, setUnread] = useState(0);
  const [loadError, setLoadError] = useState(null);
  const location = useLocation();
  const navigate = useNavigate();
  const isAdmin = location.pathname.startsWith('/admin');

  const reloadCustomers = useCallback(() => {
    return api.customers()
      .then((list) => {
        setCustomers(list);
        setLoadError(null);
        setCustomerIdState((current) =>
          current && list.some((c) => c.id === current) ? current : list[0]?.id ?? null);
      })
      .catch(() => setLoadError('Cannot reach the API. Is the Spring Boot backend running on port 8080?'));
  }, []);

  useEffect(() => { reloadCustomers(); }, [reloadCustomers]);

  const setCustomerId = (id) => {
    setCustomerIdState(id);
    try { localStorage.setItem(STORAGE_KEY, String(id)); } catch { /* ignore */ }
  };

  const refreshUnread = useCallback(() => {
    if (!customerId) return;
    api.unreadCount(customerId).then((r) => setUnread(r.count)).catch(() => {});
  }, [customerId]);

  useEffect(() => {
    refreshUnread();
    const t = setInterval(refreshUnread, 15000);
    return () => clearInterval(t);
  }, [refreshUnread]);

  const customer = customers.find((c) => c.id === customerId);
  const session = { customers, customer, customerId, setCustomerId, unread, refreshUnread, reloadCustomers };

  return (
    <SessionContext.Provider value={session}>
      <header className="topbar">
        <div className="brand">
          <span className="brand-mark">LR</span> Loyalty Rewards
        </div>
        <div className="mode-switch" role="tablist">
          <button className={!isAdmin ? 'active' : ''} onClick={() => navigate('/me')}>Customer</button>
          <button className={isAdmin ? 'active' : ''} onClick={() => navigate('/admin')}>Store admin</button>
        </div>
        {!isAdmin && customers.length > 0 && (
          <label className="who">
            <span>Signed in as</span>
            <select value={customerId ?? ''} onChange={(e) => setCustomerId(Number(e.target.value))}>
              {customers.map((c) => (
                <option key={c.id} value={c.id}>{c.fullName}</option>
              ))}
            </select>
          </label>
        )}
      </header>

      <nav className="tabs">
        {isAdmin ? (
          <>
            <NavLink end to="/admin">Insights</NavLink>
            <NavLink to="/admin/pos">POS checkout</NavLink>
            <NavLink to="/admin/promotions">Promotions</NavLink>
            <NavLink to="/admin/products">Products</NavLink>
            <NavLink to="/admin/customers">Customers</NavLink>
          </>
        ) : (
          <>
            <NavLink end to="/me">My dashboard</NavLink>
            <NavLink to="/me/offers">Offers for me</NavLink>
            <NavLink to="/me/purchases">Purchases</NavLink>
            <NavLink to="/me/notifications">
              Notifications {unread > 0 && <span className="badge">{unread}</span>}
            </NavLink>
          </>
        )}
      </nav>

      <main className="page">
        {loadError && <div className="alert error">{loadError}</div>}
        <Routes>
          <Route path="/" element={<Navigate to="/me" replace />} />
          <Route path="/me" element={<Dashboard />} />
          <Route path="/me/offers" element={<Offers />} />
          <Route path="/me/purchases" element={<Purchases />} />
          <Route path="/me/notifications" element={<Notifications />} />
          <Route path="/admin" element={<StoreInsights />} />
          <Route path="/admin/pos" element={<Pos />} />
          <Route path="/admin/promotions" element={<Promotions />} />
          <Route path="/admin/products" element={<Catalog />} />
          <Route path="/admin/customers" element={<Customers />} />
          <Route path="*" element={<Navigate to="/me" replace />} />
        </Routes>
      </main>
    </SessionContext.Provider>
  );
}
