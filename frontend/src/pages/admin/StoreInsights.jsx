import { useState } from 'react';
import { api, errorMessage } from '../../api.js';
import { Card, Stat, Status, useLoad } from '../../components.jsx';
import { RankChart } from '../../charts.jsx';
import { money } from '../../format.js';

export default function StoreInsights() {
  const insights = useLoad(() => api.storeInsights(), []);
  const [busy, setBusy] = useState(false);
  const [msg, setMsg] = useState(null);

  const recompute = async () => {
    setBusy(true);
    setMsg(null);
    try {
      const r = await api.recompute();
      setMsg({ ok: true, text: `Rebuilt ${r.customersProfiled} buying profiles · ${r.notificationsCreated} new notifications sent` });
      insights.reload();
    } catch (e) {
      setMsg({ ok: false, text: errorMessage(e) });
    } finally {
      setBusy(false);
    }
  };

  const d = insights.data;
  return (
    <Status loading={insights.loading} error={insights.error}>
      {d && (
        <>
          <div className="row-between">
            <h1>Store insights <span className="muted small">last {d.windowDays} days</span></h1>
            <button className="btn" disabled={busy} onClick={recompute}>
              {busy ? 'Running…' : 'Rebuild profiles & notify'}
            </button>
          </div>
          {msg && <div className={`alert ${msg.ok ? 'ok' : 'error'}`}>{msg.text}</div>}

          <div className="stats">
            <Stat label="Loyalty members" value={d.customers} />
            <Stat label="Card purchases" value={d.purchases.toLocaleString()} />
            <Stat label="Revenue" value={money(d.revenue)} />
            <Stat label="Avg basket" value={money(d.purchases ? d.revenue / d.purchases : 0)} />
          </div>

          <div className="grid-2">
            <Card title="Top brands" subtitle="By revenue">
              <RankChart data={d.topBrands} labelKey="name" valueKey="revenue" />
            </Card>
            <Card title="Categories" subtitle="By revenue">
              <RankChart data={d.categories} labelKey="name" valueKey="revenue" />
            </Card>
          </div>

          <Card title="Best-selling products" subtitle="By units sold">
            <div className="table-wrap">
              <table>
                <thead>
                  <tr><th>Product</th><th className="num">Units</th><th className="num">Revenue</th><th className="num">Customers</th></tr>
                </thead>
                <tbody>
                  {d.topProducts.map((p) => (
                    <tr key={p.id}>
                      <td>{p.name}</td>
                      <td className="num">{p.quantity}</td>
                      <td className="num">{money(p.revenue)}</td>
                      <td className="num">{p.customers}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </Card>
        </>
      )}
    </Status>
  );
}
