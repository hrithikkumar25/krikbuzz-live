import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Flame, Zap, Heart, Smile, Moon } from 'lucide-react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useMatchData } from '../hooks/useMatchData';
import { useMatchWebSocket } from '../hooks/useMatchWebSocket';
import ScoreboardBanner from '../components/ScoreboardBanner';

const REACTIONS = [
  { key: 'FIRE', label: 'Fire', icon: Flame, color: 'text-orange-400' },
  { key: 'SHOCK', label: 'Shock', icon: Zap, color: 'text-amber-300' },
  { key: 'HEART', label: 'Heart', icon: Heart, color: 'text-rose-400' },
  { key: 'LAUGH', label: 'Laugh', icon: Smile, color: 'text-limepulse-400' },
  { key: 'SLEEPY', label: 'Sleepy', icon: Moon, color: 'text-slate-400' },
];

export default function RoarMeterPage() {
  const { id = 'demo' } = useParams();
  const { isAuthenticated } = useAuth();
  const { scoreboard, connected } = useMatchData(id);
  const [summary, setSummary] = useState({ counts: {}, totalReactions: 0, roarPulsePercent: 15 });
  const [err, setErr] = useState('');

  const seqNo = scoreboard?.latestSeqNo || 0;

  useEffect(() => {
    api.get(`/matches/${id}/reactions?seqNo=${seqNo}`).then((r) => setSummary(r.data)).catch(() => {});
  }, [id, seqNo]);

  useMatchWebSocket(id, {
    onReaction: (event) => {
      if (event.summary) setSummary(event.summary);
    },
  });

  const sendReaction = async (reactionType) => {
    setErr('');
    try {
      const res = await api.post(`/matches/${id}/reactions`, { seqNo, reactionType });
      setSummary(res.data);
    } catch (e) {
      setErr(e.response?.data?.message || 'Sign in to react');
    }
  };

  return (
    <div>
      <ScoreboardBanner matchId={id} scoreboard={scoreboard} connected={connected} />

      <div className="kb-card p-6 space-y-6">
        <div className="flex items-center justify-between">
          <div>
            <h2 className="text-lg font-bold text-white">Stadium Roar Meter</h2>
            <p className="text-xs text-slate-400">Live crowd pulse for delivery #{seqNo}</p>
          </div>
          <div className="text-right">
            <div className="text-2xl font-mono font-black text-limepulse-400">{summary.roarPulsePercent}%</div>
            <div className="text-[11px] text-slate-400">{summary.totalReactions} reactions</div>
          </div>
        </div>

        <div className="w-full h-4 rounded-full bg-stadium-950 border border-stadium-800 overflow-hidden">
          <div
            className="h-full bg-gradient-to-r from-pitch-500 via-limepulse-400 to-amber-400 transition-all duration-300"
            style={{ width: `${summary.roarPulsePercent}%` }}
          />
        </div>

        {err && <div className="text-xs text-rose-400">{err}</div>}

        <div className="grid grid-cols-2 sm:grid-cols-5 gap-3">
          {REACTIONS.map((r) => {
            const Icon = r.icon;
            return (
              <button
                key={r.key}
                disabled={!isAuthenticated}
                onClick={() => sendReaction(r.key)}
                className="p-4 rounded-lg bg-stadium-950 border border-stadium-800 hover:border-limepulse-400/60 flex flex-col items-center gap-2 transition disabled:opacity-50"
              >
                <Icon className={`w-6 h-6 ${r.color}`} />
                <span className="text-xs font-bold text-white">{r.label}</span>
                <span className="font-mono text-xs text-slate-400">{summary.counts?.[r.key] ?? 0}</span>
              </button>
            );
          })}
        </div>

        {!isAuthenticated && (
          <div className="text-xs text-slate-400">
            <Link to="/login" className="text-limepulse-400 font-semibold hover:underline">Sign in</Link> to react to live deliveries.
          </div>
        )}
      </div>
    </div>
  );
}
