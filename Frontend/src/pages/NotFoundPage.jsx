import { ArrowLeft } from 'lucide-react';
import { Link } from 'react-router-dom';

export default function NotFoundPage() {
  return (
    <div className="not-found page-wrap">
      <span>404</span><h1>This seat<br />doesn’t exist.</h1><p>The page may have moved, but the night is still young.</p>
      <Link to="/" className="button button--dark"><ArrowLeft size={17} /> Back home</Link>
    </div>
  );
}
