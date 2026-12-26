import React, { useEffect, useState } from 'react';
import { Navigate } from 'react-router-dom';
import { User as UserIcon, Trophy } from 'lucide-react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';

export default function ProfilePage() {
  const { user, isAuthenticated } = useAuth();
  const [stats, setStats] = useState(null);

  useEffect(() => {
    if (!isAuthenticated) return;
    api.get('/users/me/stats').then((r) => setStats(r.data)).catch(() => {});
  }, [isAuthenticated]);

  if (!isAuthenticated) return <Navigate to="/login" replace />;

  return (
    <div className="max-w-3xl mx-auto space-y-6">
      <div className="kb-card-elevated p-6 flex items-center justify-between gap-4">
        <div className="flex items-center gap-4">
          <div className="w-12 h-12 rounded-lg bg-limepulse-400/15 border border-limepulse-400/40 flex items-center justify-center">
            <UserIcon className="w-6 h-6 text-limepulse-400" />
          </div>
          <div>
            <h1 className="text-xl font-black text-white">{user.name}</h1>
            <p className="text-xs text-slate-400">{user.email}</p>
          </div>
        </div>
        <span className="px-3 py-1 rounded bg-stadium-950 border border-stadium-700 text-xs font-bold text-limepulse-400">
          {user.role}
        </span>
      </div>

      <div className="kb-card p-6 space-y-4">
        <h2 className="text-base font-bold text-white flex items-center gap-2">
          <Trophy className="w-4 h-4 text-amber-300" />
          Prediction Statistics
        </h2>
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-4">
          <div className="p-3 rounded bg-stadium-950 border border-stadium-800">
            <div className="text-[10px] uppercase text-slate-400">Rank</div>
            <div className="text-xl font-mono font-black text-limepulse-400">{stats?.rank ? `#${stats.rank}` : '—'}</div>
          </div>
          <div className="p-3 rounded bg-stadium-950 border border-stadium-800">
            <div className="text-[10px] uppercase text-slate-400">Total Points</div>
            <div className="text-xl font-mono font-black text-white">{stats?.totalPoints ?? 0}</div>
          </div>
          <div className="p-3 rounded bg-stadium-950 border border-stadium-800">
            <div className="text-[10px] uppercase text-slate-400">Win %</div>
            <div className="text-xl font-mono font-black text-pitch-400">{stats?.winPercentage ?? 0}%</div>
          </div>
          <div className="p-3 rounded bg-stadium-950 border border-stadium-800">
            <div className="text-[10px] uppercase text-slate-400">Streak</div>
            <div className="text-xl font-mono font-black text-amber-300">{stats?.currentStreak ?? 0}</div>
          </div>
        </div>
      </div>
    </div>
  );
}
