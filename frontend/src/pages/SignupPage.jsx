import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { UserPlus } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { neonAuthClient, neonAuthEnabled } from '../lib/neonAuth';

export default function SignupPage() {
  const { signup } = useAuth();
  const navigate = useNavigate();
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await signup(name, email, password);
      navigate('/matches/demo');
    } catch (err) {
      setError(err.response?.data?.message || 'Signup failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="max-w-md mx-auto mt-10 kb-card-elevated p-6 sm:p-8">
      <h1 className="text-xl font-black text-white mb-1">Join Krikbuzz Live</h1>
      <p className="text-xs text-slate-400 mb-6">Create your fan profile to compete in live over predictions.</p>

      {error && (
        <div className="mb-4 p-3 rounded bg-rose-500/15 border border-rose-500/40 text-xs text-rose-300">
          {error}
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-4">
        <div>
          <label className="block text-xs font-semibold text-slate-300 mb-1.5">Display Name</label>
          <input
            type="text"
            required
            minLength={2}
            value={name}
            onChange={(e) => setName(e.target.value)}
            placeholder="Virat Fan"
            className="kb-input"
          />
        </div>
        <div>
          <label className="block text-xs font-semibold text-slate-300 mb-1.5">Email</label>
          <input
            type="email"
            required
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="fan@example.com"
            className="kb-input"
          />
        </div>
        <div>
          <label className="block text-xs font-semibold text-slate-300 mb-1.5">Password (min 6 chars)</label>
          <input
            type="password"
            required
            minLength={6}
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            placeholder="••••••••"
            className="kb-input"
          />
        </div>
        <button type="submit" disabled={loading} className="kb-btn-primary w-full py-2.5">
          <UserPlus className="w-4 h-4" />
          {loading ? 'Creating account...' : 'Create Account'}
        </button>
      </form>

      <div className="mt-5 text-center text-xs text-slate-400">
        Already have an account?{' '}
        <Link to="/login" className="text-limepulse-400 font-semibold hover:underline">
          Sign In
        </Link>
      </div>

      {neonAuthEnabled && (
        <div className="space-y-3 mt-5">
          <div className="relative flex items-center justify-center">
            <div className="border-t border-stadium-800 w-full" />
            <span className="bg-stadium-900 px-3 text-[11px] uppercase tracking-wider text-slate-500">or</span>
            <div className="border-t border-stadium-800 w-full" />
          </div>
          <button
            type="button"
            disabled={loading}
            onClick={() =>
              neonAuthClient?.signIn.social({
                provider: 'google',
                callbackURL: `${window.location.origin}/login?provider=google`,
              })
            }
            className="w-full py-2.5 px-4 rounded-lg border border-stadium-700 bg-stadium-950 hover:bg-stadium-800 text-xs font-bold text-white transition flex items-center justify-center gap-2.5 disabled:opacity-50"
          >
            <svg className="w-4 h-4" viewBox="0 0 24 24" aria-hidden="true">
              <path fill="#EA4335" d="M12 10.2v3.9h5.4c-.2 1.3-1.5 3.9-5.4 3.9-3.3 0-6-2.7-6-6s2.7-6 6-6c1.9 0 3.1.8 3.8 1.5l2.6-2.5C16.7 3.5 14.6 2.5 12 2.5 6.8 2.5 2.5 6.8 2.5 12s4.3 9.5 9.5 9.5c5.5 0 9.1-3.9 9.1-9.3 0-.6-.1-1.1-.2-1.6H12z"/>
              <path fill="#34A853" d="M3.6 7.3l3.2 2.3C7.7 7.6 9.7 6 12 6c1.9 0 3.1.8 3.8 1.5l2.6-2.5C16.7 3.5 14.6 2.5 12 2.5 8.3 2.5 5.1 4.6 3.6 7.3z"/>
              <path fill="#FBBC05" d="M12 21.5c2.6 0 4.8-.9 6.4-2.4l-3-2.4c-.8.6-1.9 1-3.4 1-3.8 0-5.1-2.6-5.4-3.8l-3.2 2.5c1.5 2.9 4.7 5.1 8.6 5.1z"/>
              <path fill="#4285F4" d="M21.1 12.2c0-.6-.1-1.1-.2-1.6H12v3.9h5.4c-.3 1.2-1 2.2-2 2.9l3 2.4c1.8-1.6 2.7-4.1 2.7-7.6z"/>
            </svg>
            Continue with Google
          </button>
        </div>
      )}
    </div>
  );
}
