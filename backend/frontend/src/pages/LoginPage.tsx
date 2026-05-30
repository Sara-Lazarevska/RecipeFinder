import { FormEvent, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import ErrorBanner from '../components/ErrorBanner';
import LoadingState from '../components/LoadingState';
import { useAuth } from '../context/AuthContext';

export default function LoginPage() {
  const { login, token, isLoading } = useAuth();
  const navigate = useNavigate();
  const [username, setUsername] = useState('demo');
  const [password, setPassword] = useState('demo123');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (token) {
      navigate('/recipes', { replace: true });
    }
  }, [token, navigate]);

  if (isLoading) {
    return <LoadingState label="Loading session..." />;
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      await login({ username, password });
      navigate('/recipes');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Login failed');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="auth-page">
      <form className="auth-card" onSubmit={handleSubmit}>
        <h2>Sign in</h2>
        <p className="muted">Use one of the seeded users to test JWT login.</p>
        {error ? <ErrorBanner message={error} /> : null}
        <label>
          Username
          <input value={username} onChange={(e) => setUsername(e.target.value)} />
        </label>
        <label>
          Password
          <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} />
        </label>
        <button className="primary-button" disabled={submitting} type="submit">
          {submitting ? 'Signing in...' : 'Login'}
        </button>
      </form>
    </div>
  );
}
