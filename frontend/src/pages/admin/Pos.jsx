import { useMemo, useState } from 'react';
import { api, errorMessage } from '../../api.js';
import { useSession } from '../../App.jsx';
import { Card, Empty, useLoad } from '../../components.jsx';
import { money } from '../../format.js';

const BRANCHES = ['Colombo 07', 'Nugegoda', 'Rajagiriya', 'Kandy City Centre', 'Galle'];

/** Simulated checkout: scan a loyalty card, add items, pay. Generates the data the analytics use. */
export default function Pos() {
  const { customers, reloadCustomers, refreshUnread } = useSession();
  const products = useLoad(() => api.products(), []);
  const [cardNumber, setCardNumber] = useState('');
  const [member, setMember] = useState(null);
  const [branch, setBranch] = useState(BRANCHES[0]);
  const [productId, setProductId] = useState('');
  const [qty, setQty] = useState(1);
  const [basket, setBasket] = useState([]);
  const [receipt, setReceipt] = useState(null);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  const byId = useMemo(() => new Map((products.data ?? []).map((p) => [p.id, p])), [products.data]);
  const total = basket.reduce((s, i) => s + byId.get(i.productId).price * i.quantity, 0);

  const lookup = async () => {
    setError(null);
    setMember(null);
    try {
      setMember(await api.cardLookup(cardNumber.trim()));
    } catch (e) {
      setError(errorMessage(e));
    }
  };

  const add = () => {
    const id = Number(productId);
    if (!id || qty < 1) return;
    setBasket((b) => {
      const existing = b.find((i) => i.productId === id);
      return existing
        ? b.map((i) => (i.productId === id ? { ...i, quantity: i.quantity + qty } : i))
        : [...b, { productId: id, quantity: qty }];
    });
    setQty(1);
  };

  const checkout = async () => {
    setBusy(true);
    setError(null);
    try {
      const r = await api.checkout({ cardNumber: member.cardNumber, branch, items: basket });
      setReceipt(r);
      setBasket([]);
      setMember((m) => ({ ...m, pointsBalance: r.pointsBalance }));
      reloadCustomers();
      setTimeout(refreshUnread, 1500); // new notifications are created asynchronously
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="grid-2 pos">
      <Card title="1. Scan loyalty card">
        <div className="form-row">
          <input
            list="cards" placeholder="Card number e.g. LC0123456789" value={cardNumber}
            onChange={(e) => setCardNumber(e.target.value)} onKeyDown={(e) => e.key === 'Enter' && lookup()} />
          <datalist id="cards">
            {customers.map((c) => <option key={c.id} value={c.cardNumber}>{c.fullName}</option>)}
          </datalist>
          <button className="btn" onClick={lookup} disabled={!cardNumber.trim()}>Look up</button>
        </div>
        {member && (
          <div className="member">
            <b>{member.fullName}</b> · {member.cardNumber} · {member.pointsBalance.toLocaleString()} pts
          </div>
        )}
        <label className="field">
          <span>Branch</span>
          <select value={branch} onChange={(e) => setBranch(e.target.value)}>
            {BRANCHES.map((b) => <option key={b}>{b}</option>)}
          </select>
        </label>

        <h3 className="section">2. Add items</h3>
        <div className="form-row">
          <select value={productId} onChange={(e) => setProductId(e.target.value)} disabled={!member}>
            <option value="">Select product…</option>
            {products.data?.map((p) => (
              <option key={p.id} value={p.id}>{p.name} — {money(p.price)}</option>
            ))}
          </select>
          <input type="number" min="1" value={qty} onChange={(e) => setQty(Number(e.target.value))}
                 className="qty" disabled={!member} />
          <button className="btn" onClick={add} disabled={!member || !productId}>Add</button>
        </div>
        {error && <div className="alert error">{error}</div>}
      </Card>

      <Card title="Basket">
        {basket.length === 0 ? <Empty>{receipt ? 'Ready for the next customer.' : 'Basket is empty.'}</Empty> : (
          <>
            <table>
              <tbody>
                {basket.map((i) => {
                  const p = byId.get(i.productId);
                  return (
                    <tr key={i.productId}>
                      <td>{p.name}</td>
                      <td className="num">{i.quantity} × {money(p.price)}</td>
                      <td className="num">{money(p.price * i.quantity)}</td>
                      <td>
                        <button className="link" onClick={() => setBasket((b) => b.filter((x) => x.productId !== i.productId))}>
                          remove
                        </button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
            <div className="total">Total <b>{money(total)}</b> <span className="muted small">(+{Math.floor(total / 100)} pts)</span></div>
            <button className="btn wide" onClick={checkout} disabled={busy}>{busy ? 'Processing…' : 'Checkout'}</button>
          </>
        )}
        {receipt && (
          <div className="alert ok">
            Purchase #{receipt.id} for {receipt.customerName}: {money(receipt.totalAmount)}, earned{' '}
            {receipt.pointsEarned} points (balance {receipt.pointsBalance.toLocaleString()}). Buying profile updated.
          </div>
        )}
      </Card>
    </div>
  );
}
