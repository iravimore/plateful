import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth.jsx';
import { Notice } from '../ui.jsx';
import { homeFor } from '../utils.js';

export default function Register() {
  const { register } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({ name: '', email: '', phone: '', password: '', role: 'CUSTOMER' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const set = (key) => (e) => setForm({ ...form, [key]: e.target.value });

  async function submit(e) {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      const user = await register({ ...form, phone: form.phone || null });
      navigate(homeFor(user.role), { replace: true });
    } catch (err) {
      setError(err.message);
      setBusy(false);
    }
  }

  return (
    <section className="auth-card">
      <h1 className="page-title">Create your account</h1>
      <div className="radio-row">
        {[['CUSTOMER', 'I want to order food'], ['DELIVERY', 'I want to deliver']].map(([key, label]) => (
          <label key={key} className={`radio ${form.role === key ? 'active' : ''}`}>
            <input type="radio" name="role" checked={form.role === key} onChange={() => setForm({ ...form, role: key })} />
            {label}
          </label>
        ))}
      </div>
      <form onSubmit={submit} className="stack">
        <label>Full name
          <input required autoComplete="name" value={form.name} onChange={set('name')} />
        </label>
        <label>Email
          <input type="email" required autoComplete="email" value={form.email} onChange={set('email')} />
        </label>
        <label>Mobile number
          <input inputMode="numeric" pattern="\d{10}" maxLength={10} required autoComplete="tel" value={form.phone}
            onChange={(e) => setForm({ ...form, phone: e.target.value.replace(/\D/g, '') })} />
        </label>
        <label>Password
          <input type="password" required minLength={6} maxLength={60} autoComplete="new-password" value={form.password} onChange={set('password')} />
        </label>
        <Notice>{error}</Notice>
        <button className="btn btn-wide" disabled={busy}>{busy ? 'Creating account…' : 'Create account'}</button>
      </form>
      <p className="muted center">Already registered? <Link to="/login">Sign in</Link></p>
    </section>
  );
}
