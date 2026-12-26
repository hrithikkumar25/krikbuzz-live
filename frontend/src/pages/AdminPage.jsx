import React, { useEffect, useState } from 'react';
import { Navigate } from 'react-router-dom';
import { Shield, Play, Square, StepForward, RotateCcw } from 'lucide-react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';

export default function AdminPage() {
  const { isAuthenticated, isAdmin } = useAuth();
  const [overview, setOverview] = useState(null);
  const [msg, setMsg] = useState('');

  const load = () => {
    api.get('/admin/overview').then((r) => setOverview(r.data)).catch(() => {});
  };

  useEffect(() => {
    if (isAdmin) load();
  }, [isAdmin]);

  if (!isAuthenticated) return <Navigate to="/login" replace />;
  if (!isAdmin) return <div className="kb-card p-6 text-sm text-rose-400">Access denied: ADMIN role required.</div>;

  const runAction = async (action) => {
    setMsg('');
    try {
      await api.post('/matches/demo/simulate', { action });
      setMsg(`Simulator action "${action}" executed.`);
      load();
    } catch (err) {
      setMsg(err.response?.data?.message || 'Action failed');
    }
  };

  const demoMatch = overview?.matches?.find((m) => m.id === 'demo');

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-black text-white flex items-center gap-2">
          <Shield className="w-6 h-6 text-amber-300" />
          Admin Control Room
        </h1>
        <span className="text-xs font-mono text-slate-400">
          Gemini AI: {overview?.aiConfigured ? 'CONFIGURED' : 'FALLBACK MODE'}
        </span>
      </div>

      <div className="grid grid-cols-2 sm:grid-cols-5 gap-4">
        <div className="kb-card p-4">
          <div className="text-[10px] uppercase text-slate-400">Users</div>
          <div className="text-2xl font-mono font-black text-white">{overview?.totalUsers ?? 0}</div>
        </div>
        <div className="kb-card p-4">
          <div className="text-[10px] uppercase text-slate-400">Deliveries</div>
          <div className="text-2xl font-mono font-black text-limepulse-400">{overview?.totalDeliveries ?? 0}</div>
        </div>
        <div className="kb-card p-4">
          <div className="text-[10px] uppercase text-slate-400">Predictions</div>
          <div className="text-2xl font-mono font-black text-pitch-400">{overview?.totalPredictions ?? 0}</div>
        </div>
        <div className="kb-card p-4">
          <div className="text-[10px] uppercase text-slate-400">Chat Msgs</div>
          <div className="text-2xl font-mono font-black text-white">{overview?.totalChatMessages ?? 0}</div>
        </div>
        <div className="kb-card p-4">
          <div className="text-[10px] uppercase text-slate-400">Live WS Fans</div>
          <div className="text-2xl font-mono font-black text-amber-300">{overview?.demoConnectedFans ?? 0}</div>
        </div>
      </div>

      <div className="kb-card p-6 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 className="text-base font-bold text-white">Demo Match Simulator Controls</h2>
            <p className="text-xs text-slate-400">
              Status: <strong className="text-white">{demoMatch?.status}</strong> • Running:{' '}
              <strong className="text-limepulse-400">{demoMatch?.simulatorRunning ? 'YES' : 'NO'}</strong> • Score:{' '}
              <span className="font-mono">{demoMatch?.score}/{demoMatch?.wickets} ({demoMatch?.overs})</span>
            </p>
          </div>
        </div>

        {msg && <div className="p-3 rounded bg-stadium-950 border border-stadium-700 text-xs text-limepulse-400">{msg}</div>}

        <div className="flex flex-wrap gap-3">
          <button onClick={() => runAction('START')} className="kb-btn-primary">
            <Play className="w-4 h-4" /> Start Auto Simulator
          </button>
          <button onClick={() => runAction('STOP')} className="kb-btn-secondary">
            <Square className="w-4 h-4" /> Stop Simulator
          </button>
          <button onClick={() => runAction('STEP')} className="kb-btn-secondary">
            <StepForward className="w-4 h-4" /> Step 1 Ball
          </button>
          <button onClick={() => runAction('RESET')} className="kb-btn-secondary border-rose-500/40 text-rose-300">
            <RotateCcw className="w-4 h-4" /> Reset Demo Match
          </button>
        </div>
      </div>
    </div>
  );
}
