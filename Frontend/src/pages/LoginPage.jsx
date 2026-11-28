import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { ArrowRight, Eye, EyeOff, LockKeyhole, Mail } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { loginDestination } from '../utils/roles';

export default function LoginPage() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const { login, loading } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const requestedUrl = location.state?.returnUrl;

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError('');
    if (!email.trim() || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim()) || !password) {
      setError('Enter a valid email address and your password.');
      event.currentTarget.querySelector(!email.trim() || !email.includes('@') ? 'input[type="email"]' : 'input[name="password"]')?.focus();
      return;
    }
    const result = await login(email, password);
    if (result.success) navigate(loginDestination(result.user, requestedUrl), { replace: true });
    else setError(result.message || 'Sign in failed.');
  };

  return (
    <div className="auth-page">
      <div className="auth-visual">
        <div className="auth-orbit auth-orbit--one" /><div className="auth-orbit auth-orbit--two" />
        <div className="auth-visual-copy"><span>STAGE<br />FRONT</span><p>One account.<br />Every good night.</p></div>
      </div>
      <div className="auth-panel animate-fade-up">
        <div className="auth-form-wrap">
          <span className="eyebrow">Welcome back</span>
          <h1>Your next<br />night starts here.</h1>
          <p className="auth-intro">Sign in to book tickets or manage events. We’ll open the right space for your account.</p>
          {location.state?.message && <p role="status">{location.state.message}</p>}
          <form className="auth-form" noValidate onSubmit={handleSubmit}>
            {error && <div className="form-alert" role="alert">{error}</div>}
            <label><span>Email address</span><div className="input-wrap"><Mail size={18} /><input type="email" value={email} onChange={(event) => setEmail(event.target.value)} required autoComplete="email" /></div></label>
            <div><label htmlFor="login-password"><span>Password</span></label><div className="input-wrap"><LockKeyhole size={18} /><input id="login-password" name="password" type={showPassword ? 'text' : 'password'} value={password} onChange={(event) => setPassword(event.target.value)} required minLength="4" autoComplete="current-password" /><button type="button" className="icon-button" onClick={() => setShowPassword((value) => !value)} aria-label={showPassword ? 'Hide password' : 'Show password'}>{showPassword ? <EyeOff size={17} /> : <Eye size={17} />}</button></div></div>
            <button className="button button--dark button--wide" type="submit" disabled={loading}>{loading ? 'Signing in…' : <>Continue <ArrowRight size={18} /></>}</button>
          </form>
          <p className="auth-switch">New to StageFront? <Link to="/register">Create an account</Link></p>
        </div>
      </div>
    </div>
  );
}
