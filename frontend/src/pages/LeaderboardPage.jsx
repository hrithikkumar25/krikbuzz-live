import React, { useEffect, useState } from 'react';
import { Trophy } from 'lucide-react';
import api from '../api/client';

export default function LeaderboardPage() {
  const [scope, setScope] = useState('global');
  const [entries, setEntries] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(true);
    const url = scope === 'global' ? '/leaderboard' : '/matches/demo/leaderboard';
    api.get(url)
      .then((r) => setEntries(r.data || []))
      .catch(() => {})
      .finally(() => setLoading(false));
  }, [scope]);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-white flex items-center gap-2">
            <Trophy className="w-6 h-6 text-amber-300" />
            Prediction Leaderboard
          </h1>
          <p className="text-xs text-slate-400">Rankings calculated from settled over predictions.</p>
        </div>
        <div className="flex gap-2">
          <button
            onClick={() => setScope('global')}
            className={scope === 'global' ? 'kb-btn-primary text-xs' : 'kb-btn-secondary text-xs'}
          >
            Global
          </button>
          <button
            onClick={() => setScope('demo')}
            className={scope === 'demo' ? 'kb-btn-primary text-xs' : 'kb-btn-secondary text-xs'}
          >
            Demo Match
          </button>
        </div>
      </div>

      <div className="kb-card overflow-hidden">
        {loading ? (
          <div className="p-6 text-xs text-slate-400">Loading rankings...</div>
        ) : entries.length === 0 ? (
          <div className="p-6 text-xs text-slate-400">No settled predictions yet.</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-stadium-950 text-slate-400 uppercase">
                <tr>
                  <th className="px-4 py-3">Rank</th>
                  <th className="px-4 py-3">Fan</th>
                  <th className="px-4 py-3 text-right">Points</th>
                  <th className="px-4 py-3 text-right">Predictions</th>
                  <th className="px-4 py-3 text-right">Exact</th>
                  <th className="px-4 py-3 text-right">Win %</th>
                  <th className="px-4 py-3 text-right">Streak</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-stadium-800">
                {entries.map((e) => (
                  <tr key={e.userId} className="hover:bg-stadium-800/40">
                    <td className="px-4 py-3 font-mono font-black text-limepulse-400">#{e.rank}</td>
                    <td className="px-4 py-3 font-bold text-white">{e.name}</td>
                    <td className="px-4 py-3 text-right font-mono font-black text-pitch-400">{e.totalPoints}</td>
                    <td className="px-4 py-3 text-right font-mono text-slate-300">{e.totalPredictions}</td>
                    <td className="px-4 py-3 text-right font-mono text-slate-300">{e.exactPredictions}</td>
                    <td className="px-4 py-3 text-right font-mono text-slate-300">{e.winPercentage}%</td>
                    <td className="px-4 py-3 text-right font-mono text-amber-300">{e.currentStreak}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
