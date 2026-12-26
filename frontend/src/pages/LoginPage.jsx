import React, { useEffect, useRef, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { LogIn, KeyRound, Mail } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

const ENV_GOOGLE_CLIENT_ID = import.meta.env.VITE_GOOGLE_CLIENT_ID || '';

export default function LoginPage() {
  const { login, requestOtp, verifyOtp, loginWithGoogle } = useAuth();
  const { addToast } = useToast();
  const navigate = useNavigate();
  const googleBtnRef = useRef(null);

  const [mode, setMode] = useState('PASSWORD'); // 'PASSWORD' | 'OTP'
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [otp, setOtp] = useState('');
  const [otpSent, setOtpSent] = useState(false);
  const [showGoogleSetup, setShowGoogleSetup] = useState(false);
  const [customGoogleId, setCustomGoogleId] = useState(() => localStorage.getItem('kb_google_client_id') || '');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const activeGoogleClientId = ENV_GOOGLE_CLIENT_ID || customGoogleId.trim();

  useEffect(() => {
    if (!activeGoogleClientId || !window.google?.accounts?.id || !googleBtnRef.current) {
      return;
    }
    googleBtnRef.current.innerHTML = '';
    window.google.accounts.id.initialize({
      client_id: activeGoogleClientId,
      callback: async (response) => {
        try {
          await loginWithGoogle(response.credential);
          addToast('Signed in with Google', 'success');
          navigate('/matches/demo');
        } catch (err) {
          setError(err.response?.data?.message || 'Google sign-in failed');
        }
      },
    });
    window.google.accounts.id.renderButton(googleBtnRef.current, {
      theme: 'filled_black',
      size: 'large',
      width: '100%',
    });
  }, [activeGoogleClientId, loginWithGoogle, addToast, navigate]);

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

  const handleSendOtp = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await requestOtp(email);
      setOtpSent(true);
      addToast(res.message || '6-digit OTP sent to your email', 'info');
    } catch (err) {
      setError(err.response?.data?.message || 'Could not send OTP (ensure backend is running)');
    } finally {
      setLoading(false);
    }
  };

  const handleVerifyOtp = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await verifyOtp(email, otp);
      addToast('OTP verified! Signed in.', 'success');
      navigate('/matches/demo');
    } catch (err) {
      setError(err.response?.data?.message || 'Invalid or expired OTP');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="max-w-md mx-auto mt-8 kb-card-elevated p-6 sm:p-8 space-y-5">
      <div>
        <h1 className="text-xl font-black text-white mb-1">Sign In to Krikbuzz Live</h1>
        <p className="text-xs text-slate-400">Choose Password, One-Time Password (OTP), or Google Sign-In.</p>
      </div>

      {/* Mode Switcher */}
      <div className="grid grid-cols-2 gap-2 p-1 rounded-lg bg-stadium-950 border border-stadium-800">
        <button
          type="button"
          onClick={() => { setMode('PASSWORD'); setError(''); }}
          className={`py-2 rounded-md text-xs font-bold transition flex items-center justify-center gap-1.5 ${
            mode === 'PASSWORD' ? 'bg-limepulse-400 text-stadium-950' : 'text-slate-300 hover:text-white'
          }`}
        >
          <LogIn className="w-3.5 h-3.5" /> Password
        </button>
        <button
          type="button"
          onClick={() => { setMode('OTP'); setError(''); }}
          className={`py-2 rounded-md text-xs font-bold transition flex items-center justify-center gap-1.5 ${
            mode === 'OTP' ? 'bg-limepulse-400 text-stadium-950' : 'text-slate-300 hover:text-white'
          }`}
        >
          <KeyRound className="w-3.5 h-3.5" /> Email OTP
        </button>
      </div>

      {error && (
        <div className="p-3 rounded-lg bg-rose-500/15 border border-rose-500/40 text-xs text-rose-300">
          {error}
        </div>
      )}

      {mode === 'PASSWORD' ? (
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
      ) : !otpSent ? (
        <form onSubmit={handleSendOtp} className="space-y-4">
          <div>
            <label className="block text-xs font-semibold text-slate-300 mb-1.5">Email for One-Time Password</label>
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="fan@example.com"
              className="kb-input"
            />
          </div>
          <button type="submit" disabled={loading} className="kb-btn-primary w-full py-2.5">
            <Mail className="w-4 h-4" />
            {loading ? 'Sending OTP...' : 'Send 6-Digit OTP'}
          </button>
        </form>
      ) : (
        <form onSubmit={handleVerifyOtp} className="space-y-4">
          <div className="p-3 rounded-lg bg-pitch-500/10 border border-pitch-500/30 text-xs text-pitch-400">
            OTP generated for <strong>{email}</strong> (expires in 5 min).
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-300 mb-1.5">Enter 6-Digit OTP</label>
            <input
              type="text"
              required
              minLength={6}
              maxLength={6}
              value={otp}
              onChange={(e) => setOtp(e.target.value)}
              placeholder="123456"
              className="kb-input font-mono tracking-widest text-center text-base"
            />
          </div>
          <button type="submit" disabled={loading} className="kb-btn-primary w-full py-2.5">
            <KeyRound className="w-4 h-4" />
            {loading ? 'Verifying...' : 'Verify OTP & Sign In'}
          </button>
          <button type="button" onClick={() => setOtpSent(false)} className="kb-btn-secondary w-full text-xs">
            Change Email / Resend
          </button>
        </form>
      )}

      {/* Google Login Section */}
      <div className="pt-3 border-t border-stadium-800 space-y-2.5">
        <div className="text-[11px] uppercase tracking-wider text-center text-slate-500 font-semibold">
          Or continue with Google
        </div>
        {activeGoogleClientId ? (
          <div className="space-y-2">
            <div ref={googleBtnRef} className="flex justify-center" />
            {!ENV_GOOGLE_CLIENT_ID && (
              <button
                type="button"
                onClick={() => {
                  localStorage.removeItem('kb_google_client_id');
                  setCustomGoogleId('');
                }}
                className="w-full text-[10px] text-slate-400 hover:text-white"
              >
                Change Google Client ID
              </button>
            )}
          </div>
        ) : (
          <div className="space-y-2">
            <button
              type="button"
              onClick={() => setShowGoogleSetup((v) => !v)}
              className="w-full py-2.5 px-4 rounded-lg bg-white text-slate-900 font-bold text-sm hover:bg-slate-100 transition flex items-center justify-center gap-2.5 shadow"
            >
              <svg className="w-4 h-4" viewBox="0 0 24 24">
                <path fill="#4285F4" d="M23.745 12.27c0-.7-.06-1.4-.19-2.07H12v4.51h6.6c-.29 1.52-1.14 2.82-2.4 3.68v3.05h3.88c2.27-2.09 3.665-5.17 3.665-9.17Z" />
                <path fill="#34A853" d="M12 24c3.24 0 5.95-1.08 7.93-2.91l-3.88-3.05c-1.08.72-2.45 1.16-4.05 1.16-3.12 0-5.77-2.11-6.72-4.96H1.29v3.14C3.26 21.3 7.31 24 12 24Z" />
                <path fill="#FBBC05" d="M5.28 14.24c-.24-.72-.38-1.49-.38-2.24s.14-1.52.38-2.24V6.62H1.29C.47 8.24 0 10.06 0 12s.47 3.76 1.29 5.38l3.99-3.14Z" />
                <path fill="#EA4335" d="M12 4.75c1.77 0 3.35.61 4.6 1.8l3.42-3.42C17.95 1.19 15.24 0 12 0 7.31 0 3.26 2.7 1.29 6.62l3.99 3.14c.95-2.85 3.6-4.96 6.72-4.96Z" />
              </svg>
              Continue with Google
            </button>
            {showGoogleSetup && (
              <div className="p-3 rounded-lg bg-stadium-950 border border-amber-400/40 text-[11px] text-slate-300 space-y-2">
                <div className="font-bold text-amber-300">Paste your Google OAuth Client ID</div>
                <p>
                  Create a Web Client ID in{' '}
                  <a
                    href="https://console.cloud.google.com/apis/credentials"
                    target="_blank"
                    rel="noreferrer"
                    className="text-limepulse-400 underline"
                  >
                    Google Cloud Console
                  </a>{' '}
                  with origin <code className="text-limepulse-400">http://localhost:5173</code>, then paste it below:
                </p>
                <input
                  type="text"
                  placeholder="1234567890-abc.apps.googleusercontent.com"
                  className="kb-input py-1.5 text-xs font-mono"
                  onKeyDown={(e) => {
                    if (e.key === 'Enter') {
                      e.preventDefault();
                      const val = e.currentTarget.value.trim();
                      if (val) {
                        localStorage.setItem('kb_google_client_id', val);
                        setCustomGoogleId(val);
                      }
                    }
                  }}
                  onBlur={(e) => {
                    const val = e.currentTarget.value.trim();
                    if (val) {
                      localStorage.setItem('kb_google_client_id', val);
                      setCustomGoogleId(val);
                    }
                  }}
                />
              </div>
            )}
          </div>
        )}
      </div>

      <div className="text-center text-xs text-slate-400">
        New to Krikbuzz Live?{' '}
        <Link to="/signup" className="text-limepulse-400 font-semibold hover:underline">
          Create a Fan Account
        </Link>
      </div>
    </div>
  );
}
