import { useState } from 'react';
import { api } from '../../api.js';
import { useSession } from '../../App.jsx';
import { Card, Empty, Status, useLoad } from '../../components.jsx';
import { dateTime, money } from '../../format.js';

export default function Purchases() {
  const { customerId } = useSession();
  const purchases = useLoad(() => (customerId ? api.purchases(customerId, 50) : Promise.resolve([])), [customerId]);
  const [open, setOpen] = useState(null);

  return (
    <Card title="Purchase history" subtitle="Your last 50 baskets scanned with your loyalty card">
      <Status loading={purchases.loading} error={purchases.error}>
        {purchases.data?.length === 0 ? <Empty>No purchases yet.</Empty> : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>Date</th><th>Branch</th><th className="num">Items</th><th className="num">Total</th><th className="num">Points</th></tr>
              </thead>
              <tbody>
                {purchases.data?.map((p) => (
                  <PurchaseRow key={p.id} p={p} open={open === p.id} onToggle={() => setOpen(open === p.id ? null : p.id)} />
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Status>
    </Card>
  );
}

function PurchaseRow({ p, open, onToggle }) {
  return (
    <>
      <tr className="clickable" onClick={onToggle}>
        <td><span className={`chevron${open ? ' open' : ''}`} aria-hidden /> {dateTime(p.purchasedAt)}</td>
        <td>{p.branch}</td>
        <td className="num">{p.items.reduce((n, i) => n + i.quantity, 0)}</td>
        <td className="num">{money(p.totalAmount)}</td>
        <td className="num">+{p.pointsEarned}</td>
      </tr>
      {open && (
        <tr className="detail">
          <td colSpan={5}>
            <table className="inner">
              <tbody>
                {p.items.map((i) => (
                  <tr key={i.productId}>
                    <td>{i.productName}</td>
                    <td className="muted">{i.brandName}</td>
                    <td className="num">{i.quantity} × {money(i.unitPrice)}</td>
                    <td className="num">{money(i.lineTotal)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </td>
        </tr>
      )}
    </>
  );
}
