import React, { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { ResponsiveContainer, BarChart, Bar, XAxis, YAxis, Tooltip, CartesianGrid, LineChart, Line } from 'recharts';
import api from '../api/client';
import { useMatchData } from '../hooks/useMatchData';
import ScoreboardBanner from '../components/ScoreboardBanner';

export default function StatsPage() {
  const { id = 'demo' } = useParams();
  const { scoreboard, connected } = useMatchData(id);
  const [stats, setStats] = useState(null);

  useEffect(() => {
    api.get(`/matches/${id}/stats`).then((r) => setStats(r.data)).catch(() => {});
  }, [id, scoreboard?.latestSeqNo]);

  return (
    <div>
      <ScoreboardBanner matchId={id} scoreboard={scoreboard} connected={connected} />

      <div className="grid grid-cols-2 sm:grid-cols-4 gap-4 mb-6">
        <div className="kb-card p-4">
          <div className="text-[11px] uppercase text-slate-400 font-semibold">Current RR</div>
          <div className="text-2xl font-mono font-black text-limepulse-400 mt-1">
            {stats?.currentRunRate?.toFixed(2) ?? '0.00'}
          </div>
        </div>
        <div className="kb-card p-4">
          <div className="text-[11px] uppercase text-slate-400 font-semibold">Fours / Sixes</div>
          <div className="text-2xl font-mono font-black text-white mt-1">
            {stats?.totalFours ?? 0} / {stats?.totalSixes ?? 0}
          </div>
        </div>
        <div className="kb-card p-4">
          <div className="text-[11px] uppercase text-slate-400 font-semibold">Extras</div>
          <div className="text-2xl font-mono font-black text-amber-300 mt-1">{stats?.totalExtras ?? 0}</div>
        </div>
        <div className="kb-card p-4">
          <div className="text-[11px] uppercase text-slate-400 font-semibold">Wickets</div>
          <div className="text-2xl font-mono font-black text-rose-400 mt-1">{stats?.totalWickets ?? 0}</div>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="kb-card p-5">
          <h3 className="text-sm font-bold text-white mb-4">Runs Per Over</h3>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={stats?.overProgression || []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1E293B" />
                <XAxis dataKey="overNumber" stroke="#94A3B8" fontSize={12} />
                <YAxis stroke="#94A3B8" fontSize={12} />
                <Tooltip contentStyle={{ backgroundColor: '#0B1120', borderColor: '#243456', color: '#F8FAFC' }} />
                <Bar dataKey="runsInOver" fill="#A3E635" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="kb-card p-5">
          <h3 className="text-sm font-bold text-white mb-4">Cumulative Score Progression</h3>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <LineChart data={stats?.overProgression || []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1E293B" />
                <XAxis dataKey="overNumber" stroke="#94A3B8" fontSize={12} />
                <YAxis stroke="#94A3B8" fontSize={12} />
                <Tooltip contentStyle={{ backgroundColor: '#0B1120', borderColor: '#243456', color: '#F8FAFC' }} />
                <Line type="monotone" dataKey="cumulativeRuns" stroke="#34D399" strokeWidth={2.5} dot={{ r: 3 }} />
              </LineChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>
    </div>
  );
}
