import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowRight, Eye, EyeOff, LockKeyhole, Mail, Phone, UserRound } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function RegisterPage() {
  const [form, setForm] = useState({ name: '', email: '', password: '', contact: '', role: 'USER' });
  const [error, setError] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const { register, loading } = useAuth();
  const navigate = useNavigate();

  const update = (field) => (event) => setForm((value) => ({ ...value, [field]: event.target.value }));
  const handleSubmit = async (event) => {
    event.preventDefault();
    setError('');
    const invalid = !form.name.trim() ? 'name' : !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim()) ? 'email' : !form.contact.trim() ? 'contact' : form.password.length < 6 ? 'password' : null;
    if (invalid) {
      setError(invalid === 'password' ? 'Use a password with at least 6 characters.' : invalid === 'email' ? 'Enter a valid email address.' : `Enter your ${invalid === 'name' ? 'full name' : 'contact number'}.`);
      event.currentTarget.querySelector(`[name="${invalid}"]`)?.focus();
      return;
    }
    const result = await register(form);
    if (result.success) navigate('/login', { state: { message: 'Account ready. Sign in to continue.' } });
    else setError(result.message || 'Account creation failed.');
  };

  return (
    <div className="auth-page auth-page--register">
      <div className="auth-visual auth-visual--coral">
        <div className="auth-orbit auth-orbit--one" /><div className="auth-orbit auth-orbit--two" />
        <div className="auth-visual-copy"><span>YOUR<br />PLUS ONE</span><p>Save the date.<br />We’ll save the seats.</p></div>
      </div>
      <div className="auth-panel animate-fade-up">
        <div className="auth-form-wrap">
          <span className="eyebrow">Join StageFront</span>
          <h1>Create your<br />nightlife passport.</h1>
          <p className="auth-intro">A fast path from discovery to confirmed seats.</p>
          <form className="auth-form" noValidate onSubmit={handleSubmit}>
            {error && <div className="form-alert" role="alert">{error}</div>}
            <fieldset className="account-role"><legend>I’m here to</legend>
              <label><input type="radio" name="account-role" value="USER" checked={form.role === 'USER'} onChange={update('role')} /><span>Book tickets</span></label>
              <label><input type="radio" name="account-role" value="ORGANIZER" checked={form.role === 'ORGANIZER'} onChange={update('role')} /><span>Organize events</span></label>
            </fieldset>
            <label>
              <span>
                Full name
              </span>
              <div className="input-wrap"><UserRound size={18} />
                <input name="name" value={form.name} onChange={update('name')} required autoComplete="name" placeholder="Your name" />
              </div>
            </label>
            <label><span>Email address</span><div className="input-wrap"><Mail size={18} /><input name="email" type="email" value={form.email} onChange={update('email')} required autoComplete="email" placeholder="you@example.com" /></div></label>
            <label><span>Contact number</span><div className="input-wrap"><Phone size={18} /><input name="contact" type="tel" value={form.contact} onChange={update('contact')} required autoComplete="tel" placeholder="Your phone number" /></div></label>
            <div><label htmlFor="register-password"><span>Password</span></label><div className="input-wrap"><LockKeyhole size={18} /><input id="register-password" name="password" type={showPassword ? 'text' : 'password'} value={form.password} onChange={update('password')} required minLength="6" autoComplete="new-password" placeholder="At least 6 characters" /><button type="button" className="icon-button" onClick={() => setShowPassword((value) => !value)} aria-label={showPassword ? 'Hide password' : 'Show password'}>{showPassword ? <EyeOff size={17} /> : <Eye size={17} />}</button></div></div>
            <button className="button button--dark button--wide" type="submit" disabled={loading}>{loading ? 'Creating account…' : <>Create account <ArrowRight size={18} /></>}</button>
          </form>
          <p className="auth-switch">Already have an account? <Link to="/login">Sign in</Link></p>
        </div>
      </div>
    </div>
  );
}
