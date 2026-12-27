import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { LogIn, KeyRound, Mail, RefreshCw } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

export default function LoginPage() {
  const { login, requestOtp, verifyOtp } = useAuth();
  const { addToast } = useToast();
  const navigate = useNavigate();

  const [mode, setMode] = useState('OTP'); // 'OTP' | 'PASSWORD'
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [otp, setOtp] = useState('');
  const [otpSent, setOtpSent] = useState(false);
  const [cooldown, setCooldown] = useState(0);
  const [infoMsg, setInfoMsg] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (cooldown <= 0) return;
    const timer = setInterval(() => {
      setCooldown((prev) => (prev <= 1 ? 0 : prev - 1));
    }, 1000);
    return () => clearInterval(timer);
  }, [cooldown]);

  const handleSendOtp = async (e) => {
    if (e) e.preventDefault();
    if (!email.trim()) return;
    setError('');
    setInfoMsg('');
    setLoading(true);
    try {
      const res = await requestOtp(email);
      if (res?.delivery !== 'EMAIL') {
        const msg = res?.message || 'Email delivery failed. Please try again.';
        setError(msg);
        addToast(msg, 'error');
        return;
      }
      setOtpSent(true);
      setCooldown(res.cooldownSeconds || 30);
      setInfoMsg(res.message || 'OTP sent successfully.');
      addToast('OTP sent successfully.', 'success');
    } catch (err) {
      const msg = err.response?.data?.message || 'Email delivery failed. Please try again.';
      setError(msg);
      addToast(msg, 'error');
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
      addToast('Signed in via Email OTP!', 'success');
      navigate('/matches/demo');
    } catch (err) {
      setError(err.response?.data?.message || 'Invalid or expired OTP');
    } finally {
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
        <p className="text-xs text-slate-400">Sign in passwordlessly with a 6-digit Email OTP or use your password.</p>
      </div>

      {/* Mode Switcher */}
      <div className="grid grid-cols-2 gap-2 p-1 rounded-lg bg-stadium-950 border border-stadium-800">
        <button
          type="button"
          onClick={() => { setMode('OTP'); setError(''); }}
          className={`py-2 rounded-md text-xs font-bold transition flex items-center justify-center gap-1.5 ${
            mode === 'OTP' ? 'bg-limepulse-400 text-stadium-950' : 'text-slate-300 hover:text-white'
          }`}
        >
          <KeyRound className="w-3.5 h-3.5" /> Email OTP
        </button>
        <button
          type="button"
          onClick={() => { setMode('PASSWORD'); setError(''); }}
          className={`py-2 rounded-md text-xs font-bold transition flex items-center justify-center gap-1.5 ${
            mode === 'PASSWORD' ? 'bg-limepulse-400 text-stadium-950' : 'text-slate-300 hover:text-white'
          }`}
        >
          <LogIn className="w-3.5 h-3.5" /> Password
        </button>
      </div>

      {error && (
        <div className="p-3 rounded-lg bg-rose-500/15 border border-rose-500/40 text-xs text-rose-300">
          {error}
        </div>
      )}

      {mode === 'OTP' ? (
        !otpSent ? (
          <form onSubmit={handleSendOtp} className="space-y-4">
            <div>
              <label className="block text-xs font-semibold text-slate-300 mb-1.5">Email Address</label>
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
            <div className="p-3 rounded-lg bg-pitch-500/10 border border-pitch-500/30 text-xs text-pitch-400 space-y-1">
              <div className="font-bold">Verification code sent to {email}</div>
              {infoMsg && <div className="text-[11px] text-slate-300">{infoMsg}</div>}
              <div className="text-[10px] text-slate-400">Expires in 5 minutes • Max 5 attempts</div>
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-300 mb-1.5">Enter 6-Digit OTP</label>
              <input
                type="text"
                inputMode="numeric"
                pattern="[0-9]{6}"
                required
                minLength={6}
                maxLength={6}
                value={otp}
                onChange={(e) => setOtp(e.target.value.replace(/\D/g, '').slice(0, 6))}
                placeholder="123456"
                className="kb-input font-mono tracking-widest text-center text-base"
              />
            </div>
            <button type="submit" disabled={loading || otp.length !== 6} className="kb-btn-primary w-full py-2.5">
              <KeyRound className="w-4 h-4" />
              {loading ? 'Verifying...' : 'Verify & Sign In'}
            </button>
            <div className="grid grid-cols-2 gap-2">
              <button
                type="button"
                disabled={cooldown > 0 || loading}
                onClick={() => handleSendOtp()}
                className="kb-btn-secondary text-xs py-2"
              >
                <RefreshCw className="w-3.5 h-3.5" />
                {cooldown > 0 ? `Resend (${cooldown}s)` : 'Resend OTP'}
              </button>
              <button
                type="button"
                onClick={() => { setOtpSent(false); setOtp(''); setError(''); setInfoMsg(''); }}
                className="kb-btn-secondary text-xs py-2"
              >
                Change Email
              </button>
            </div>
          </form>
        )
      ) : (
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
      )}

      <div className="text-center text-xs text-slate-400">
        New to Krikbuzz Live?{' '}
        <Link to="/signup" className="text-limepulse-400 font-semibold hover:underline">
          Create a Fan Account
        </Link>
      </div>
    </div>
  );
}
