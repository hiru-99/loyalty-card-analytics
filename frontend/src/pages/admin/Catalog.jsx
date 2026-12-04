import { useState } from 'react';
import { api, errorMessage } from '../../api.js';
import { Card, Status, useLoad } from '../../components.jsx';
import { money } from '../../format.js';

const EMPTY = { sku: '', name: '', brandId: '', categoryId: '', price: '' };

export default function Catalog() {
  const products = useLoad(() => api.products(), []);
  const lookups = useLoad(() => Promise.all([api.brands(), api.categories()])
    .then(([brands, categories]) => ({ brands, categories })), []);
  const [form, setForm] = useState(EMPTY);
  const [msg, setMsg] = useState(null);

  const set = (k) => (e) => setForm((f) => ({ ...f, [k]: e.target.value }));

  const run = async (fn, okText) => {
    setMsg(null);
    try {
      await fn();
      setMsg({ ok: true, text: okText });
      products.reload();
      lookups.reload();
      return true;
    } catch (e) {
      setMsg({ ok: false, text: errorMessage(e) });
      return false;
    }
  };

  const addProduct = async (e) => {
    e.preventDefault();
    const ok = await run(() => api.createProduct({
      ...form, brandId: Number(form.brandId), categoryId: Number(form.categoryId), price: Number(form.price),
    }), `Added ${form.name}`);
    if (ok) setForm(EMPTY);
  };

  const addNamed = (kind) => {
    const name = window.prompt(`New ${kind} name`);
    if (!name?.trim()) return;
    run(() => (kind === 'brand' ? api.createBrand(name) : api.createCategory(name)), `Added ${kind} ${name}`);
  };

  return (
    <div className="grid-2 wide-right">
      <Card title="Add product" actions={
        <div className="btn-group">
          <button className="btn ghost" onClick={() => addNamed('brand')}>+ Brand</button>
          <button className="btn ghost" onClick={() => addNamed('category')}>+ Category</button>
        </div>}>
        <form className="form" onSubmit={addProduct}>
          <div className="form-row">
            <label className="field"><span>SKU</span><input required value={form.sku} onChange={set('sku')} /></label>
            <label className="field"><span>Price (Rs.)</span>
              <input required type="number" min="0.01" step="0.01" value={form.price} onChange={set('price')} /></label>
          </div>
          <label className="field"><span>Name</span><input required value={form.name} onChange={set('name')} /></label>
          <div className="form-row">
            <label className="field grow"><span>Brand</span>
              <select required value={form.brandId} onChange={set('brandId')}>
                <option value="">Select…</option>
                {lookups.data?.brands.map((b) => <option key={b.id} value={b.id}>{b.name}</option>)}
              </select></label>
            <label className="field grow"><span>Category</span>
              <select required value={form.categoryId} onChange={set('categoryId')}>
                <option value="">Select…</option>
                {lookups.data?.categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
              </select></label>
          </div>
          <button className="btn wide">Add product</button>
          {msg && <div className={`alert ${msg.ok ? 'ok' : 'error'}`}>{msg.text}</div>}
        </form>
      </Card>

      <Card title="Products">
        <Status loading={products.loading} error={products.error}>
          <div className="table-wrap">
            <table>
              <thead><tr><th>SKU</th><th>Name</th><th>Brand</th><th>Category</th><th className="num">Price</th></tr></thead>
              <tbody>
                {products.data?.map((p) => (
                  <tr key={p.id}>
                    <td className="muted small">{p.sku}</td>
                    <td>{p.name}</td>
                    <td>{p.brand.name}</td>
                    <td>{p.category.name}</td>
                    <td className="num">{money(p.price)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </Status>
      </Card>
    </div>
  );
}
