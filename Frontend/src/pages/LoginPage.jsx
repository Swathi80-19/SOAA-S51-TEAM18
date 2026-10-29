import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { ArrowRight, LockKeyhole, Mail } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function LoginPage() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const { login, loading } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const requestedUrl = location.state?.returnUrl;
  const returnUrl = requestedUrl?.startsWith('/') && !requestedUrl.startsWith('//') ? requestedUrl : '/';

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError('');
    const result = await login(email, password);
    if (result.success) navigate(returnUrl, { replace: true });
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
          <h1>Let’s find<br />your tickets.</h1>
          <p className="auth-intro">Sign in to hold seats and keep your booking journey together.</p>
          {location.state?.message && <p role="status">{location.state.message}</p>}
          <form className="auth-form" onSubmit={handleSubmit}>
            {error && <div className="form-alert" role="alert">{error}</div>}
            <label><span>Email address</span><div className="input-wrap"><Mail size={18} /><input type="email" value={email} onChange={(event) => setEmail(event.target.value)} required autoComplete="email" /></div></label>
            <label><span>Password</span><div className="input-wrap"><LockKeyhole size={18} /><input type="password" value={password} onChange={(event) => setPassword(event.target.value)} required minLength="4" autoComplete="current-password" /></div></label>
            <button className="button button--dark button--wide" type="submit" disabled={loading}>{loading ? 'Signing in…' : <>Continue <ArrowRight size={18} /></>}</button>
          </form>
          <p className="auth-switch">New to StageFront? <Link to="/register">Create an account</Link></p>
        </div>
      </div>
    </div>
  );
}
