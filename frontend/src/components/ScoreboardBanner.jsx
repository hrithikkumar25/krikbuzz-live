import React, { useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { motion } from 'framer-motion';
import { Wifi, WifiOff } from 'lucide-react';
import TeamBadge from './TeamBadge';
import PlayerProfileModal from './PlayerProfileModal';

export default function ScoreboardBanner({ matchId = 'demo', scoreboard, connected }) {
  const location = useLocation();
  const [selectedPlayerId, setSelectedPlayerId] = useState(null);
  if (!scoreboard) return null;

  const winProb = scoreboard.battingWinProbability ?? 50;

  const tabs = [
    { to: `/matches/${matchId}`, label: 'Match Centre' },
    { to: `/matches/${matchId}/commentary`, label: 'Commentary' },
    { to: `/matches/${matchId}/scorecard`, label: 'Scorecard' },
    { to: `/matches/${matchId}/stats`, label: 'Statistics' },
    { to: `/matches/${matchId}/insights`, label: 'AI Insights' },
    { to: `/matches/${matchId}/ask`, label: 'Ask Match' },
    { to: `/matches/${matchId}/predictions`, label: 'Predict' },
    { to: `/matches/${matchId}/fanzone`, label: 'Fan Zone' },
    { to: `/matches/${matchId}/roar`, label: 'Roar Meter' },
    { to: `/matches/${matchId}/battle`, label: 'Battle' },
    { to: `/matches/${matchId}/timemachine`, label: 'Time Machine' },
  ];

  return (
    <>
      <div className="kb-card-elevated overflow-hidden mb-6">
        <div className="px-4 py-3 bg-gradient-to-r from-stadium-950 via-stadium-800 to-stadium-950 border-b border-stadium-700/80 flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2.5">
            {scoreboard.status === 'LIVE' ? (
              <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full bg-rose-500/20 border border-rose-500/40 text-rose-400 text-[11px] font-black uppercase tracking-wider">
                <span className="w-2 h-2 rounded-full bg-rose-500 animate-pulse" />
                LIVE
              </span>
            ) : (
              <span className="px-2.5 py-0.5 rounded-full bg-stadium-700 text-slate-300 text-[11px] font-bold uppercase">
                {scoreboard.status}
              </span>
            )}
            {scoreboard.demo && (
              <span className="px-2.5 py-0.5 rounded-full bg-limepulse-400/15 border border-limepulse-400/30 text-limepulse-400 text-[11px] font-bold uppercase">
                DEMO SIMULATOR
              </span>
            )}
            <span className="text-sm font-bold text-white">{scoreboard.title}</span>
          </div>

          <div className="flex items-center gap-3 text-xs text-slate-400">
            <span className="hidden sm:inline">{scoreboard.venue}</span>
            <span className={`inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[11px] font-semibold ${
              connected ? 'bg-pitch-500/15 text-pitch-400' : 'bg-amber-500/15 text-amber-300'
            }`}>
              {connected ? <Wifi className="w-3 h-3" /> : <WifiOff className="w-3 h-3" />}
              {connected ? 'Live Feed' : 'Reconnecting'}
            </span>
          </div>
        </div>

        <div className="p-4 sm:p-6 grid grid-cols-1 lg:grid-cols-3 gap-5 items-center">
          <div className="space-y-2.5">
            <div className="flex items-center gap-2.5">
              <TeamBadge code={scoreboard.battingTeamCode} size="md" />
              <div className="text-xs font-semibold uppercase tracking-wider text-slate-400">
                Innings {scoreboard.currentInnings} • {scoreboard.battingTeamName} Batting
              </div>
            </div>

            <div className="flex items-baseline gap-3">
              <motion.span
                key={`${scoreboard.totalRuns}-${scoreboard.wickets}`}
                initial={{ scale: 1.06, color: '#A3E635' }}
                animate={{ scale: 1, color: '#FFFFFF' }}
                className="text-3xl sm:text-4xl font-black font-mono"
              >
                {scoreboard.battingTeamCode} {scoreboard.totalRuns}/{scoreboard.wickets}
              </motion.span>
              <span className="text-base font-mono text-limepulse-400 font-bold">
                ({scoreboard.overs} / {scoreboard.oversLimit} ov)
              </span>
            </div>

            <div className="flex flex-wrap items-center gap-4 text-xs text-slate-300 font-mono">
              <span>CRR: <strong className="text-white">{scoreboard.runRate?.toFixed(2)}</strong></span>
              {scoreboard.targetRuns != null && (
                <span>Target: <strong className="text-limepulse-400">{scoreboard.targetRuns}</strong></span>
              )}
              {scoreboard.requiredRunRate != null && (
                <span>RRR: <strong className="text-amber-300">{scoreboard.requiredRunRate.toFixed(2)}</strong></span>
              )}
            </div>

            {/* Win Probability Bar */}
            <div className="pt-1 space-y-1">
              <div className="flex justify-between text-[10px] font-bold">
                <span className="text-limepulse-400">{scoreboard.battingTeamCode} {winProb}%</span>
                <span className="text-slate-500 uppercase">Win Prob</span>
                <span className="text-amber-300">{scoreboard.bowlingTeamCode} {(100 - winProb).toFixed(0)}%</span>
              </div>
              <div className="h-1.5 rounded-full bg-stadium-950 overflow-hidden">
                <div className="h-full bg-gradient-to-r from-pitch-500 to-limepulse-400 transition-all duration-500" style={{ width: `${winProb}%` }} />
              </div>
            </div>

            {scoreboard.resultSummary && (
              <div className="text-xs font-bold text-limepulse-400">{scoreboard.resultSummary}</div>
            )}
          </div>

          <div className="grid grid-cols-2 gap-3 text-xs">
            <button
              type="button"
              disabled={!scoreboard.striker}
              onClick={() => scoreboard.striker && setSelectedPlayerId(scoreboard.striker.playerId)}
              className="p-3 rounded-lg bg-stadium-950/80 border border-stadium-800 hover:border-limepulse-400/50 text-left transition"
            >
              <div className="text-slate-400 uppercase text-[10px] font-semibold mb-1">On Strike</div>
              {scoreboard.striker ? (
                <>
                  <div className="font-bold text-white truncate">{scoreboard.striker.name} *</div>
                  <div className="font-mono text-limepulse-400 mt-0.5">
                    {scoreboard.striker.runs} ({scoreboard.striker.balls})
                  </div>
                </>
              ) : <div className="text-slate-500">—</div>}
            </button>

            <button
              type="button"
              disabled={!scoreboard.nonStriker}
              onClick={() => scoreboard.nonStriker && setSelectedPlayerId(scoreboard.nonStriker.playerId)}
              className="p-3 rounded-lg bg-stadium-950/80 border border-stadium-800 hover:border-limepulse-400/50 text-left transition"
            >
              <div className="text-slate-400 uppercase text-[10px] font-semibold mb-1">Non-Striker</div>
              {scoreboard.nonStriker ? (
                <>
                  <div className="font-bold text-slate-200 truncate">{scoreboard.nonStriker.name}</div>
                  <div className="font-mono text-slate-300 mt-0.5">
                    {scoreboard.nonStriker.runs} ({scoreboard.nonStriker.balls})
                  </div>
                </>
              ) : <div className="text-slate-500">—</div>}
            </button>

            <button
              type="button"
              disabled={!scoreboard.currentBowler}
              onClick={() => scoreboard.currentBowler && setSelectedPlayerId(scoreboard.currentBowler.playerId)}
              className="p-3 rounded-lg bg-stadium-950/80 border border-stadium-800 hover:border-limepulse-400/50 col-span-2 flex items-center justify-between text-left transition"
            >
              <div>
                <div className="text-slate-400 uppercase text-[10px] font-semibold">Bowler</div>
                <div className="font-bold text-white">
                  {scoreboard.currentBowler ? scoreboard.currentBowler.name : '—'}
                </div>
              </div>
              {scoreboard.currentBowler && (
                <div className="font-mono text-slate-300">
                  {scoreboard.currentBowler.wickets}-{scoreboard.currentBowler.runs} ({scoreboard.currentBowler.overs})
                </div>
              )}
            </button>
          </div>

          <div className="space-y-2.5">
            <div className="text-xs text-slate-400 flex items-center justify-between">
              <span className="uppercase font-semibold text-[10px] tracking-wider">Last 6 Deliveries</span>
              {scoreboard.partnership && (
                <span className="font-mono text-[11px] text-slate-300">
                  P&apos;ship: <strong className="text-white">{scoreboard.partnership.runs}</strong> ({scoreboard.partnership.balls})
                </span>
              )}
            </div>
            <div className="flex items-center gap-1.5 flex-wrap">
              {(scoreboard.lastSixBalls || []).length === 0 ? (
                <span className="text-xs text-slate-500">Waiting for first delivery...</span>
              ) : (
                scoreboard.lastSixBalls.map((b) => (
                  <span
                    key={b.seqNo}
                    className={`w-8 h-8 rounded-lg flex items-center justify-center font-mono text-xs font-bold border ${
                      b.wicket
                        ? 'bg-rose-500/20 border-rose-500/60 text-rose-300'
                        : b.boundary
                        ? 'bg-limepulse-400/20 border-limepulse-400/60 text-limepulse-400'
                        : 'bg-stadium-950 border-stadium-700 text-slate-200'
                    }`}
                  >
                    {b.label}
                  </span>
                ))
              )}
            </div>
          </div>
        </div>

        <div className="px-3 py-2 bg-stadium-950/70 border-t border-stadium-800 flex items-center gap-1 overflow-x-auto no-scrollbar">
          {tabs.map((tab) => {
            const active = location.pathname === tab.to;
            return (
              <Link
                key={tab.to}
                to={tab.to}
                className={`px-3 py-1.5 rounded-lg text-xs font-semibold whitespace-nowrap transition ${
                  active
                    ? 'bg-limepulse-400 text-stadium-950'
                    : 'text-slate-300 hover:text-white hover:bg-stadium-800'
                }`}
              >
                {tab.label}
              </Link>
            );
          })}
        </div>
      </div>

      <PlayerProfileModal playerId={selectedPlayerId} onClose={() => setSelectedPlayerId(null)} />
    </>
  );
}
