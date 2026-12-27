import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { LogIn } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { neonAuthClient, neonAuthEnabled, neonAuthUrl } from '../lib/neonAuth';

export default function LoginPage() {
  const { login, loginWithNeon } = useAuth();
  const { addToast } = useToast();
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    const verifier = searchParams.get('neon_auth_session_verifier');
    const isGoogleCallback = searchParams.get('provider') === 'google' || Boolean(verifier);
    if (!isGoogleCallback || !neonAuthEnabled || !neonAuthClient) return;
    let cancelled = false;

    const exchangeSession = async () => {
      setLoading(true);
      setError('');
      try {
        let jwtToken = null;
        let sessionToken = null;

        if (verifier) {
          const resp = await fetch(
            `${neonAuthUrl}/get-session?neon_auth_session_verifier=${encodeURIComponent(verifier)}`,
            {
              method: 'GET',
              credentials: 'include',
              headers: { Accept: 'application/json' },
            }
          );
          jwtToken = resp.headers.get('set-auth-jwt');
          if (resp.ok) {
            const payload = await resp.json();
            sessionToken = payload?.session?.token || null;
          }
        }

        if (!jwtToken) {
          const tokenResp = await fetch(`${neonAuthUrl}/token`, {
            method: 'GET',
            credentials: 'include',
            headers: {
              Accept: 'application/json',
              ...(sessionToken ? { Authorization: `Bearer ${sessionToken}` } : {}),
            },
          });
          if (tokenResp.ok) {
            const tokenPayload = await tokenResp.json();
            jwtToken = tokenPayload?.token || null;
          }
        }

        if (!jwtToken && !sessionToken) {
          const res = await neonAuthClient.getSession();
          sessionToken = res?.data?.session?.token || null;
        }

        const authToken = jwtToken || sessionToken;
        if (!authToken) {
          throw new Error(
            'Could not retrieve Google session from Neon Auth. Ensure this URL is added to Neon Auth Trusted Domains and third-party cookies are allowed.'
          );
        }

        await loginWithNeon(authToken);
        if (!cancelled) {
          addToast('Signed in with Google!', 'success');
          navigate('/matches/demo', { replace: true });
        }
      } catch (err) {
        if (!cancelled) {
          const msg = err?.response?.data?.message || err?.message || 'Google sign-in failed.';
          setError(msg);
          addToast(msg, 'error');
          setSearchParams({}, { replace: true });
        }
      } finally {
        if (!cancelled) setLoading(false);
      }
    };

    exchangeSession();
    return () => {
      cancelled = true;
    };
  }, [searchParams, loginWithNeon, addToast, navigate, setSearchParams]);

  const handleGoogleLogin = async () => {
    if (!neonAuthClient) return;
    setError('');
    setLoading(true);
    try {
      await neonAuthClient.signIn.social({
        provider: 'google',
        callbackURL: `${window.location.origin}/login?provider=google`,
      });
    } catch (err) {
      setError(err?.message || 'Failed to start Google sign-in.');
      setLoading(false);
    }
  };

  const handlePasswordLogin = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await login(email, password);
      addToast('Welcome back to Krikbuzz Live!', 'success');
      navigate('/matches/demo');
    } catch (err) {
      setError(err.response?.data?.message || 'Invalid email or password');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="max-w-md mx-auto mt-8 kb-card-elevated p-6 sm:p-8 space-y-5">
      <div>
        <h1 className="text-xl font-black text-white mb-1">Sign In to Krikbuzz Live</h1>
        <p className="text-xs text-slate-400">Sign in with your email and password, or continue with Google.</p>
      </div>

      {error && (
        <div className="p-3 rounded-lg bg-rose-500/15 border border-rose-500/40 text-xs text-rose-300">
          {error}
        </div>
      )}

      <form onSubmit={handlePasswordLogin} className="space-y-4">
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
          <label className="block text-xs font-semibold text-slate-300 mb-1.5">Password</label>
          <input
            type="password"
            required
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            placeholder="••••••••"
            className="kb-input"
          />
        </div>
        <button type="submit" disabled={loading} className="kb-btn-primary w-full py-2.5">
          <LogIn className="w-4 h-4" />
          {loading ? 'Signing in...' : 'Sign In'}
        </button>
      </form>

      <div className="text-center text-xs text-slate-400">
        New to Krikbuzz Live?{' '}
        <Link to="/signup" className="text-limepulse-400 font-semibold hover:underline">
          Create a Fan Account
        </Link>
      </div>

      {neonAuthEnabled && (
        <div className="space-y-3 pt-1">
          <div className="relative flex items-center justify-center">
            <div className="border-t border-stadium-800 w-full" />
            <span className="bg-stadium-900 px-3 text-[11px] uppercase tracking-wider text-slate-500">or</span>
            <div className="border-t border-stadium-800 w-full" />
          </div>
          <button
            type="button"
            disabled={loading}
            onClick={handleGoogleLogin}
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
