import { useState } from 'react';
import { api, errorMessage } from '../../api.js';
import { Card, Empty, Status, useLoad } from '../../components.jsx';
import { date } from '../../format.js';

// yyyy-MM-dd in the browser's local time zone (toISOString alone would use UTC).
const localIso = (d) => new Date(d.getTime() - d.getTimezoneOffset() * 60_000).toISOString().slice(0, 10);
const today = () => localIso(new Date());
const plusDays = (n) => localIso(new Date(Date.now() + n * 86_400_000));

const EMPTY = {
  title: '', description: '', discountType: 'PERCENTAGE', discountValue: 10,
  targetType: 'BRAND', targetId: '', startDate: today(), endDate: plusDays(14),
};

export default function Promotions() {
  const promotions = useLoad(() => api.promotions(), []);
  const options = useLoad(
    () => Promise.all([api.products(), api.brands(), api.categories()])
      .then(([products, brands, categories]) => ({ PRODUCT: products, BRAND: brands, CATEGORY: categories })),
    []);
  const [form, setForm] = useState(EMPTY);
  const [msg, setMsg] = useState(null);
  const [busy, setBusy] = useState(false);

  const set = (k) => (e) => setForm((f) => ({ ...f, [k]: e.target.value, ...(k === 'targetType' ? { targetId: '' } : {}) }));

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setMsg(null);
    try {
      const p = await api.createPromotion({
        ...form, discountValue: Number(form.discountValue), targetId: Number(form.targetId),
        description: form.description || null,
      });
      setMsg({ ok: true, text: `"${p.title}" created. ${p.active ? 'Matching customers are being notified now.' : 'Customers will be notified when it starts.'}` });
      setForm(EMPTY);
      // Notifications are created asynchronously — refresh counts shortly after.
      setTimeout(promotions.reload, 1500);
    } catch (err) {
      setMsg({ ok: false, text: errorMessage(err) });
    } finally {
      setBusy(false);
    }
  };

  const notifyNow = async (id) => {
    const r = await api.notifyPromotion(id);
    setMsg({ ok: true, text: `${r.notified} new customers notified.` });
    promotions.reload();
  };

  const targets = options.data?.[form.targetType] ?? [];

  return (
    <div className="grid-2 wide-right">
      <Card title="New promotion" subtitle="Customers who frequently buy the target are notified in-app and by email">
        <form onSubmit={submit} className="form">
          <label className="field"><span>Title</span>
            <input required maxLength={150} value={form.title} onChange={set('title')} placeholder="e.g. Anchor Month" /></label>
          <label className="field"><span>Description</span>
            <textarea maxLength={500} rows={2} value={form.description} onChange={set('description')} /></label>
          <div className="form-row">
            <label className="field"><span>Discount</span>
              <select value={form.discountType} onChange={set('discountType')}>
                <option value="PERCENTAGE">Percentage (%)</option>
                <option value="FIXED_AMOUNT">Fixed amount (Rs.)</option>
              </select></label>
            <label className="field"><span>Value</span>
              <input type="number" required min="0.01" step="0.01" value={form.discountValue} onChange={set('discountValue')} /></label>
          </div>
          <div className="form-row">
            <label className="field"><span>Applies to</span>
              <select value={form.targetType} onChange={set('targetType')}>
                <option value="PRODUCT">Product</option>
                <option value="BRAND">Brand</option>
                <option value="CATEGORY">Category</option>
              </select></label>
            <label className="field grow"><span>{form.targetType.toLowerCase()}</span>
              <select required value={form.targetId} onChange={set('targetId')}>
                <option value="">Select…</option>
                {targets.map((t) => <option key={t.id} value={t.id}>{t.name}</option>)}
              </select></label>
          </div>
          <div className="form-row">
            <label className="field"><span>Starts</span>
              <input type="date" required value={form.startDate} onChange={set('startDate')} /></label>
            <label className="field"><span>Ends</span>
              <input type="date" required value={form.endDate} onChange={set('endDate')} /></label>
          </div>
          <button className="btn wide" disabled={busy}>{busy ? 'Saving…' : 'Create & notify'}</button>
          {msg && <div className={`alert ${msg.ok ? 'ok' : 'error'}`}>{msg.text}</div>}
        </form>
      </Card>

      <Card title="Promotions">
        <Status loading={promotions.loading} error={promotions.error}>
          {promotions.data?.length === 0 ? <Empty>No promotions yet.</Empty> : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr><th>Promotion</th><th>Target</th><th>Dates</th><th className="num">Notified</th><th /></tr>
                </thead>
                <tbody>
                  {promotions.data?.map((p) => (
                    <tr key={p.id}>
                      <td><b>{p.title}</b><div className="muted small">{p.discountLabel}</div></td>
                      <td>{p.targetName}<div className="muted small">{p.targetType.toLowerCase()}</div></td>
                      <td className="small">
                        {date(p.startDate)} – {date(p.endDate)}{' '}
                        {p.active ? <span className="chip accent">active</span>
                          : new Date(p.startDate) > new Date() ? <span className="chip">upcoming</span>
                            : <span className="chip">ended</span>}
                      </td>
                      <td className="num">{p.notifiedCustomers}</td>
                      <td>{p.active && <button className="link" onClick={() => notifyNow(p.id)}>re-match</button>}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Status>
      </Card>
    </div>
  );
}
