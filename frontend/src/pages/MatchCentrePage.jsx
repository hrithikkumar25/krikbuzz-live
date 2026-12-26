import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Sparkles, MessageSquare, Clock, BarChart3, Flame, Bot } from 'lucide-react';
import { ResponsiveContainer, BarChart, Bar, XAxis, YAxis, Tooltip, CartesianGrid } from 'recharts';
import api from '../api/client';
import { useMatchData } from '../hooks/useMatchData';
import ScoreboardBanner from '../components/ScoreboardBanner';
import PlayerProfileModal from '../components/PlayerProfileModal';
import Cricket3DArena from '../components/Cricket3DArena';
import { HeroSkeleton, ErrorBanner } from '../components/UiStates';

const TABS = ['LIVE', '3D ARENA', 'SCORECARD', 'COMMENTARY', 'STATISTICS', 'AI INSIGHTS'];

export default function MatchCentrePage() {
  const { id = 'demo' } = useParams();
  const { scoreboard, deliveries, loading, error, connected, refresh } = useMatchData(id);
  const [activeTab, setActiveTab] = useState('LIVE');
  const [scorecard, setScorecard] = useState(null);
  const [stats, setStats] = useState(null);
  const [insights, setInsights] = useState(null);
  const [selectedPlayerId, setSelectedPlayerId] = useState(null);

  useEffect(() => {
    api.get(`/matches/${id}/scorecard`).then((r) => setScorecard(r.data)).catch(() => {});
    api.get(`/matches/${id}/stats`).then((r) => setStats(r.data)).catch(() => {});
    api.get(`/matches/${id}/insights`).then((r) => setInsights(r.data)).catch(() => {});
  }, [id, scoreboard?.latestSeqNo]);

  if (loading) return <HeroSkeleton />;
  if (error) return <ErrorBanner message={error} onRetry={refresh} />;

  return (
    <div>
      <ScoreboardBanner matchId={id} scoreboard={scoreboard} connected={connected} />

      {/* Broadcast Inner Tabs */}
      <div className="flex items-center gap-1.5 overflow-x-auto no-scrollbar mb-6 pb-1">
        {TABS.map((t) => (
          <button
            key={t}
            onClick={() => setActiveTab(t)}
            className={`px-4 py-2 rounded-lg text-xs font-black tracking-wider whitespace-nowrap transition ${
              activeTab === t
                ? 'bg-limepulse-400 text-stadium-950 shadow-lg shadow-limepulse-400/10'
                : 'bg-stadium-900 text-slate-300 border border-stadium-700 hover:border-slate-500'
            }`}
          >
            {t}
          </button>
        ))}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 space-y-6">
          {activeTab === '3D ARENA' && (
            <Cricket3DArena delivery={deliveries[0]} recentDeliveries={deliveries} />
          )}

          {(activeTab === 'LIVE' || activeTab === 'COMMENTARY') && (
            <div className="kb-card p-5 space-y-4">
              <div className="flex items-center justify-between">
                <h2 className="text-base font-bold text-white">
                  {activeTab === 'LIVE' ? 'Live Ball-by-Ball Feed' : 'Complete Match Commentary'}
                </h2>
                <span className="text-xs font-mono text-slate-400">{deliveries.length} deliveries</span>
              </div>

              {deliveries.length === 0 ? (
                <div className="p-6 rounded-lg bg-stadium-950 border border-stadium-800 text-xs text-slate-400">
                  No deliveries bowled yet. Once the demo simulator runs, each delivery streams here in real time.
                </div>
              ) : (
                <div className="space-y-2.5">
                  {(activeTab === 'LIVE' ? deliveries.slice(0, 12) : deliveries).map((d) => (
                    <div key={d.seqNo} className="p-3.5 rounded-lg bg-stadium-950/85 border border-stadium-800 flex items-start gap-3">
                      <div className={`w-10 h-10 rounded-lg flex items-center justify-center font-mono text-xs font-black shrink-0 border ${
                        d.wicket
                          ? 'bg-rose-500/20 border-rose-500/50 text-rose-300'
                          : d.six || d.four
                          ? 'bg-limepulse-400/20 border-limepulse-400/50 text-limepulse-400'
                          : 'bg-stadium-900 border-stadium-700 text-slate-200'
                      }`}>
                        {d.wicket ? 'W' : d.extraType === 'WIDE' ? 'Wd' : d.extraType === 'NO_BALL' ? 'Nb' : d.totalRuns}
                      </div>
                      <div className="flex-1 min-w-0">
                        <div className="flex items-center justify-between gap-2 text-xs mb-1">
                          <span className="font-mono font-bold text-limepulse-400">
                            Innings {d.inningsNumber} • Ov {d.oversAtBall} • #{d.seqNo}
                          </span>
                          <span className="font-mono text-slate-400">{d.scoreAtBall}/{d.wicketsAtBall}</span>
                        </div>
                        <p className="text-sm text-slate-200">{d.commentaryText}</p>
                        {d.aiCommentary && (
                          <p className="mt-1.5 text-xs text-pitch-400 bg-pitch-500/10 border border-pitch-500/20 px-2.5 py-1.5 rounded">
                            AI Broadcast: {d.aiCommentary}
                          </p>
                        )}
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          )}

          {activeTab === 'SCORECARD' && (
            <div className="space-y-5">
              {(scorecard?.innings || []).map((inn) => (
                <div key={inn.inningsNumber} className="kb-card overflow-hidden">
                  <div className="px-5 py-3 bg-stadium-800 border-b border-stadium-700 flex items-center justify-between">
                    <h3 className="text-sm font-bold text-white">
                      Innings {inn.inningsNumber}: {inn.battingTeamName}
                    </h3>
                    <span className="font-mono font-bold text-limepulse-400">
                      {inn.totalRuns}/{inn.wickets} ({inn.overs} ov)
                    </span>
                  </div>
                  <div className="overflow-x-auto">
                    <table className="w-full text-left text-xs">
                      <thead className="bg-stadium-950 text-slate-400 uppercase">
                        <tr>
                          <th className="px-4 py-2.5">Batter</th>
                          <th className="px-4 py-2.5">Status</th>
                          <th className="px-4 py-2.5 text-right">R</th>
                          <th className="px-4 py-2.5 text-right">B</th>
                          <th className="px-4 py-2.5 text-right">SR</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-stadium-800">
                        {inn.batting.map((b) => (
                          <tr key={b.playerId} className="hover:bg-stadium-800/40">
                            <td className="px-4 py-2.5 font-semibold">
                              <button onClick={() => setSelectedPlayerId(b.playerId)} className="text-white hover:text-limepulse-400 underline-offset-2 hover:underline">
                                {b.name}
                              </button>
                            </td>
                            <td className="px-4 py-2.5 text-slate-400">{b.dismissal}</td>
                            <td className="px-4 py-2.5 text-right font-mono font-bold text-white">{b.runs}</td>
                            <td className="px-4 py-2.5 text-right font-mono text-slate-300">{b.balls}</td>
                            <td className="px-4 py-2.5 text-right font-mono text-limepulse-400">{b.strikeRate.toFixed(1)}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                  {inn.fallOfWickets?.length > 0 && (
                    <div className="px-4 py-3 bg-stadium-950/60 border-t border-stadium-800 text-xs">
                      <div className="font-bold text-slate-300 mb-1">Fall of Wickets</div>
                      <div className="flex flex-wrap gap-2">
                        {inn.fallOfWickets.map((f) => (
                          <span key={f.seqNo} className="px-2 py-1 rounded bg-stadium-900 border border-stadium-700 font-mono text-[11px] text-slate-300">
                            {f.score}-{f.wicketNumber} ({f.playerName}, {f.overs})
                          </span>
                        ))}
                      </div>
                    </div>
                  )}
                </div>
              ))}
            </div>
          )}

          {activeTab === 'STATISTICS' && (
            <div className="kb-card p-5 space-y-4">
              <h3 className="text-base font-bold text-white">Runs Per Over</h3>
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
          )}

          {activeTab === 'AI INSIGHTS' && insights && (
            <div className="kb-card p-5 space-y-4">
              <h3 className="text-base font-bold text-white">AI Match Intelligence</h3>
              <p className="text-xs text-slate-200 bg-stadium-950 p-3 rounded-lg border border-stadium-800">
                {insights.verifiedSummary}
              </p>
              {insights.hiddenHero && (
                <div className="p-4 rounded-lg bg-limepulse-400/10 border border-limepulse-400/30">
                  <div className="text-[10px] uppercase font-bold text-limepulse-400">Hidden Hero Detector</div>
                  <div className="text-lg font-black text-white">{insights.hiddenHero.playerName}</div>
                  <div className="text-xs font-mono text-slate-200">{insights.hiddenHero.verifiedStatLine}</div>
                </div>
              )}
              <p className="text-xs text-pitch-400">{insights.aiExplanation}</p>
            </div>
          )}
        </div>

        {/* Right Side Interactive Experiences Panel */}
        <div className="space-y-4">
          <div className="kb-card p-5 space-y-3">
            <h3 className="text-sm font-bold text-white">Interactive Match Actions</h3>
            <p className="text-xs text-slate-400">Predict the next over, react live, or ask the AI analyst.</p>
            <Link to={`/matches/${id}/predictions`} className="kb-btn-primary w-full justify-between">
              <span className="flex items-center gap-2"><Sparkles className="w-4 h-4" /> Predict Next Over</span>
              <span>→</span>
            </Link>
            <Link to={`/matches/${id}/fanzone`} className="kb-btn-secondary w-full justify-between">
              <span className="flex items-center gap-2"><MessageSquare className="w-4 h-4 text-pitch-400" /> Live Fan Chat</span>
              <span>→</span>
            </Link>
            <Link to={`/matches/${id}/roar`} className="kb-btn-secondary w-full justify-between">
              <span className="flex items-center gap-2"><Flame className="w-4 h-4 text-orange-400" /> Stadium Roar Meter</span>
              <span>→</span>
            </Link>
            <Link to={`/matches/${id}/timemachine`} className="kb-btn-secondary w-full justify-between">
              <span className="flex items-center gap-2"><Clock className="w-4 h-4 text-limepulse-400" /> Match Time Machine</span>
              <span>→</span>
            </Link>
            <Link to={`/matches/${id}/ask`} className="kb-btn-secondary w-full justify-between">
              <span className="flex items-center gap-2"><Bot className="w-4 h-4 text-amber-300" /> Ask the Match AI</span>
              <span>→</span>
            </Link>
            <Link to={`/matches/${id}/stats`} className="kb-btn-secondary w-full justify-between">
              <span className="flex items-center gap-2"><BarChart3 className="w-4 h-4 text-sky-400" /> Full Statistics</span>
              <span>→</span>
            </Link>
          </div>
        </div>
      </div>

      <PlayerProfileModal playerId={selectedPlayerId} onClose={() => setSelectedPlayerId(null)} />
    </div>
  );
}
