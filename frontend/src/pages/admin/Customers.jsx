import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { api, errorMessage } from '../../api.js';
import { useSession } from '../../App.jsx';
import { Card } from '../../components.jsx';
import { date } from '../../format.js';

const EMPTY = { firstName: '', lastName: '', email: '', phone: '', emailOptIn: true };

export default function Customers() {
  const { customers, reloadCustomers, setCustomerId } = useSession();
  const [form, setForm] = useState(EMPTY);
  const [msg, setMsg] = useState(null);
  const navigate = useNavigate();

  const set = (k) => (e) =>
    setForm((f) => ({ ...f, [k]: e.target.type === 'checkbox' ? e.target.checked : e.target.value }));

  const submit = async (e) => {
    e.preventDefault();
    setMsg(null);
    try {
      const c = await api.registerCustomer(form);
      setMsg({ ok: true, text: `Registered ${c.fullName} — card ${c.cardNumber}` });
      setForm(EMPTY);
      reloadCustomers();
    } catch (err) {
      setMsg({ ok: false, text: errorMessage(err) });
    }
  };

  const viewAs = (id) => {
    setCustomerId(id);
    navigate('/me');
  };

  return (
    <div className="grid-2 wide-right">
      <Card title="Register member" subtitle="A new loyalty card is issued automatically">
        <form className="form" onSubmit={submit}>
          <div className="form-row">
            <label className="field grow"><span>First name</span><input required value={form.firstName} onChange={set('firstName')} /></label>
            <label className="field grow"><span>Last name</span><input required value={form.lastName} onChange={set('lastName')} /></label>
          </div>
          <label className="field"><span>Email</span><input required type="email" value={form.email} onChange={set('email')} /></label>
          <label className="field"><span>Phone</span><input value={form.phone} onChange={set('phone')} /></label>
          <label className="check">
            <input type="checkbox" checked={form.emailOptIn} onChange={set('emailOptIn')} /> Send offers by email
          </label>
          <button className="btn wide">Register & issue card</button>
          {msg && <div className={`alert ${msg.ok ? 'ok' : 'error'}`}>{msg.text}</div>}
        </form>
      </Card>

      <Card title={`Members (${customers.length})`}>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Name</th><th>Card</th><th className="num">Points</th><th>Email offers</th><th>Joined</th><th /></tr></thead>
            <tbody>
              {customers.map((c) => (
                <tr key={c.id}>
                  <td>{c.fullName}<div className="muted small">{c.email}</div></td>
                  <td className="small">{c.cardNumber}</td>
                  <td className="num">{c.pointsBalance.toLocaleString()}</td>
                  <td>{c.emailOptIn ? 'Yes' : 'No'}</td>
                  <td className="small">{date(c.createdAt)}</td>
                  <td><button className="link" onClick={() => viewAs(c.id)}>view as</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Card>
    </div>
  );
}
